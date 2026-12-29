package com.example.print

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.util.AppLogger
import android.util.Xml
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.StringReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs

enum class ScannerInputSource(val label: String, val esclValue: String) {
    PLATEN("Flatbed Glass", "Platen"),
    FEEDER("Document Feeder (ADF)", "Feeder")
}

enum class ScannerColorMode(val label: String, val esclValue: String) {
    COLOR("Color", "RGB24"),
    GRAYSCALE("Grayscale", "Grayscale8"),
    BLACK_AND_WHITE("B&W Text", "BlackAndWhite1")
}

enum class ScannerQuality(val label: String, val defaultDpi: Int) {
    DRAFT("Draft", 150),
    NORMAL("Normal", 300),
    BEST("Best", 600)
}

data class EsclScannerCapabilities(
    val makeAndModel: String = "",
    val supportsPlaten: Boolean = true,
    val supportsAdf: Boolean = false,
    val colorModes: Set<ScannerColorMode> = setOf(ScannerColorMode.COLOR, ScannerColorMode.GRAYSCALE),
    val supportedDpis: Set<Int> = setOf(150, 300, 600),
    val maxWidth300ths: Int = 2480,  // A4 width at 300 dpi (210mm)
    val maxHeight300ths: Int = 3508, // A4 height at 300 dpi (297mm)
    val scannerState: String = "Idle",
    val isScanned: Boolean = false
) {
    val liveStatus: PrinterLiveStatus
        get() {
            val s = scannerState.trim().lowercase()
            return when {
                "process" in s || "busy" in s || "test" in s || "warm" in s -> PrinterLiveStatus.BUSY
                "sleep" in s || "standby" in s || "power" in s || "energy" in s -> PrinterLiveStatus.SLEEP
                "stop" in s || "down" in s || "error" in s || "jam" in s -> PrinterLiveStatus.ATTENTION
                "offline" in s -> PrinterLiveStatus.OFFLINE
                s.isNotEmpty() -> PrinterLiveStatus.READY
                else -> PrinterLiveStatus.UNKNOWN
            }
        }

    fun resolveDpiForQuality(quality: ScannerQuality): Int {
        val sorted = supportedDpis.filter { it in 75..1200 }.sorted()
        if (sorted.isEmpty()) return quality.defaultDpi
        return when (quality) {
            ScannerQuality.DRAFT -> sorted.firstOrNull { it in 100..200 } ?: sorted.first()
            ScannerQuality.NORMAL -> if (300 in sorted) 300 else sorted.minByOrNull { abs(it - 300) } ?: 300
            ScannerQuality.BEST -> sorted.lastOrNull { it <= 600 } ?: sorted.last()
        }
    }
}

data class EsclScannerDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val useTls: Boolean,
    val resourceRoot: String = "/eSCL",
    val fallbackHttpPort: Int = 0,
    val capabilities: EsclScannerCapabilities = EsclScannerCapabilities()
) {
    val endpointLabel: String
        get() = if (useTls) "TLS Wi-Fi eSCL • $host:$port" else "LAN eSCL Scanner • $host:$port"
}

data class EsclScanProgress(
    val isScanning: Boolean = false,
    val statusText: String = "",
    val scannedFiles: List<File> = emptyList(),
    val errorMessage: String? = null,
    val lastEnhancementSummary: String = ""
)

/**
 * Standards-compliant eSCL / AirScan / Mopria Scan driver for multifunction Wi-Fi printers
 * (HP Ink Tank/Smart Tank/DeskJet/OfficeJet, Canon PIXMA/MAXIFY, Epson EcoTank, Brother MFC).
 *
 * Uses the exact same underlying mDNS + [LocalLanTlsPinStore] TLS transport as [PrintStationManager].
 */
object EsclScannerManager {

    private const val TAG = "EsclScannerManager"
    private val SCAN_SERVICE_TYPES = listOf("_uscans._tcp.", "_uscan._tcp.")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ImposePrint-EsclNsd").apply { isDaemon = true }
    }

    private val scannersByHost = ConcurrentHashMap<String, EsclScannerDevice>()
    private val probingHosts = ConcurrentHashMap.newKeySet<String>()
    private val nsdLock = Any()
    private var nsdManager: NsdManager? = null
    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val activeServiceCallbacks = mutableListOf<Any>()

    @Volatile
    private var activeScanJob: Job? = null
    @Volatile
    private var activeScanSocket: Socket? = null
    @Volatile
    private var activeRemoteJobLocation: String? = null
    @Volatile
    private var activeRemoteDevice: EsclScannerDevice? = null

    private val _scanners = MutableStateFlow<List<EsclScannerDevice>>(emptyList())
    val scanners: StateFlow<List<EsclScannerDevice>> = _scanners.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _scanProgress = MutableStateFlow(EsclScanProgress())
    val scanProgress: StateFlow<EsclScanProgress> = _scanProgress.asStateFlow()

    fun startDiscovery(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            PrintStationManager.ensureInitialized(appCtx)

            // Probe every printer already discovered by PrintStationManager for eSCL scanner support!
            PrintStationManager.getDiscoveredLanHosts().forEach { printer ->
                if (printer.host.isNotBlank()) {
                    probeHostForEsclAsync(appCtx, printer.host, printer.name)
                }
            }

            synchronized(nsdLock) {
                stopDiscoveryInternal()
                val manager = appCtx.getSystemService(Context.NSD_SERVICE) as? NsdManager
                if (manager == null) {
                    _isDiscovering.value = false
                    return@synchronized
                }
                nsdManager = manager
                var startedAny = false
                SCAN_SERVICE_TYPES.forEach { serviceType ->
                    val listener = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {
                            _isDiscovering.value = true
                        }

                        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                            resolveScannerService(appCtx, manager, serviceInfo, serviceType)
                        }

                        override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                        override fun onDiscoveryStopped(serviceType: String) = Unit
                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    }
                    try {
                        manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                        activeListeners.add(listener)
                        startedAny = true
                    } catch (t: Throwable) {
                        AppLogger.w(TAG, "Failed to start eSCL NSD discovery for $serviceType", t)
                    }
                }
                _isDiscovering.value = startedAny
            }
        }
    }

    fun stopDiscovery() {
        scope.launch {
            synchronized(nsdLock) {
                stopDiscoveryInternal()
            }
        }
    }

    private fun stopDiscoveryInternal() {
        val mgr = nsdManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activeServiceCallbacks.forEach { cb ->
                try {
                    (cb as? NsdManager.ServiceInfoCallback)?.let { mgr?.unregisterServiceInfoCallback(it) }
                } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("EsclScannerManager", "Ignored Throwable", ignoredEx) }
            }
            activeServiceCallbacks.clear()
        }
        activeListeners.forEach { listener ->
            try {
                mgr?.stopServiceDiscovery(listener)
            } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("EsclScannerManager", "Ignored Throwable", ignoredEx) }
        }
        activeListeners.clear()
        _isDiscovering.value = false
    }

    fun addManualScanner(context: Context, host: String, name: String = "") {
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) return
        probeHostForEsclAsync(context.applicationContext, cleanHost, name.ifBlank { "Wi-Fi Scanner ($cleanHost)" })
    }

    fun refreshScannerCapabilities(context: Context, device: EsclScannerDevice) {
        val appCtx = context.applicationContext
        scope.launch {
            val caps = fetchScannerCapabilities(appCtx, device) ?: return@launch
            val updated = device.copy(
                name = caps.makeAndModel.ifBlank { device.name },
                capabilities = caps
            )
            scannersByHost[device.host] = updated
            rebuildList()
        }
    }

    private fun probeHostForEsclAsync(appCtx: Context, host: String, fallbackName: String) {
        if (!probingHosts.add(host)) return
        scope.launch {
            try {
                // Probe TLS :443 and HTTP :80 in parallel so printers without TLS don't wait 5s on :443 timeout
                val winner: EsclScannerDevice? = coroutineScope {
                    val tlsProbe = EsclScannerDevice(
                        id = "escl_$host",
                        name = fallbackName,
                        host = host,
                        port = 443,
                        useTls = true,
                        resourceRoot = "/eSCL",
                        fallbackHttpPort = 80
                    )
                    val httpProbe = EsclScannerDevice(
                        id = "escl_$host",
                        name = fallbackName,
                        host = host,
                        port = 80,
                        useTls = false,
                        resourceRoot = "/eSCL",
                        fallbackHttpPort = 0
                    )
                    val tlsDef = async { fetchScannerCapabilities(appCtx, tlsProbe, connectTimeoutMs = 2500)?.let { tlsProbe to it } }
                    val httpDef = async { fetchScannerCapabilities(appCtx, httpProbe, connectTimeoutMs = 2500)?.let { httpProbe to it } }
                    val tlsHit = tlsDef.await()
                    val httpHit = httpDef.await()
                    val chosen = tlsHit ?: httpHit ?: run {
                        val altProbe = EsclScannerDevice(
                            id = "escl_$host",
                            name = fallbackName,
                            host = host,
                            port = 8080,
                            useTls = false,
                            resourceRoot = "/eSCL"
                        )
                        fetchScannerCapabilities(appCtx, altProbe, connectTimeoutMs = 2500)?.let { altProbe to it }
                    }
                    chosen?.let { (probe, caps) ->
                        probe.copy(
                            name = caps.makeAndModel.ifBlank { fallbackName },
                            capabilities = caps
                        )
                    }
                }
                if (winner != null) {
                    scannersByHost.compute(host) { _, existing ->
                        if (existing != null && existing.useTls && !winner.useTls) existing else winner
                    }
                    rebuildList()
                }
            } finally {
                probingHosts.remove(host)
            }
        }
    }

    private fun resolveScannerService(
        appCtx: Context,
        manager: NsdManager,
        serviceInfo: NsdServiceInfo,
        serviceType: String
    ) {
        fun handleResolved(resolved: NsdServiceInfo) {
            val host = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                resolved.hostAddresses.firstOrNull { it.hostAddress?.contains('.') == true }?.hostAddress
                    ?: resolved.hostAddresses.firstOrNull()?.hostAddress
            } else {
                @Suppress("DEPRECATION")
                resolved.host?.hostAddress
            } ?: return

            val useTls = serviceType.contains("_uscans.")
            val port = resolved.port.takeIf { it > 0 } ?: if (useTls) 443 else 80
            val rsRaw = resolved.attributes?.get("rs")?.toString(StandardCharsets.UTF_8)?.trim().orEmpty()
            val root = when {
                rsRaw.isBlank() -> "/eSCL"
                rsRaw.startsWith("/") -> rsRaw.trimEnd('/')
                else -> "/${rsRaw.trimEnd('/')}"
            }
            val candidate = EsclScannerDevice(
                id = "escl_$host",
                name = resolved.serviceName.ifBlank { "Wi-Fi Scanner ($host)" },
                host = host,
                port = port,
                useTls = useTls,
                resourceRoot = root,
                fallbackHttpPort = if (useTls) 80 else 0
            )
            scannersByHost.compute(host) { _, existing ->
                if (existing != null && existing.useTls && !useTls) {
                    existing.copy(fallbackHttpPort = port)
                } else {
                    candidate.copy(
                        fallbackHttpPort = if (existing != null && !existing.useTls) existing.port else candidate.fallbackHttpPort
                    )
                }
            }
            rebuildList()
            refreshScannerCapabilities(appCtx, scannersByHost[host] ?: candidate)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val callback = object : NsdManager.ServiceInfoCallback {
                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                        synchronized(nsdLock) { activeServiceCallbacks.remove(this) }
                    }
                    override fun onServiceUpdated(updated: NsdServiceInfo) {
                        handleResolved(updated)
                        try { manager.unregisterServiceInfoCallback(this) } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("EsclScannerManager", "Ignored Throwable", ignoredEx) }
                        synchronized(nsdLock) { activeServiceCallbacks.remove(this) }
                    }
                    override fun onServiceLost() = Unit
                    override fun onServiceInfoCallbackUnregistered() {
                        synchronized(nsdLock) { activeServiceCallbacks.remove(this) }
                    }
                }
                synchronized(nsdLock) { activeServiceCallbacks.add(callback) }
                manager.registerServiceInfoCallback(
                    serviceInfo,
                    nsdExecutor,
                    callback
                )
            } else {
                @Suppress("DEPRECATION")
                manager.resolveService(
                    serviceInfo,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            handleResolved(resolved)
                        }
                    }
                )
            }
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to resolve eSCL scanner ${serviceInfo.serviceName}", t)
        }
    }

    private fun rebuildList() {
        _scanners.value = scannersByHost.values.sortedBy { it.name.lowercase() }
    }

    // =========================================================================
    // REAL eSCL SCAN EXECUTION & CANCELLATION
    // =========================================================================

    fun startScan(
        context: Context,
        device: EsclScannerDevice,
        source: ScannerInputSource,
        colorMode: ScannerColorMode,
        quality: ScannerQuality,
        autoDeskewAndClean: Boolean = true,
        onFinished: (List<File>, String?) -> Unit
    ) {
        val appCtx = context.applicationContext
        activeScanJob?.cancel()
        activeRemoteJobLocation = null
        activeRemoteDevice = device

        val targetDpi = device.capabilities.resolveDpiForQuality(quality)
        _scanProgress.value = EsclScanProgress(
            isScanning = true,
            statusText = "Connecting securely to ${device.name} (${quality.label} • $targetDpi DPI)...",
            scannedFiles = emptyList(),
            errorMessage = null
        )

        activeScanJob = scope.launch {
            val collected = mutableListOf<File>()
            try {
                val activeDevice = resolveWorkingDevice(appCtx, device)
                activeRemoteDevice = activeDevice

                val xmlPayload = buildScanSettingsXml(
                    source = source,
                    colorMode = colorMode,
                    dpi = targetDpi,
                    width300ths = activeDevice.capabilities.maxWidth300ths,
                    height300ths = activeDevice.capabilities.maxHeight300ths
                )

                _scanProgress.value = _scanProgress.value.copy(
                    statusText = "Starting ${source.label} scan on ${activeDevice.name}..."
                )

                val createPath = "${activeDevice.resourceRoot}/ScanJobs"
                val createResp = executeHttpRequest(
                    context = appCtx,
                    device = activeDevice,
                    method = "POST",
                    path = createPath,
                    contentType = "text/xml; charset=utf-8",
                    body = xmlPayload.toByteArray(StandardCharsets.UTF_8),
                    readTimeoutMs = 30000,
                    isActiveScanRequest = true
                )

                if (createResp.code == 503 || createResp.code == 409) {
                    throw IllegalStateException("${activeDevice.name} scanner is currently busy. Wait a moment and try again.")
                }
                if (createResp.code !in 200..299) {
                    throw IllegalStateException("Scanner declined scan request (HTTP ${createResp.code}). Check paper/lid and try Normal quality.")
                }

                val locationHeader = createResp.headers["location"]
                    ?: throw IllegalStateException("Scanner did not return a ScanJob location.")
                val jobPath = normalizeJobPath(locationHeader, activeDevice.resourceRoot)
                activeRemoteJobLocation = jobPath

                val maxPages = if (source == ScannerInputSource.FEEDER) 50 else 1
                var lastEnhanceText = ""
                for (pageIndex in 1..maxPages) {
                    if (!isActive) throw CancellationException("Scan canceled by user")
                    _scanProgress.value = _scanProgress.value.copy(
                        statusText = if (source == ScannerInputSource.FEEDER) {
                            "Scanning page $pageIndex from feeder (${targetDpi} DPI)..."
                        } else {
                            "Scanning flatbed at ${targetDpi} DPI..."
                        }
                    )

                    val pageFile = fetchNextDocumentWithRetries(appCtx, activeDevice, "$jobPath/NextDocument")
                    if (pageFile == null) {
                        if (pageIndex == 1) {
                            throw IllegalStateException("No scanned page received. Make sure a page is placed on the scanner.")
                        }
                        break // ADF finished all sheets (404)
                    }
                    if (autoDeskewAndClean && pageFile.name.endsWith(".jpg", ignoreCase = true)) {
                        _scanProgress.value = _scanProgress.value.copy(
                            statusText = "Auto-deskewing & cleaning margins (page $pageIndex)..."
                        )
                        val enh = withContext(Dispatchers.Default) {
                            ScanImageEnhancer.enhanceScannedFile(pageFile)
                        }
                        val summary = enh.toSummaryLabel()
                        if (summary.isNotBlank()) lastEnhanceText = summary
                    }
                    collected.add(pageFile)
                    _scanProgress.value = _scanProgress.value.copy(
                        scannedFiles = collected.toList(),
                        statusText = "Received ${collected.size} scanned ${if (collected.size == 1) "page" else "pages"}...",
                        lastEnhancementSummary = lastEnhanceText
                    )
                }

                // Cleanly close scan job on device
                runCatching { deleteRemoteScanJob(appCtx, activeDevice, jobPath) }.onFailure { com.example.util.AppLogger.d("EsclScannerManager", "Operation failed", it) }
                activeRemoteJobLocation = null

                val finishLabel = buildString {
                    append("Scanned ${collected.size} ${if (collected.size == 1) "page" else "pages"} from ${activeDevice.name}")
                    if (lastEnhanceText.isNotBlank()) append(" • $lastEnhanceText")
                }
                _scanProgress.value = EsclScanProgress(
                    isScanning = false,
                    statusText = finishLabel,
                    scannedFiles = collected.toList(),
                    errorMessage = null,
                    lastEnhancementSummary = lastEnhanceText
                )
                withContext(Dispatchers.Main) {
                    onFinished(collected.toList(), null)
                }
            } catch (ce: CancellationException) {
                _scanProgress.value = _scanProgress.value.copy(
                    isScanning = false,
                    statusText = "Scan canceled",
                    errorMessage = null
                )
                withContext(Dispatchers.Main) {
                    onFinished(collected.toList(), "Scan canceled")
                }
                throw ce
            } catch (t: Throwable) {
                AppLogger.w(TAG, "eSCL scan failed on ${device.name}", t)
                val msg = t.localizedMessage ?: "Unable to communicate with scanner"
                _scanProgress.value = _scanProgress.value.copy(
                    isScanning = false,
                    statusText = "Scan failed",
                    errorMessage = msg
                )
                withContext(Dispatchers.Main) {
                    onFinished(collected.toList(), msg)
                }
            } finally {
                activeScanSocket = null
                activeScanJob = null
            }
        }
    }

    fun cancelActiveScan(context: Context) {
        val appCtx = context.applicationContext
        val jobLoc = activeRemoteJobLocation
        val dev = activeRemoteDevice
        activeScanJob?.cancel()
        activeScanSocket?.let { runCatching { it.close() }.onFailure { com.example.util.AppLogger.d("EsclScannerManager", "Operation failed", it) } }
        activeScanSocket = null
        activeRemoteJobLocation = null
        _scanProgress.value = _scanProgress.value.copy(
            isScanning = false,
            statusText = "Scan canceled by user"
        )
        if (!jobLoc.isNullOrBlank() && dev != null) {
            scope.launch {
                runCatching { deleteRemoteScanJob(appCtx, dev, jobLoc) }.onFailure { com.example.util.AppLogger.d("EsclScannerManager", "Operation failed", it) }
            }
        }
    }

    fun resetProgress() {
        _scanProgress.value = EsclScanProgress()
    }

    private fun resolveWorkingDevice(appCtx: Context, device: EsclScannerDevice): EsclScannerDevice {
        if (device.capabilities.isScanned) return device
        val tlsCaps = fetchScannerCapabilities(appCtx, device)
        if (tlsCaps != null) return device.copy(capabilities = tlsCaps)
        if (device.useTls && device.fallbackHttpPort > 0) {
            val httpDev = device.copy(port = device.fallbackHttpPort, useTls = false)
            val httpCaps = fetchScannerCapabilities(appCtx, httpDev)
            if (httpCaps != null) return httpDev.copy(capabilities = httpCaps)
        }
        return device
    }

    private suspend fun fetchNextDocumentWithRetries(
        appCtx: Context,
        device: EsclScannerDevice,
        nextDocPath: String
    ): File? {
        for (attempt in 0 until 25) {
            if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                throw CancellationException("Canceled")
            }
            val resp = executeHttpRequest(
                context = appCtx,
                device = device,
                method = "GET",
                path = nextDocPath,
                accept = "image/jpeg, application/pdf, */*",
                readTimeoutMs = 90000,
                isActiveScanRequest = true
            )
            when {
                resp.code in 200..299 && resp.body.isNotEmpty() -> {
                    val ext = if (resp.headers["content-type"]?.contains("pdf", ignoreCase = true) == true) ".pdf" else ".jpg"
                    val scansDir = File(appCtx.cacheDir, "scanned_pages").apply { if (!exists()) mkdirs() }
                    val outFile = File(scansDir, "escl_scan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}$ext")
                    FileOutputStream(outFile).use { it.write(resp.body) }
                    return outFile
                }
                resp.code == 404 -> return null // No more pages
                resp.code == 503 -> delay(1200L) // Scanner lamp/bar warming up
                else -> throw IllegalStateException("Scanner returned HTTP ${resp.code} while retrieving scanned page")
            }
        }
        return null
    }

    private fun deleteRemoteScanJob(appCtx: Context, device: EsclScannerDevice, jobPath: String) {
        executeHttpRequest(
            context = appCtx,
            device = device,
            method = "DELETE",
            path = jobPath,
            readTimeoutMs = 8000
        )
    }

    private fun normalizeJobPath(location: String, resourceRoot: String): String {
        val trimmed = location.trim()
        return try {
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                URI(trimmed).rawPath ?: "$resourceRoot/ScanJobs"
            } else if (trimmed.startsWith("/")) {
                trimmed
            } else {
                "$resourceRoot/ScanJobs/$trimmed"
            }
        } catch (_: Throwable) {
            if (trimmed.startsWith("/")) trimmed else "$resourceRoot/ScanJobs/$trimmed"
        }
    }

    // =========================================================================
    // eSCL XML BUILDERS & CAPABILITY PARSERS
    // =========================================================================

    internal fun buildScanSettingsXml(
        source: ScannerInputSource,
        colorMode: ScannerColorMode,
        dpi: Int,
        width300ths: Int = 2480,
        height300ths: Int = 3508
    ): String {
        val safeDpi = dpi.coerceIn(75, 1200)
        val safeW = width300ths.coerceIn(300, 3600)
        val safeH = height300ths.coerceIn(300, 5100)
        return """<?xml version="1.0" encoding="UTF-8"?>
<scan:ScanSettings xmlns:scan="http://schemas.hp.com/imaging/escl/2011/05/03" xmlns:pwg="http://www.pwg.org/schemas/2010/12/sm">
  <pwg:Version>2.63</pwg:Version>
  <pwg:ScanRegions>
    <pwg:ScanRegion>
      <pwg:ContentRegionUnits>escl:ThreeHundredthsOfInches</pwg:ContentRegionUnits>
      <pwg:XOffset>0</pwg:XOffset>
      <pwg:YOffset>0</pwg:YOffset>
      <pwg:Width>$safeW</pwg:Width>
      <pwg:Height>$safeH</pwg:Height>
    </pwg:ScanRegion>
  </pwg:ScanRegions>
  <scan:InputSource>${source.esclValue}</scan:InputSource>
  <scan:ColorMode>${colorMode.esclValue}</scan:ColorMode>
  <pwg:DocumentFormat>image/jpeg</pwg:DocumentFormat>
  <scan:XResolution>$safeDpi</scan:XResolution>
  <scan:YResolution>$safeDpi</scan:YResolution>
</scan:ScanSettings>"""
    }

    internal fun parseScannerCapabilitiesXml(xml: String, statusXml: String? = null): EsclScannerCapabilities {
        var makeAndModel = ""
        var supportsPlaten = false
        var supportsAdf = false
        val colorModes = linkedSetOf<ScannerColorMode>()
        val dpis = linkedSetOf<Int>()
        var maxW = 2480
        var maxH = 3508
        var inPlaten = false

        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var currentTag = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name ?: ""
                        currentTag = name
                        if (name.equals("Platen", ignoreCase = true)) {
                            supportsPlaten = true
                            inPlaten = true
                        } else if (name.equals("Adf", ignoreCase = true)) {
                            supportsAdf = true
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when {
                                currentTag.equals("MakeAndModel", ignoreCase = true) && makeAndModel.isBlank() -> {
                                    makeAndModel = text
                                }
                                currentTag.equals("ColorMode", ignoreCase = true) -> {
                                    when {
                                        text.equals("RGB24", ignoreCase = true) -> colorModes.add(ScannerColorMode.COLOR)
                                        text.equals("Grayscale8", ignoreCase = true) -> colorModes.add(ScannerColorMode.GRAYSCALE)
                                        text.equals("BlackAndWhite1", ignoreCase = true) -> colorModes.add(ScannerColorMode.BLACK_AND_WHITE)
                                    }
                                }
                                currentTag.equals("XResolution", ignoreCase = true) -> {
                                    text.toIntOrNull()?.takeIf { it in 75..1200 }?.let { dpis.add(it) }
                                }
                                currentTag.equals("MaxWidth", ignoreCase = true) && inPlaten -> {
                                    text.toIntOrNull()?.takeIf { it in 600..4000 }?.let { maxW = it }
                                }
                                currentTag.equals("MaxHeight", ignoreCase = true) && inPlaten -> {
                                    text.toIntOrNull()?.takeIf { it in 600..6000 }?.let { maxH = it }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("Platen", ignoreCase = true)) inPlaten = false
                        currentTag = ""
                    }
                }
                event = parser.next()
            }
        } catch (t: Throwable) {
            AppLogger.d(TAG, "Error parsing eSCL ScannerCapabilities XML: ${t.localizedMessage}")
        }

        val state = parseScannerStateFromXml(statusXml)
        return EsclScannerCapabilities(
            makeAndModel = makeAndModel,
            supportsPlaten = supportsPlaten || !supportsAdf,
            supportsAdf = supportsAdf,
            colorModes = colorModes.ifEmpty { setOf(ScannerColorMode.COLOR, ScannerColorMode.GRAYSCALE) },
            supportedDpis = dpis.ifEmpty { setOf(150, 300, 600) },
            maxWidth300ths = maxW.coerceAtMost(2550),
            maxHeight300ths = maxH.coerceAtMost(3508),
            scannerState = state,
            isScanned = true
        )
    }

    private fun parseScannerStateFromXml(xml: String?): String {
        if (xml.isNullOrBlank()) return "Idle"
        val match = Regex("<[^>]*State[^>]*>([^<]+)</", RegexOption.IGNORE_CASE).find(xml)
        return match?.groupValues?.getOrNull(1)?.trim()?.ifBlank { "Idle" } ?: "Idle"
    }

    private fun fetchScannerCapabilities(
        appCtx: Context,
        device: EsclScannerDevice,
        connectTimeoutMs: Int = 4500
    ): EsclScannerCapabilities? {
        return try {
            val capResp = executeHttpRequest(
                context = appCtx,
                device = device,
                method = "GET",
                path = "${device.resourceRoot}/ScannerCapabilities",
                accept = "text/xml, application/xml",
                connectTimeoutMs = connectTimeoutMs,
                readTimeoutMs = 5000
            )
            if (capResp.code !in 200..299 || capResp.body.isEmpty()) return null
            val capXml = String(capResp.body, StandardCharsets.UTF_8)
            if (!capXml.contains("ScannerCapabilities", ignoreCase = true)) return null

            val statusXml = runCatching {
                val st = executeHttpRequest(
                    context = appCtx,
                    device = device,
                    method = "GET",
                    path = "${device.resourceRoot}/ScannerStatus",
                    accept = "text/xml, application/xml",
                    connectTimeoutMs = connectTimeoutMs,
                    readTimeoutMs = 3500
                )
                if (st.code in 200..299) String(st.body, StandardCharsets.UTF_8) else null
            }.onFailure { com.example.util.AppLogger.d("EsclScannerManager", "Operation failed", it) }.getOrNull()

            parseScannerCapabilitiesXml(capXml, statusXml)
        } catch (_: Throwable) {
            null
        }
    }

    // =========================================================================
    // PROPER FRAMED HTTP/1.1 CLIENT OVER TLS / LOCAL LAN SOCKET
    // =========================================================================

    internal data class EsclHttpResponse(
        val code: Int,
        val headers: Map<String, String>,
        val body: ByteArray
    )

    private fun executeHttpRequest(
        context: Context,
        device: EsclScannerDevice,
        method: String,
        path: String,
        contentType: String? = null,
        accept: String = "*/*",
        body: ByteArray? = null,
        connectTimeoutMs: Int = 5000,
        readTimeoutMs: Int = 20000,
        isActiveScanRequest: Boolean = false
    ): EsclHttpResponse {
        var socket: Socket? = null
        try {
            socket = if (device.useTls) {
                LocalLanTlsPinStore.createSecureSocket(
                    context = context,
                    host = device.host,
                    port = device.port,
                    connectTimeoutMs = connectTimeoutMs,
                    readTimeoutMs = readTimeoutMs
                )
            } else {
                Socket().apply {
                    connect(InetSocketAddress(device.host, device.port), connectTimeoutMs)
                    soTimeout = readTimeoutMs
                }
            }
            if (isActiveScanRequest) {
                activeScanSocket = socket
            }

            val head = buildString {
                append("$method $path HTTP/1.1\r\n")
                append("Host: ${device.host}:${device.port}\r\n")
                append("Accept: $accept\r\n")
                if (contentType != null) append("Content-Type: $contentType\r\n")
                if (body != null) append("Content-Length: ${body.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            val out = socket.getOutputStream()
            out.write(head)
            if (body != null) out.write(body)
            out.flush()

            return readFramedHttpResponse(socket.getInputStream(), method)
        } finally {
            if (isActiveScanRequest && activeScanSocket === socket) activeScanSocket = null
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("EsclScannerManager", "Ignored Throwable", ignoredEx) }
        }
    }

    internal fun readFramedHttpResponse(rawInput: InputStream, method: String = "GET"): EsclHttpResponse {
        val input = BufferedInputStream(rawInput, 16384)
        var code = -1
        val headers = linkedMapOf<String, String>()

        while (true) {
            val headerBlock = readHeaderBytes(input) ?: return EsclHttpResponse(code, headers, ByteArray(0))
            val headerText = String(headerBlock, StandardCharsets.US_ASCII)
            val lines = headerText.split("\r\n")
            code = lines.firstOrNull()?.split(" ")?.getOrNull(1)?.toIntOrNull() ?: -1
            headers.clear()
            for (i in 1 until lines.size) {
                val line = lines[i]
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                }
            }
            if (code == 100) continue
            break
        }

        val isChunked = headers["transfer-encoding"]?.contains("chunked", ignoreCase = true) == true
        val contentLen = headers["content-length"]?.toIntOrNull()
        val isBodylessResponse = method.equals("DELETE", ignoreCase = true) ||
            method.equals("HEAD", ignoreCase = true) ||
            code == 201 || code == 204 || code == 304 || code == 404
        val body = when {
            isChunked -> readChunked(input)
            contentLen != null && contentLen >= 0 -> readExact(input, contentLen)
            isBodylessResponse -> ByteArray(0)
            else -> input.readBytes()
        }
        return EsclHttpResponse(code, headers, body)
    }

    private fun readHeaderBytes(input: InputStream): ByteArray? {
        val baos = ByteArrayOutputStream(512)
        var state = 0
        while (baos.size() < 65536) {
            val b = input.read()
            if (b < 0) return if (baos.size() == 0) null else baos.toByteArray()
            baos.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return baos.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return baos.toByteArray()
    }

    private fun readExact(input: InputStream, count: Int): ByteArray {
        if (count <= 0) return ByteArray(0)
        val out = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val r = input.read(out, offset, count - offset)
            if (r < 0) return out.copyOf(offset)
            offset += r
        }
        return out
    }

    private fun readLine(input: InputStream): String? {
        val baos = ByteArrayOutputStream(64)
        var prevCr = false
        while (baos.size() < 4096) {
            val b = input.read()
            if (b < 0) return if (baos.size() == 0) null else String(baos.toByteArray(), StandardCharsets.US_ASCII)
            if (b == '\n'.code) {
                val arr = baos.toByteArray()
                val len = if (prevCr && arr.isNotEmpty()) arr.size - 1 else arr.size
                return String(arr, 0, len, StandardCharsets.US_ASCII)
            }
            prevCr = (b == '\r'.code)
            baos.write(b)
        }
        return String(baos.toByteArray(), StandardCharsets.US_ASCII)
    }

    private fun readChunked(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream(16384)
        while (true) {
            val sizeLine = readLine(input) ?: break
            val hex = sizeLine.substringBefore(';').trim()
            if (hex.isEmpty()) continue
            val chunkSize = hex.toIntOrNull(16) ?: break
            if (chunkSize <= 0) {
                while (true) {
                    val t = readLine(input) ?: break
                    if (t.isEmpty()) break
                }
                break
            }
            out.write(readExact(input, chunkSize))
            readLine(input)
        }
        return out.toByteArray()
    }
}
