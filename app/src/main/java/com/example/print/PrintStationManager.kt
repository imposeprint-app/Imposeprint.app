package com.example.print

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import com.example.util.AppLogger
import com.example.model.PaperSize
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetOrientation
import com.example.util.PdfPrintHelper
import com.example.util.SheetExportFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs

enum class PrintStationProtocol(val label: String, val defaultPort: Int) {
    SYSTEM_PLUGINS("Android Print Spooler", 0),
    IPPS("TLS Encrypted IPPS", 443),
    IPP("Wi-Fi / LAN IPP", 631),
    RAW_9100("Direct Raw TCP", 9100)
}

data class InstalledPrintPlugin(
    val label: String,
    val packageName: String,
    val serviceName: String,
    val isEnabled: Boolean = true
)

data class InstalledThirdPartyPrintApp(
    val label: String,
    val packageName: String,
    val isKnownPrinterApp: Boolean = false
)

enum class PrinterLiveStatus(val label: String, val shortLabel: String) {
    READY("Ready", "Ready"),
    BUSY("Busy • Printing", "Busy"),
    SLEEP("Sleeping", "Sleep"),
    ATTENTION("Attention Needed", "Alert"),
    OFFLINE("Offline", "Offline"),
    UNKNOWN("Not Scanned", "Checking")
}

data class PrinterInkSupply(
    val name: String,
    val levelPercent: Int, // 0..100, -3 = sufficient/OK, -2 = unknown, -1 = unavailable
    val colorHex: String = "#1E293B",
    val type: String = ""
) {
    val hasNumericLevel: Boolean get() = levelPercent in 0..100
    val isOkStatusOnly: Boolean get() = levelPercent == -3
    val isEmpty: Boolean get() = levelPercent == 0
    val isLow: Boolean get() = levelPercent in 1..15

    val displayLevel: String
        get() = when {
            levelPercent in 0..100 -> "$levelPercent%"
            levelPercent == -3 -> "OK"
            else -> "—"
        }

    val isTriColor: Boolean
        get() = name.contains("tri", ignoreCase = true) ||
            name.contains("color", ignoreCase = true) && !name.contains("black", ignoreCase = true) &&
            !name.contains("cyan", ignoreCase = true) && !name.contains("magenta", ignoreCase = true) &&
            !name.contains("yellow", ignoreCase = true) ||
            colorHex.count { it == '#' } >= 2

    val compactLabel: String
        get() {
            val lower = name.lowercase()
            return when {
                isTriColor -> "CMY"
                "photo black" in lower -> "PBK"
                "black" in lower -> "K"
                "light cyan" in lower -> "LC"
                "cyan" in lower -> "C"
                "light magenta" in lower -> "LM"
                "magenta" in lower -> "M"
                "yellow" in lower -> "Y"
                "gray" in lower || "grey" in lower -> "GY"
                else -> name.trim().take(6)
            }
        }
}

data class PrinterPaperTray(
    val name: String,
    val mediaLabel: String = "",
    val levelPercent: Int? = null,
    val statusLabel: String = "Ready",
    val isEmpty: Boolean = false,
    val isLow: Boolean = false
)

data class IppPrinterCapabilities(
    val documentFormats: Set<String> = emptySet(),
    val sidesSupported: Set<String> = emptySet(),
    val colorSupported: Boolean? = null,
    val colorModesSupported: Set<String> = emptySet(),
    val pwgRasterTypes: Set<String> = emptySet(),
    val supportedDpis: Set<Int> = emptySet(),
    val supportedQualities: Set<Int> = emptySet(),
    val mediaSupported: Set<String> = emptySet(),
    val mediaReady: List<String> = emptyList(),
    val inkSupplies: List<PrinterInkSupply> = emptyList(),
    val paperTrays: List<PrinterPaperTray> = emptyList(),
    val isAcceptingJobs: Boolean? = null,
    val makeAndModel: String = "",
    val printerState: Int = 0, // 3=Idle, 4=Processing, 5=Stopped
    val stateReasons: Set<String> = emptySet(),
    val isEncryptedConnection: Boolean = false,
    val scannedAtMs: Long = 0L
) {
    val isScanned: Boolean get() = scannedAtMs > 0L

    val supportsPdf: Boolean
        get() = documentFormats.any { it.equals("application/pdf", ignoreCase = true) }

    val supportsPwgRaster: Boolean
        get() = documentFormats.any { it.equals("image/pwg-raster", ignoreCase = true) }

    val supportsSGray: Boolean
        get() = pwgRasterTypes.any { it.equals("sgray_8", ignoreCase = true) }

    val supportsDuplex: Boolean
        get() = sidesSupported.any { it.startsWith("two-sided", ignoreCase = true) }

    /** True when the printer explicitly reported sides-supported and only allows one-sided. */
    val duplexKnownUnsupported: Boolean
        get() = sidesSupported.isNotEmpty() && !supportsDuplex

    /** False only when printer explicitly reported monochrome-only capability. */
    val supportsColor: Boolean
        get() = when {
            colorSupported == false -> false
            colorModesSupported.isNotEmpty() &&
                colorModesSupported.none { it.equals("color", ignoreCase = true) || it.equals("auto", ignoreCase = true) } -> false
            else -> true
        }

    /**
     * Live hardware state indicator (Ready, Busy / Printing, Sleeping, Attention Needed, Offline)
     * derived from real IPP printer-state + printer-state-reasons telemetry.
     */
    val liveStatus: PrinterLiveStatus
        get() {
            val lowerReasons = stateReasons.map { it.lowercase() }
            fun hasReason(vararg tokens: String): Boolean =
                lowerReasons.any { r -> tokens.any { r.contains(it) } }

            return when {
                hasReason("offline", "shutdown", "timed-out") -> PrinterLiveStatus.OFFLINE
                printerState == 5 || hasReason(
                    "media-empty", "media-needed", "media-jam", "cover-open", "door-open",
                    "interlock-open", "paused", "marker-supply-empty", "toner-empty", "output-area-full"
                ) -> PrinterLiveStatus.ATTENTION
                printerState == 4 || hasReason(
                    "processing", "spool-area-full", "connecting-to-device", "warming-up", "moving-to-paused", "busy"
                ) -> PrinterLiveStatus.BUSY
                hasReason("sleep", "energy-save", "standby", "power-save", "hibernate", "low-power") -> PrinterLiveStatus.SLEEP
                isAcceptingJobs == false -> PrinterLiveStatus.BUSY
                printerState == 3 || isScanned -> PrinterLiveStatus.READY
                else -> PrinterLiveStatus.UNKNOWN
            }
        }

    val printerStateLabel: String
        get() = liveStatus.label

    fun supportsSides(ippSides: String): Boolean {
        if (sidesSupported.isEmpty()) return ippSides == "one-sided"
        return sidesSupported.any { it.equals(ippSides, ignoreCase = true) }
    }

    /**
     * Maps Draft / Normal / Best to the actual DPI supported by this individual printer.
     */
    fun resolveDpiForQuality(quality: PrintStationQuality): Int {
        val sorted = supportedDpis.filter { it in 100..1200 }.sorted()
        if (sorted.isEmpty()) return quality.dpi
        return when (quality) {
            PrintStationQuality.DRAFT -> {
                sorted.firstOrNull { it in 150..210 }
                    ?: sorted.first()
            }
            PrintStationQuality.NORMAL -> {
                if (300 in sorted) 300
                else sorted.minByOrNull { abs(it - 300) } ?: 300
            }
            PrintStationQuality.BEST -> {
                sorted.lastOrNull { it <= 600 }
                    ?: sorted.last()
            }
        }
    }

    /**
     * Resolves a safe rasterization DPI (capped to 600 DPI max, honoring individual printer DPI).
     */
    fun resolveBestRasterDpi(quality: PrintStationQuality): Int {
        return resolveDpiForQuality(quality).coerceIn(150, 600)
    }
}

data class PrintStationPrinter(
    val id: String,
    val name: String,
    val description: String,
    val protocol: PrintStationProtocol,
    val host: String = "",
    val port: Int = 0,
    val resourcePath: String = "/ipp/print",
    val fallbackIppPort: Int = 0,
    val fallbackIppsPort: Int = 0,
    val fallbackRawPort: Int = 0,
    val advertisedPdls: List<String> = emptyList(),
    val isManual: Boolean = false,
    val isAvailable: Boolean = true,
    val uuid: String = ""
) {
    val isSystemPluginBackend: Boolean get() = protocol == PrintStationProtocol.SYSTEM_PLUGINS
    val isEncrypted: Boolean get() = protocol == PrintStationProtocol.IPPS || fallbackIppsPort > 0

    val brand: PrinterBrand get() = PrinterBrand.detect(name, description)

    val endpointLabel: String
        get() = when (protocol) {
            PrintStationProtocol.SYSTEM_PLUGINS -> description
            PrintStationProtocol.IPPS -> "TLS Secure IPPS • $host:$port"
            PrintStationProtocol.IPP -> "Local LAN IPP • $host:$port"
            PrintStationProtocol.RAW_9100 -> "Direct Raw TCP • $host:$port"
        }
}

enum class PrintStationDuplexMode(val label: String, val ippSidesValue: String) {
    SIMPLEX("Single-Sided", "one-sided"),
    LONG_EDGE("2-Sided Long Edge", "two-sided-long-edge"),
    SHORT_EDGE("2-Sided Short Edge", "two-sided-short-edge")
}

enum class PrintStationColorMode(val label: String, val ippColorValue: String) {
    COLOR("Full Color", "color"),
    MONOCHROME("Monochrome (Eco)", "monochrome")
}

/**
 * Individual printer quality tiers arranged strictly as Draft, Normal, and Best.
 * Each printer dynamically resolves the exact supported DPI via [IppPrinterCapabilities.resolveDpiForQuality].
 */
enum class PrintStationQuality(
    val label: String,
    val shortLabel: String,
    val dpi: Int,
    val ippQualityEnum: Int,
    val optimizationPreset: PdfOptimizationPreset
) {
    DRAFT("Draft", "Draft", 150, 3, PdfOptimizationPreset.FEATHERLIGHT_CLEAR),
    NORMAL("Normal", "Normal", 300, 4, PdfOptimizationPreset.PRINT_MASTER),
    BEST("Best", "Best", 600, 5, PdfOptimizationPreset.ARCHIVAL_LOSSLESS);

    companion object {
        fun fromPreset(preset: PdfOptimizationPreset): PrintStationQuality = when (preset) {
            PdfOptimizationPreset.FEATHERLIGHT_CLEAR -> DRAFT
            PdfOptimizationPreset.PRINT_MASTER -> NORMAL
            PdfOptimizationPreset.ARCHIVAL_LOSSLESS -> BEST
        }

        fun fromStoredName(raw: String?): PrintStationQuality = when (raw?.uppercase()) {
            "DRAFT", "FAST_210" -> DRAFT
            "BEST", "PRO_LOSSLESS" -> BEST
            else -> NORMAL
        }
    }
}

enum class PrintStationJobSource(val label: String) {
    IN_APP("In-App"),
    SYSTEM_PLUGIN("System Spooler")
}

enum class PrintStationJobStatus(val label: String) {
    QUEUED("Queued"),
    PRINTING("Printing"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELED("Canceled")
}

data class PrintStationJob(
    val id: String,
    val title: String,
    val filePath: String,
    val source: PrintStationJobSource = PrintStationJobSource.IN_APP,
    val printerId: String = PrintStationManager.IN_APP_STATION_ID,
    val printerName: String = PrintStationManager.IN_APP_STATION_NAME,
    val copies: Int = 1,
    val colorMode: PrintStationColorMode = PrintStationColorMode.COLOR,
    val duplexMode: PrintStationDuplexMode = PrintStationDuplexMode.LONG_EDGE,
    val quality: PrintStationQuality = PrintStationQuality.NORMAL,
    val sheetFilter: SheetExportFilter = SheetExportFilter.ALL,
    val paperSize: PaperSize = PaperSize.A4,
    val orientation: SheetOrientation = SheetOrientation.AUTO,
    val pageCount: Int = 1,
    val fileSizeBytes: Long = 0L,
    val status: PrintStationJobStatus = PrintStationJobStatus.QUEUED,
    val statusDetail: String = "Ready in Print Station",
    val progress: Float = 0f,
    val createdAtMs: Long = System.currentTimeMillis(),
    val remoteJobId: Int = -1,
    val remoteJobUri: String = "",
    val remoteHost: String = "",
    val remotePort: Int = 0,
    val remoteUseTls: Boolean = false,
    val remoteResourcePath: String = "/ipp/print",
    val errorCode: String = ""
)

data class PrintDispatchResult(
    val success: Boolean,
    val message: String,
    val job: PrintStationJob? = null,
    val suggestRasterFallback: Boolean = false,
    val remoteJobId: Int = -1,
    val remoteJobUri: String = "",
    val errorCode: String = "",
    val payloadSent: Boolean = false
)

data class IppJobResponseInfo(
    val statusCode: Int,
    val jobId: Int = -1,
    val jobUri: String = "",
    val jobState: Int = 0, // 3=pending, 4=held, 5=processing, 6=stopped, 7=canceled, 8=aborted, 9=completed
    val jobStateReasons: Set<String> = emptySet(),
    val statusMessage: String = ""
)

/**
 * In-App Print Station backend with:
 * - TLS 1.2/1.3 IPPS priority (with TOFU SHA-256 certificate pinning via [LocalLanTlsPinStore])
 * - Live individual printer capability scanning (`Get-Printer-Attributes`)
 * - Proper HTTP/1.1 Content-Length & chunked framing (eliminating false Read-Timed-Out errors)
 * - Accurate remote IPP job confirmation (`job-id` + `Get-Job-Attributes` polling)
 * - Real remote IPP `Cancel-Job` (`0x0008`) support
 * - Brand-specific error code diagnosis ([PrinterErrorCatalog])
 * - Universal driverless PDF + PWG Raster (PWG 5102.4) printing
 */
object PrintStationManager {

    private const val TAG = "PrintStationManager"
    const val IN_APP_STATION_ID = "pageweaver_inapp_station"
    const val IN_APP_STATION_NAME = "Android Print Spooler"

    private const val PREFS_NAME = "pageweaver_print_station_prefs"
    private const val KEY_MANUAL_PRINTERS = "manual_printers_json"
    private const val JOBS_DIR_NAME = "print_station_jobs"
    private const val JOBS_INDEX_FILE = "jobs_index.json"
    private const val MAX_STORED_JOBS = 40

    private val SERVICE_TYPES = listOf("_ipps._tcp.", "_ipp._tcp.", "_pdl-datastream._tcp.")

    @Volatile
    var systemPluginBackendPrinter = PrintStationPrinter(
        id = IN_APP_STATION_ID,
        name = IN_APP_STATION_NAME,
        description = "Opens Android System Print Menu (Installed Print Services, Save as PDF)",
        protocol = PrintStationProtocol.SYSTEM_PLUGINS,
        isManual = false,
        isAvailable = true
    )
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ImposePrint-NsdResolver").apply { isDaemon = true }
    }

    // Keyed by normalized IP/host so one physical printer with :443, :631, and :9100 appears once
    private val discoveredPrintersByHost = ConcurrentHashMap<String, PrintStationPrinter>()
    private val manualPrintersMap = ConcurrentHashMap<String, PrintStationPrinter>()
    private val activeDispatchJobs = ConcurrentHashMap<String, Job>()
    private val activeSockets = ConcurrentHashMap<String, Socket>()
    private val lastSystemHandoffMsByJobId = ConcurrentHashMap<String, Long>()
    private val legacyResolveQueue = ArrayDeque<Pair<NsdServiceInfo, String>>()
    private var legacyResolveInFlight = false
    private val legacyResolveTimeoutJobs = mutableListOf<Job>()

    @Volatile
    private var initialized = false
    @Volatile
    private var lastPluginRefreshMs = 0L
    private var appContextRef: Context? = null
    private var nsdManager: NsdManager? = null
    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val activeServiceCallbacks = mutableListOf<Any>()
    private val nsdLock = Any()
    private val jobsLock = Any()

    private val _installedPlugins = MutableStateFlow<List<InstalledPrintPlugin>>(emptyList())
    val installedPlugins: StateFlow<List<InstalledPrintPlugin>> = _installedPlugins.asStateFlow()

    private val _installedPrintApps = MutableStateFlow<List<InstalledThirdPartyPrintApp>>(emptyList())
    val installedPrintApps: StateFlow<List<InstalledThirdPartyPrintApp>> = _installedPrintApps.asStateFlow()

    private val _printers = MutableStateFlow<List<PrintStationPrinter>>(listOf(systemPluginBackendPrinter))
    val printers: StateFlow<List<PrintStationPrinter>> = _printers.asStateFlow()

    private val _printerCapabilities = MutableStateFlow<Map<String, IppPrinterCapabilities>>(emptyMap())
    val printerCapabilities: StateFlow<Map<String, IppPrinterCapabilities>> = _printerCapabilities.asStateFlow()

    private val _scanningCapabilityPrinterIds = MutableStateFlow<Set<String>>(emptySet())
    val scanningCapabilityPrinterIds: StateFlow<Set<String>> = _scanningCapabilityPrinterIds.asStateFlow()

    private val _jobs = MutableStateFlow<List<PrintStationJob>>(emptyList())
    val jobs: StateFlow<List<PrintStationJob>> = _jobs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    fun ensureInitialized(context: Context) {
        val ctx = context.applicationContext
        appContextRef = ctx
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            loadManualPrinters(ctx)
            loadJobsIndex(ctx)
            refreshInstalledPrintPlugins(ctx, force = true)
            rebuildPrintersList()
            initialized = true
        }
    }

    fun ensureInitializedAsync(context: Context) {
        val ctx = context.applicationContext
        appContextRef = ctx
        if (initialized) return
        scope.launch { ensureInitialized(ctx) }
    }

    fun getDiscoveredLanHosts(): List<PrintStationPrinter> =
        (discoveredPrintersByHost.values + manualPrintersMap.values)
            .distinctBy { it.host }

    private val KNOWN_PRINTER_APP_KEYWORDS = listOf(
        "mopria", "epson", "canon", "brother", "nokoprint", "printhand",
        "pantum", "xerox", "kyocera", "lexmark", "ricoh", "konica",
        "samsung", "rawbt", "hammermill", "airprint", "printservice",
        "printer", "spooler", "iprint", "print"
    )
    private val KNOWN_PRINTER_APP_TOKENS = setOf("hp", "sharp")
    private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

    internal fun isKnownThirdPartyPrinterApp(label: String, packageName: String): Boolean {
        val hay = "${label.lowercase()} ${packageName.lowercase()}"
        if (KNOWN_PRINTER_APP_KEYWORDS.any { hay.contains(it) }) return true
        val tokens = hay.split(TOKEN_SPLIT_REGEX)
        return tokens.any { it in KNOWN_PRINTER_APP_TOKENS }
    }

    internal fun normalizeHostKey(rawHost: String): String {
        val stripped = rawHost.trim()
            .removePrefix("[")
            .removeSuffix("]")
            .substringBefore('%')
            .trimEnd('.')
            .lowercase()
        return stripped
    }

    internal fun normalizeUuidKey(rawUuid: String): String =
        rawUuid.trim()
            .lowercase()
            .removePrefix("urn:uuid:")
            .removePrefix("uuid:")
            .takeIf { it.length >= 8 }
            .orEmpty()

    private fun isIpv4Address(host: String): Boolean =
        host.count { it == '.' } == 3 && host.all { it.isDigit() || it == '.' }

    fun refreshInstalledPrintPlugins(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPluginRefreshMs < 15_000L && _installedPlugins.value.isNotEmpty()) {
            return
        }
        lastPluginRefreshMs = now
        try {
            val appCtx = context.applicationContext
            val pm = appCtx.packageManager
            val enabledRaw = runCatching {
                Settings.Secure.getString(appCtx.contentResolver, "enabled_print_services").orEmpty()
            }.getOrDefault("")
            val enabledComponents = enabledRaw.split(':')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            val intent = Intent("android.printservice.PrintService")
            val legacyFlags = PackageManager.GET_META_DATA or PackageManager.MATCH_ALL
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(legacyFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(intent, legacyFlags)
            }
            val plugins = resolved
                .mapNotNull { info ->
                    val svc = info.serviceInfo ?: return@mapNotNull null
                    if (svc.packageName == appCtx.packageName) return@mapNotNull null
                    val serviceLabel = runCatching { info.loadLabel(pm).toString().trim() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    val appLabel = runCatching { pm.getApplicationLabel(svc.applicationInfo).toString().trim() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    val label = serviceLabel ?: appLabel ?: svc.packageName
                    val componentKey = "${svc.packageName}/${svc.name}"
                    val shortComponentKey = if (svc.name.startsWith(svc.packageName)) {
                        "${svc.packageName}/${svc.name.removePrefix(svc.packageName)}"
                    } else {
                        componentKey
                    }
                    // If enabled_print_services is unreadable/empty on a restricted ROM, keep as enabled=true
                    // rather than falsely warning every plugin is disabled.
                    val isEnabled = enabledComponents.isEmpty() ||
                        componentKey in enabledComponents ||
                        shortComponentKey in enabledComponents ||
                        enabledComponents.any { it.startsWith("${svc.packageName}/") }
                    InstalledPrintPlugin(
                        label = label,
                        packageName = svc.packageName,
                        serviceName = svc.name,
                        isEnabled = isEnabled
                    )
                }
                .distinctBy { it.packageName + "/" + it.serviceName }
                .sortedWith(compareByDescending<InstalledPrintPlugin> { it.isEnabled }.thenBy { it.label.lowercase() })

            _installedPlugins.value = plugins

            // Also detect third-party PDF printing companion apps (e.g., HP Smart, NokoPrint, PrintHand, Canon PRINT)
            val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "application/pdf" }
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(android.net.Uri.parse("content://example/document.pdf"), "application/pdf")
            }
            val actFlags = PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_ALL
            val sendApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(sendIntent, PackageManager.ResolveInfoFlags.of(actFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(sendIntent, actFlags)
            }
            val viewApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(viewIntent, PackageManager.ResolveInfoFlags.of(actFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(viewIntent, actFlags)
            }
            val pluginPackages = plugins.map { it.packageName }.toSet()
            val detectedPrintApps = (sendApps + viewApps)
                .mapNotNull { info ->
                    val act = info.activityInfo ?: return@mapNotNull null
                    if (act.packageName == appCtx.packageName) return@mapNotNull null
                    val appLabel = runCatching {
                        pm.getApplicationLabel(act.applicationInfo).toString().trim()
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val isKnown = isKnownThirdPartyPrinterApp(appLabel, act.packageName)
                    if (!isKnown) return@mapNotNull null
                    InstalledThirdPartyPrintApp(
                        label = appLabel,
                        packageName = act.packageName,
                        isKnownPrinterApp = act.packageName in pluginPackages || isKnown
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
            _installedPrintApps.value = detectedPrintApps

            val enabledCount = plugins.count { it.isEnabled }
            val summary = when {
                plugins.isNotEmpty() -> {
                    val names = plugins.joinToString(", ") {
                        if (it.isEnabled) it.label else "${it.label} (Off)"
                    }
                    if (enabledCount < plugins.size) {
                        "System Menu • $enabledCount/${plugins.size} on • $names"
                    } else {
                        "System Menu • $names"
                    }
                }
                detectedPrintApps.isNotEmpty() ->
                    "System Menu • Apps: ${detectedPrintApps.take(4).joinToString(", ") { it.label }}"
                else -> "Opens Android System Print Menu (Installed Print Services, Save as PDF)"
            }
            systemPluginBackendPrinter = systemPluginBackendPrinter.copy(description = summary)
            rebuildPrintersList()
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to query installed Android print plugins", t)
        }
    }

    fun getSpoolDirectory(context: Context): File {
        val dir = File(context.applicationContext.filesDir, JOBS_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    // =========================================================================
    // DEDUPLICATED LAN / WI-FI PRINTER DISCOVERY (Android NsdManager)
    // =========================================================================

    fun startDiscovery(context: Context) {
        val ctx = context.applicationContext
        scope.launch {
            ensureInitialized(ctx)
            refreshInstalledPrintPlugins(ctx, force = false)
            synchronized(nsdLock) {
                stopDiscoveryInternal()
                val manager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager
                if (manager == null) {
                    _isScanning.value = false
                    return@synchronized
                }
                nsdManager = manager
                var startedAny = false
                SERVICE_TYPES.forEach { serviceType ->
                    val listener = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {
                            _isScanning.value = true
                        }

                        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                            resolveDiscoveredService(ctx, manager, serviceInfo, serviceType)
                        }

                        override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                        override fun onDiscoveryStopped(serviceType: String) = Unit

                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                            AppLogger.w(TAG, "NSD startDiscovery failed for $serviceType (code=$errorCode)")
                        }

                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                            AppLogger.w(TAG, "NSD stopDiscovery failed for $serviceType (code=$errorCode)")
                        }
                    }
                    try {
                        manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                        activeListeners.add(listener)
                        startedAny = true
                    } catch (t: Throwable) {
                        AppLogger.w(TAG, "Unable to start NSD discovery for $serviceType", t)
                    }
                }
                _isScanning.value = startedAny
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
        val manager = nsdManager
        legacyResolveQueue.clear()
        legacyResolveInFlight = false
        legacyResolveTimeoutJobs.forEach { it.cancel() }
        legacyResolveTimeoutJobs.clear()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activeServiceCallbacks.forEach { cb ->
                try {
                    (cb as? NsdManager.ServiceInfoCallback)?.let { manager?.unregisterServiceInfoCallback(it) }
                } catch (_: Throwable) {
                }
            }
            activeServiceCallbacks.clear()
        }
        activeListeners.forEach { listener ->
            try {
                manager?.stopServiceDiscovery(listener)
            } catch (_: Throwable) {
            }
        }
        activeListeners.clear()
        _isScanning.value = false
    }

    /**
     * Prefer TLS-encrypted IPPS (:443) first for secure local printing, falling back cleanly
     * to IPP (:631) if a printer's firmware doesn't support TLS.
     */
    private fun protocolPriority(protocol: PrintStationProtocol): Int = when (protocol) {
        PrintStationProtocol.IPPS -> 4
        PrintStationProtocol.IPP -> 3
        PrintStationProtocol.RAW_9100 -> 1
        PrintStationProtocol.SYSTEM_PLUGINS -> 0
    }

    internal fun mergeDiscoveredPrinter(
        existing: PrintStationPrinter?,
        incoming: PrintStationPrinter
    ): PrintStationPrinter {
        if (existing == null) return incoming
        val bestRawPort = maxOf(
            if (existing.protocol == PrintStationProtocol.RAW_9100) existing.port else existing.fallbackRawPort,
            if (incoming.protocol == PrintStationProtocol.RAW_9100) incoming.port else incoming.fallbackRawPort
        )
        val bestIppPort = maxOf(
            if (existing.protocol == PrintStationProtocol.IPP) existing.port else existing.fallbackIppPort,
            if (incoming.protocol == PrintStationProtocol.IPP) incoming.port else incoming.fallbackIppPort
        )
        val bestIppsPort = maxOf(
            if (existing.protocol == PrintStationProtocol.IPPS) existing.port else existing.fallbackIppsPort,
            if (incoming.protocol == PrintStationProtocol.IPPS) incoming.port else incoming.fallbackIppsPort
        )
        val mergedPdls = (existing.advertisedPdls + incoming.advertisedPdls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        val mergedUuid = normalizeUuidKey(incoming.uuid).ifBlank { normalizeUuidKey(existing.uuid) }
        val primary = if (protocolPriority(incoming.protocol) >= protocolPriority(existing.protocol)) {
            incoming
        } else {
            existing
        }
        // Prefer IPv4 address over IPv6 when merging dual-stack announcements for the same physical printer
        val chosenHost = when {
            isIpv4Address(primary.host) -> primary.host
            isIpv4Address(existing.host) -> existing.host
            isIpv4Address(incoming.host) -> incoming.host
            else -> primary.host
        }
        val bestName = listOf(primary.name, existing.name, incoming.name)
            .firstOrNull { it.isNotBlank() && !it.startsWith("Network Printer") }
            ?: primary.name
        val normHost = normalizeHostKey(chosenHost)
        return primary.copy(
            id = if (existing.isManual && !incoming.isManual) "lan_$normHost" else if (existing.isManual && incoming.isManual) existing.id else "lan_$normHost",
            name = bestName,
            host = chosenHost,
            fallbackIppPort = bestIppPort,
            fallbackIppsPort = bestIppsPort,
            fallbackRawPort = bestRawPort,
            advertisedPdls = mergedPdls,
            description = "${primary.protocol.label} • $chosenHost:${primary.port}",
            uuid = mergedUuid
        )
    }

    internal fun deduplicatePrintersList(
        discovered: Collection<PrintStationPrinter>,
        manual: Collection<PrintStationPrinter>
    ): List<PrintStationPrinter> {
        val mergedByKey = LinkedHashMap<String, PrintStationPrinter>()
        fun findMatchingKey(candidate: PrintStationPrinter): String? {
            val normHost = normalizeHostKey(candidate.host)
            val normUuid = normalizeUuidKey(candidate.uuid)
            if (normHost.isNotBlank()) {
                if (mergedByKey.containsKey("host:$normHost")) return "host:$normHost"
                val byHostValue = mergedByKey.entries.firstOrNull {
                    normalizeHostKey(it.value.host) == normHost
                }
                if (byHostValue != null) return byHostValue.key
            }
            if (normUuid.isNotBlank()) {
                val byUuid = mergedByKey.entries.firstOrNull {
                    normalizeUuidKey(it.value.uuid) == normUuid
                }
                if (byUuid != null) return byUuid.key
            }
            return null
        }

        fun putMerged(matchKey: String, merged: PrintStationPrinter) {
            val newKey = "host:${normalizeHostKey(merged.host).ifBlank { merged.id }}"
            if (newKey != matchKey) {
                mergedByKey.remove(matchKey)
            }
            mergedByKey[newKey] = merged
        }

        for (p in discovered.sortedBy { it.name.lowercase() }) {
            val matchKey = findMatchingKey(p)
            if (matchKey != null) {
                putMerged(matchKey, mergeDiscoveredPrinter(mergedByKey[matchKey], p))
            } else {
                val key = "host:${normalizeHostKey(p.host).ifBlank { p.id }}"
                mergedByKey[key] = p
            }
        }
        for (m in manual.sortedBy { it.name.lowercase() }) {
            val matchKey = findMatchingKey(m)
            if (matchKey != null) {
                // Keep live discovered TLS/capabilities while merging manual fallback ports
                val existing = mergedByKey[matchKey]!!
                putMerged(
                    matchKey,
                    mergeDiscoveredPrinter(existing, m).copy(
                        isManual = true,
                        id = existing.id
                    )
                )
            } else {
                val key = "host:${normalizeHostKey(m.host).ifBlank { m.id }}"
                mergedByKey[key] = m
            }
        }
        return mergedByKey.values.sortedBy { it.name.lowercase() }
    }

    internal fun shouldAllowProtocolFallback(result: PrintDispatchResult): Boolean =
        !result.success &&
            !result.payloadSent &&
            result.remoteJobId <= 0 &&
            result.errorCode != "TLS-PIN"

    private fun pumpLegacyResolveQueue(appContext: Context, manager: NsdManager) {
        val next = synchronized(nsdLock) {
            if (legacyResolveInFlight || legacyResolveQueue.isEmpty()) return
            legacyResolveInFlight = true
            legacyResolveQueue.removeFirst()
        }
        val (serviceInfo, serviceType) = next
        val timeoutJob = scope.launch {
            delay(4500L)
            synchronized(nsdLock) {
                if (legacyResolveInFlight) {
                    legacyResolveInFlight = false
                }
            }
            pumpLegacyResolveQueue(appContext, manager)
        }
        synchronized(nsdLock) { legacyResolveTimeoutJobs.add(timeoutJob) }
        try {
            @Suppress("DEPRECATION")
            manager.resolveService(
                serviceInfo,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                        timeoutJob.cancel()
                        synchronized(nsdLock) {
                            legacyResolveTimeoutJobs.remove(timeoutJob)
                            legacyResolveInFlight = false
                            if (errorCode == NsdManager.FAILURE_ALREADY_ACTIVE) {
                                legacyResolveQueue.addLast(info to serviceType)
                            }
                        }
                        pumpLegacyResolveQueue(appContext, manager)
                    }

                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        timeoutJob.cancel()
                        synchronized(nsdLock) {
                            legacyResolveTimeoutJobs.remove(timeoutJob)
                            legacyResolveInFlight = false
                        }
                        registerResolvedPrinter(appContext, resolved, serviceType)
                        pumpLegacyResolveQueue(appContext, manager)
                    }
                }
            )
        } catch (t: Throwable) {
            timeoutJob.cancel()
            synchronized(nsdLock) {
                legacyResolveTimeoutJobs.remove(timeoutJob)
                legacyResolveInFlight = false
            }
            AppLogger.w(TAG, "Failed to resolve NSD printer ${serviceInfo.serviceName}", t)
            pumpLegacyResolveQueue(appContext, manager)
        }
    }

    private fun registerResolvedPrinter(
        appContext: Context,
        resolved: NsdServiceInfo,
        serviceType: String
    ): Boolean {
        val rawHostAddress = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            resolved.hostAddresses.firstOrNull { it.hostAddress?.contains('.') == true }?.hostAddress
                ?: resolved.hostAddresses.firstOrNull()?.hostAddress
        } else {
            @Suppress("DEPRECATION")
            resolved.host?.hostAddress
        } ?: return false

        val cleanHost = rawHostAddress.substringBefore('%').trim()
        val normHost = normalizeHostKey(cleanHost)
        if (normHost.isBlank()) return false

        val isIpps = serviceType.contains("_ipps.")
        val isRaw = serviceType.contains("pdl")
        val protocol = when {
            isRaw -> PrintStationProtocol.RAW_9100
            isIpps -> PrintStationProtocol.IPPS
            else -> PrintStationProtocol.IPP
        }
        val port = resolved.port.takeIf { it > 0 } ?: protocol.defaultPort
        val attrs = resolved.attributes
        val rpRaw = attrs?.get("rp")?.toString(StandardCharsets.UTF_8)?.trim().orEmpty()
        val resourcePath = when {
            rpRaw.isBlank() -> "/ipp/print"
            rpRaw.startsWith("/") -> rpRaw
            else -> "/$rpRaw"
        }
        val pdlRaw = attrs?.get("pdl")?.toString(StandardCharsets.UTF_8).orEmpty()
        val pdls = pdlRaw.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val txtUuid = (attrs?.get("UUID") ?: attrs?.get("uuid"))
            ?.toString(StandardCharsets.UTF_8)
            .orEmpty()
            .let(::normalizeUuidKey)
        val friendlyName = resolved.serviceName.trim()
            .ifBlank { attrs?.get("ty")?.toString(StandardCharsets.UTF_8)?.trim().orEmpty() }
            .ifBlank { "Network Printer ($cleanHost)" }

        val incoming = PrintStationPrinter(
            id = "lan_$normHost",
            name = friendlyName,
            description = "${protocol.label} • $cleanHost:$port",
            protocol = protocol,
            host = cleanHost,
            port = port,
            resourcePath = resourcePath,
            fallbackIppPort = if (protocol == PrintStationProtocol.IPP) port else 0,
            fallbackIppsPort = if (protocol == PrintStationProtocol.IPPS) port else 0,
            fallbackRawPort = if (isRaw) port else 0,
            advertisedPdls = pdls,
            isManual = false,
            isAvailable = true,
            uuid = txtUuid
        )
        // Deduplicate by matching UUID across IPv4/IPv6 announcements as well as normalized host
        val existingUuidKey = if (txtUuid.isNotBlank()) {
            discoveredPrintersByHost.entries.firstOrNull {
                normalizeUuidKey(it.value.uuid) == txtUuid
            }?.key
        } else null
        val targetKey = existingUuidKey ?: normHost
        val merged = discoveredPrintersByHost.compute(targetKey) { _, existing ->
            mergeDiscoveredPrinter(existing, incoming)
        }
        // If merged host upgraded from IPv6 to IPv4, re-key cleanly to avoid split entries
        if (merged != null) {
            val mergedKey = normalizeHostKey(merged.host)
            if (mergedKey.isNotBlank() && mergedKey != targetKey) {
                discoveredPrintersByHost.remove(targetKey)
                discoveredPrintersByHost[mergedKey] = merged
            }
        }
        rebuildPrintersList()
        // Automatically scan individual printer capabilities in background once discovered
        if (merged != null && !_printerCapabilities.value.containsKey(merged.id)) {
            scanPrinterCapabilitiesAsync(appContext, merged, forceRefresh = false)
        }
        return isIpv4Address(cleanHost)
    }

    private fun resolveDiscoveredService(
        appContext: Context,
        manager: NsdManager,
        serviceInfo: NsdServiceInfo,
        serviceType: String
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val callback = object : NsdManager.ServiceInfoCallback {
                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                        synchronized(nsdLock) { activeServiceCallbacks.remove(this) }
                    }
                    override fun onServiceUpdated(updated: NsdServiceInfo) {
                        val gotIpv4 = registerResolvedPrinter(appContext, updated, serviceType)
                        if (gotIpv4) {
                            try {
                                manager.unregisterServiceInfoCallback(this)
                            } catch (_: Throwable) {
                            }
                            synchronized(nsdLock) { activeServiceCallbacks.remove(this) }
                        }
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
                // Clean up dual-stack IPv6-only listeners automatically after 5 seconds
                scope.launch {
                    delay(5000L)
                    try {
                        manager.unregisterServiceInfoCallback(callback)
                    } catch (_: Throwable) {
                    }
                    synchronized(nsdLock) { activeServiceCallbacks.remove(callback) }
                }
            } else {
                synchronized(nsdLock) {
                    legacyResolveQueue.addLast(serviceInfo to serviceType)
                }
                pumpLegacyResolveQueue(appContext, manager)
            }
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to resolve NSD printer ${serviceInfo.serviceName}", t)
        }
    }

    // =========================================================================
    // INDIVIDUAL PRINTER CAPABILITY SCANNING
    // =========================================================================

    fun scanPrinterCapabilitiesAsync(
        context: Context,
        printer: PrintStationPrinter,
        forceRefresh: Boolean = true
    ) {
        if (printer.isSystemPluginBackend || printer.protocol == PrintStationProtocol.RAW_9100 || printer.host.isBlank()) {
            return
        }
        val appCtx = context.applicationContext
        if (!forceRefresh && _printerCapabilities.value[printer.id]?.isScanned == true) return
        if (_scanningCapabilityPrinterIds.value.contains(printer.id)) return

        scope.launch {
            _scanningCapabilityPrinterIds.value = _scanningCapabilityPrinterIds.value + printer.id
            try {
                val scanned = scanPrinterCapabilities(appCtx, printer)
                if (scanned != null) {
                    _printerCapabilities.value = _printerCapabilities.value + (printer.id to scanned)
                }
            } finally {
                _scanningCapabilityPrinterIds.value = _scanningCapabilityPrinterIds.value - printer.id
            }
        }
    }

    suspend fun scanPrinterCapabilities(
        context: Context,
        printer: PrintStationPrinter
    ): IppPrinterCapabilities? = withContext(Dispatchers.IO) {
        if (printer.isSystemPluginBackend || printer.host.isBlank()) return@withContext null
        val appCtx = context.applicationContext

        // Try secure TLS IPPS first if available, then IPP fallback
        val attempts = buildList {
            if (printer.protocol == PrintStationProtocol.IPPS) {
                add(Triple(printer.port, true, printer.resourcePath))
                if (printer.fallbackIppPort > 0) add(Triple(printer.fallbackIppPort, false, printer.resourcePath))
            } else {
                if (printer.fallbackIppsPort > 0) add(Triple(printer.fallbackIppsPort, true, printer.resourcePath))
                add(Triple(printer.port, false, printer.resourcePath))
            }
        }.distinctBy { "${it.first}_${it.second}" }

        for ((port, useTls, path) in attempts) {
            val probePrinter = printer.copy(port = port, resourcePath = path)
            val caps = queryIppPrinterCapabilities(appCtx, probePrinter, useTls)
            if (caps != null) {
                val mergedFormats = buildSet {
                    addAll(printer.advertisedPdls)
                    addAll(caps.documentFormats)
                }
                val finalCaps = caps.copy(
                    documentFormats = mergedFormats,
                    isEncryptedConnection = useTls,
                    scannedAtMs = System.currentTimeMillis()
                )
                _printerCapabilities.value = _printerCapabilities.value + (printer.id to finalCaps)
                return@withContext finalCaps
            }
        }
        null
    }

    // =========================================================================
    // MANUAL NETWORK PRINTERS (PERSISTED)
    // =========================================================================

    fun addManualPrinter(
        context: Context,
        name: String,
        host: String,
        port: Int,
        protocol: PrintStationProtocol,
        resourcePath: String = "/ipp/print"
    ): PrintStationPrinter? {
        ensureInitialized(context)
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) return null
        val safePort = port.coerceIn(1, 65535)
        val cleanName = name.trim().ifBlank { "$cleanHost:$safePort" }
        val cleanPath = resourcePath.trim().let {
            when {
                it.isBlank() -> "/ipp/print"
                it.startsWith("/") -> it
                else -> "/$it"
            }
        }
        val effectiveProto = if (protocol == PrintStationProtocol.SYSTEM_PLUGINS) PrintStationProtocol.IPPS else protocol
        val normHost = normalizeHostKey(cleanHost)
        val existingManual = manualPrintersMap.values.firstOrNull { normalizeHostKey(it.host) == normHost }
        val printerId = existingManual?.id ?: "manual_${UUID.randomUUID().toString().take(8)}"
        val printer = PrintStationPrinter(
            id = printerId,
            name = cleanName,
            description = "${effectiveProto.label} • $cleanHost:$safePort",
            protocol = effectiveProto,
            host = cleanHost,
            port = safePort,
            resourcePath = cleanPath,
            fallbackIppPort = if (effectiveProto == PrintStationProtocol.IPP) safePort else if (effectiveProto == PrintStationProtocol.IPPS) 631 else 0,
            fallbackIppsPort = if (effectiveProto == PrintStationProtocol.IPPS) safePort else 0,
            fallbackRawPort = if (effectiveProto == PrintStationProtocol.RAW_9100) safePort else 0,
            isManual = true,
            isAvailable = true
        )
        manualPrintersMap[printer.id] = printer
        persistManualPrinters(context.applicationContext)
        rebuildPrintersList()
        scanPrinterCapabilitiesAsync(context.applicationContext, printer, forceRefresh = true)
        return printer
    }

    fun removeManualPrinter(context: Context, printerId: String) {
        ensureInitialized(context)
        val target = manualPrintersMap.remove(printerId)
            ?: _printers.value.find { it.id == printerId && it.isManual }?.let { p ->
                val norm = normalizeHostKey(p.host)
                val key = manualPrintersMap.entries.firstOrNull { normalizeHostKey(it.value.host) == norm }?.key
                key?.let { manualPrintersMap.remove(it) }
            }
        if (target != null) {
            persistManualPrinters(context.applicationContext)
            rebuildPrintersList()
        }
    }

    private fun rebuildPrintersList() {
        val list = buildList {
            addAll(deduplicatePrintersList(discoveredPrintersByHost.values, manualPrintersMap.values))
            add(systemPluginBackendPrinter)
        }
        _printers.value = list
    }

    private fun loadManualPrinters(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_MANUAL_PRINTERS, null) ?: return
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val host = obj.optString("host").takeIf { it.isNotBlank() } ?: continue
                val proto = runCatching {
                    PrintStationProtocol.valueOf(obj.optString("protocol", PrintStationProtocol.IPPS.name))
                }.getOrDefault(PrintStationProtocol.IPPS)
                val port = obj.optInt("port", proto.defaultPort).coerceIn(1, 65535)
                val name = obj.optString("name", "$host:$port")
                val resourcePath = obj.optString("resourcePath", "/ipp/print")
                manualPrintersMap[id] = PrintStationPrinter(
                    id = id,
                    name = name,
                    description = "${proto.label} • $host:$port",
                    protocol = proto,
                    host = host,
                    port = port,
                    resourcePath = resourcePath,
                    fallbackIppPort = if (proto == PrintStationProtocol.IPP) port else if (proto == PrintStationProtocol.IPPS) 631 else 0,
                    fallbackIppsPort = if (proto == PrintStationProtocol.IPPS) port else 0,
                    fallbackRawPort = if (proto == PrintStationProtocol.RAW_9100) port else 0,
                    isManual = true,
                    isAvailable = true
                )
            }
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to load saved manual printers", t)
        }
    }

    private fun persistManualPrinters(context: Context) {
        try {
            val arr = JSONArray()
            manualPrintersMap.values.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("host", p.host)
                        put("port", p.port)
                        put("protocol", p.protocol.name)
                        put("resourcePath", p.resourcePath)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MANUAL_PRINTERS, arr.toString())
                .apply()
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to persist manual printers", t)
        }
    }

    // =========================================================================
    // JOB QUEUE MANAGEMENT (PERSISTENT IN-APP SPOOL + REAL REMOTE CANCEL)
    // =========================================================================

    fun enqueueFromFile(
        context: Context,
        sourcePdfFile: File,
        title: String,
        printer: PrintStationPrinter,
        source: PrintStationJobSource = PrintStationJobSource.IN_APP,
        copies: Int = 1,
        colorMode: PrintStationColorMode = PrintStationColorMode.COLOR,
        duplexMode: PrintStationDuplexMode = PrintStationDuplexMode.LONG_EDGE,
        quality: PrintStationQuality = PrintStationQuality.NORMAL,
        sheetFilter: SheetExportFilter = SheetExportFilter.ALL,
        paperSize: PaperSize = PaperSize.A4,
        orientation: SheetOrientation = SheetOrientation.AUTO,
        pageCountHint: Int = 0
    ): PrintStationJob? {
        ensureInitialized(context)
        if (!sourcePdfFile.exists() || sourcePdfFile.length() == 0L) return null
        val jobId = "job_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val spoolFile = File(getSpoolDirectory(context), "$jobId.pdf")
        try {
            FileInputStream(sourcePdfFile).use { input ->
                FileOutputStream(spoolFile).use { output ->
                    val buf = ByteArray(65536)
                    var read: Int
                    while (input.read(buf).also { read = it } >= 0) {
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
        } catch (t: Throwable) {
            AppLogger.e(TAG, "Failed to stage PDF into Print Station spool", t)
            runCatching { spoolFile.delete() }
            return null
        }

        val resolvedPages = if (pageCountHint > 0) pageCountHint else PdfPrintHelper.getPdfPageCount(spoolFile).coerceAtLeast(1)
        val job = PrintStationJob(
            id = jobId,
            title = title.ifBlank { "ImposePrint Print Job" },
            filePath = spoolFile.absolutePath,
            source = source,
            printerId = printer.id,
            printerName = printer.name,
            copies = copies.coerceIn(1, 99),
            colorMode = colorMode,
            duplexMode = duplexMode,
            quality = quality,
            sheetFilter = sheetFilter,
            paperSize = paperSize,
            orientation = orientation,
            pageCount = resolvedPages,
            fileSizeBytes = spoolFile.length(),
            status = if (printer.isSystemPluginBackend) PrintStationJobStatus.QUEUED else PrintStationJobStatus.PRINTING,
            statusDetail = if (printer.isSystemPluginBackend) {
                "Prepared at ${quality.label} ($resolvedPages ${if (resolvedPages == 1) "sheet" else "sheets"})"
            } else {
                "Connecting securely to ${printer.name}..."
            },
            progress = if (printer.isSystemPluginBackend) 1f else 0.05f,
            remoteHost = printer.host,
            remotePort = printer.port,
            remoteUseTls = printer.protocol == PrintStationProtocol.IPPS,
            remoteResourcePath = printer.resourcePath
        )
        upsertJob(context.applicationContext, job)
        return job
    }

    fun markJobDispatchedViaSystemPlugin(context: Context, jobId: String) {
        ensureInitialized(context)
        updateJobStatus(
            context = context.applicationContext,
            jobId = jobId,
            status = PrintStationJobStatus.COMPLETED,
            detail = "Sent to Android Print Spooler",
            progress = 1f
        )
    }

    suspend fun dispatchJob(
        context: Context,
        job: PrintStationJob,
        targetPrinter: PrintStationPrinter
    ): PrintDispatchResult = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val appCtx = context.applicationContext
        val file = File(job.filePath)
        if (!file.exists() || file.length() == 0L) {
            val failed = job.copy(
                status = PrintStationJobStatus.FAILED,
                statusDetail = "Spool PDF file no longer exists",
                progress = 0f,
                errorCode = "FILE_MISSING"
            )
            upsertJob(appCtx, failed)
            return@withContext PrintDispatchResult(false, "Spool PDF missing", failed, errorCode = "FILE_MISSING")
        }

        if (targetPrinter.isSystemPluginBackend) {
            val queued = job.copy(
                printerId = targetPrinter.id,
                printerName = targetPrinter.name,
                status = PrintStationJobStatus.COMPLETED,
                statusDetail = "Sent to Android Print Spooler",
                progress = 1f
            )
            upsertJob(appCtx, queued)
            return@withContext PrintDispatchResult(true, "Sent to Android Print Spooler", queued)
        }

        updateJobStatus(
            appCtx,
            job.id,
            status = PrintStationJobStatus.PRINTING,
            detail = if (targetPrinter.protocol == PrintStationProtocol.IPPS) {
                "Opening TLS secure link to ${targetPrinter.name}..."
            } else {
                "Connecting to ${targetPrinter.name}..."
            },
            progress = 0.08f,
            printer = targetPrinter
        )

        // Secure-first dispatch: IPPS (:443 TLS) -> IPP (:631) fallback ONLY if connection/handshake
        // failed before any document bytes were transmitted or accepted (never duplicate-print!).
        var result = when (targetPrinter.protocol) {
            PrintStationProtocol.IPPS -> {
                val tlsRes = sendSmartIppJob(appCtx, job, file, targetPrinter, useTls = true)
                if (shouldAllowProtocolFallback(tlsRes) && targetPrinter.fallbackIppPort > 0) {
                    val ippTarget = targetPrinter.copy(
                        protocol = PrintStationProtocol.IPP,
                        port = targetPrinter.fallbackIppPort
                    )
                    updateJobStatus(
                        appCtx,
                        job.id,
                        status = PrintStationJobStatus.PRINTING,
                        detail = "Falling back to LAN IPP (${ippTarget.host}:${ippTarget.port})...",
                        progress = 0.14f,
                        printer = ippTarget
                    )
                    val ippRes = sendSmartIppJob(appCtx, job, file, ippTarget, useTls = false)
                    if (ippRes.success) ippRes else tlsRes
                } else {
                    tlsRes
                }
            }
            PrintStationProtocol.IPP -> {
                if (targetPrinter.fallbackIppsPort > 0) {
                    val ippsTarget = targetPrinter.copy(
                        protocol = PrintStationProtocol.IPPS,
                        port = targetPrinter.fallbackIppsPort
                    )
                    val tlsRes = sendSmartIppJob(appCtx, job, file, ippsTarget, useTls = true)
                    when {
                        tlsRes.success -> tlsRes
                        !shouldAllowProtocolFallback(tlsRes) -> tlsRes
                        else -> sendSmartIppJob(appCtx, job, file, targetPrinter, useTls = false)
                    }
                } else {
                    sendSmartIppJob(appCtx, job, file, targetPrinter, useTls = false)
                }
            }
            PrintStationProtocol.RAW_9100 -> sendViaRawTcp(appCtx, job, file, targetPrinter, targetPrinter.port)
            PrintStationProtocol.SYSTEM_PLUGINS -> PrintDispatchResult(true, "Sent to Android Print Spooler", job)
        }

        // If user canceled mid-flight, do not overwrite CANCELED state
        val latest = _jobs.value.find { it.id == job.id }
        if (latest?.status == PrintStationJobStatus.CANCELED || !isActive) {
            return@withContext PrintDispatchResult(false, "Canceled by user", latest)
        }

        val finalJob = (latest ?: job).copy(
            printerId = targetPrinter.id,
            printerName = targetPrinter.name,
            status = if (result.success) PrintStationJobStatus.COMPLETED else PrintStationJobStatus.FAILED,
            statusDetail = result.message,
            progress = if (result.success) 1f else 0f,
            remoteJobId = if (result.remoteJobId > 0) result.remoteJobId else (latest?.remoteJobId ?: -1),
            remoteJobUri = result.remoteJobUri.ifBlank { latest?.remoteJobUri ?: "" },
            remoteHost = targetPrinter.host.ifBlank { latest?.remoteHost ?: "" },
            remotePort = if (targetPrinter.port > 0) targetPrinter.port else (latest?.remotePort ?: 0),
            remoteUseTls = targetPrinter.protocol == PrintStationProtocol.IPPS || (latest?.remoteUseTls ?: false),
            remoteResourcePath = targetPrinter.resourcePath.ifBlank { latest?.remoteResourcePath ?: "/ipp/print" },
            errorCode = if (result.success) "" else result.errorCode
        )
        upsertJob(appCtx, finalJob)
        result.copy(job = finalJob)
    }

    fun launchDispatchAsync(
        context: Context,
        job: PrintStationJob,
        targetPrinter: PrintStationPrinter,
        onComplete: ((PrintDispatchResult) -> Unit)? = null
    ) {
        // Prevent duplicate concurrent dispatch of the exact same job (avoids printing twice).
        if (activeDispatchJobs[job.id]?.isActive == true) {
            AppLogger.d(TAG, "Ignoring duplicate dispatch for active job ${job.id}")
            return
        }
        val coroutineJob = scope.launch {
            try {
                val res = dispatchJob(context, job, targetPrinter)
                withContext(Dispatchers.Main) {
                    onComplete?.invoke(res)
                }
            } catch (ce: CancellationException) {
                updateJobStatus(
                    context.applicationContext,
                    job.id,
                    status = PrintStationJobStatus.CANCELED,
                    detail = "Canceled by user",
                    progress = 0f
                )
                throw ce
            } finally {
                activeDispatchJobs.remove(job.id)
                activeSockets.remove(job.id)
            }
        }
        activeDispatchJobs[job.id] = coroutineJob
    }

    /**
     * Cancels a print job cleanly both locally (closing any active socket & coroutine) AND
     * remotely on the physical printer via IPP `Cancel-Job` (`0x0008`) if a remote `job-id` exists.
     */
    fun cancelJob(
        context: Context,
        jobId: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        ensureInitialized(context)
        val appCtx = context.applicationContext
        val existing = _jobs.value.find { it.id == jobId }
        activeDispatchJobs.remove(jobId)?.cancel()
        activeSockets.remove(jobId)?.let { sock -> runCatching { sock.close() } }

        updateJobStatus(
            appCtx,
            jobId,
            status = PrintStationJobStatus.CANCELED,
            detail = if (existing != null && existing.remoteJobId > 0) {
                "Canceling Job #${existing.remoteJobId} on ${existing.printerName}..."
            } else {
                "Canceled by user"
            },
            progress = 0f
        )

        if (existing != null && existing.remoteJobId > 0 && existing.remoteHost.isNotBlank() && existing.remotePort > 0) {
            scope.launch {
                val canceledRemote = sendIppCancelJob(
                    context = appCtx,
                    host = existing.remoteHost,
                    port = existing.remotePort,
                    useTls = existing.remoteUseTls,
                    resourcePath = existing.remoteResourcePath,
                    remoteJobId = existing.remoteJobId,
                    remoteJobUri = existing.remoteJobUri
                )
                val msg = if (canceledRemote) {
                    "Canceled Job #${existing.remoteJobId} on ${existing.printerName}"
                } else {
                    "Stopped locally (printer may have already finished Job #${existing.remoteJobId})"
                }
                updateJobStatus(
                    appCtx,
                    jobId,
                    status = PrintStationJobStatus.CANCELED,
                    detail = msg,
                    progress = 0f
                )
                withContext(Dispatchers.Main) {
                    onResult?.invoke(canceledRemote, msg)
                }
            }
        } else {
            onResult?.invoke(true, "Print job canceled")
        }
    }

    fun deleteJob(context: Context, jobId: String) {
        ensureInitialized(context)
        activeDispatchJobs.remove(jobId)?.cancel()
        activeSockets.remove(jobId)?.let { runCatching { it.close() } }
        val existing = _jobs.value.find { it.id == jobId }
        if (existing != null) {
            runCatching { File(existing.filePath).delete() }
        }
        PrintQueueNotificationHelper.dismissForJob(context, jobId)
        _jobs.value = _jobs.value.filterNot { it.id == jobId }
        persistJobsIndex(context.applicationContext)
    }

    fun clearCompletedJobs(context: Context) {
        ensureInitialized(context)
        val (toRemove, toKeep) = _jobs.value.partition {
            it.status == PrintStationJobStatus.COMPLETED ||
                it.status == PrintStationJobStatus.CANCELED ||
                it.status == PrintStationJobStatus.FAILED
        }
        toRemove.forEach { job ->
            PrintQueueNotificationHelper.dismissForJob(context, job.id)
            runCatching { File(job.filePath).delete() }
        }
        _jobs.value = toKeep
        persistJobsIndex(context.applicationContext)
    }

    /**
     * Reprints an existing Print Queue job in 1 tap using its original spooled PDF file.
     * Uses the job's original Wi-Fi printer when still known, or falls back to [fallbackPrinter].
     */
    fun reprintJob(
        context: Context,
        job: PrintStationJob,
        fallbackPrinter: PrintStationPrinter,
        onComplete: ((PrintDispatchResult) -> Unit)? = null
    ): Boolean {
        ensureInitialized(context)
        val srcFile = File(job.filePath)
        if (!srcFile.exists() || srcFile.length() == 0L) {
            onComplete?.invoke(
                PrintDispatchResult(
                    success = false,
                    message = "Original spooled PDF is no longer available to reprint.",
                    errorCode = "FILE_MISSING"
                )
            )
            return false
        }
        val targetPrinter = _printers.value.find { it.id == job.printerId && !it.isSystemPluginBackend }
            ?: fallbackPrinter
        if (targetPrinter.isSystemPluginBackend) {
            val launched = handoffJobToSystemSpooler(context, job)
            onComplete?.invoke(
                PrintDispatchResult(
                    success = launched,
                    message = if (launched) "Sent reprint to Android Print Spooler" else "Could not open Android Print Spooler",
                    job = job
                )
            )
            return launched
        }
        if (activeDispatchJobs[job.id]?.isActive == true) {
            onComplete?.invoke(
                PrintDispatchResult(
                    success = false,
                    message = "This job is already being sent to the printer.",
                    job = job
                )
            )
            return false
        }
        val resetJob = job.copy(
            printerId = targetPrinter.id,
            printerName = targetPrinter.name,
            status = PrintStationJobStatus.QUEUED,
            statusDetail = "Reprinting on ${targetPrinter.name}...",
            progress = 0.05f,
            createdAtMs = System.currentTimeMillis(),
            remoteJobId = -1,
            remoteJobUri = "",
            errorCode = ""
        )
        upsertJob(context.applicationContext, resetJob, persistToDisk = true)
        launchDispatchAsync(context, resetJob, targetPrinter, onComplete)
        return true
    }

    fun handoffJobToSystemSpooler(context: Context, job: PrintStationJob): Boolean {
        val file = File(job.filePath)
        if (!file.exists() || file.length() == 0L) return false
        val now = System.currentTimeMillis()
        val prev = lastSystemHandoffMsByJobId[job.id]
        if (prev != null && (now - prev) in 0L until 2500L) {
            AppLogger.d(TAG, "Ignoring duplicate system spooler handoff for job ${job.id}")
            return true
        }
        lastSystemHandoffMsByJobId[job.id] = now
        val launched = PdfPrintHelper.printPdfFile(
            context = context,
            file = file,
            jobName = job.title,
            paperSize = job.paperSize,
            orientation = job.orientation,
            isBooklet = job.duplexMode == PrintStationDuplexMode.SHORT_EDGE,
            isEcoMode = job.colorMode == PrintStationColorMode.MONOCHROME,
            forceSimplex = job.duplexMode == PrintStationDuplexMode.SIMPLEX,
            dpi = job.quality.dpi.coerceAtMost(360)
        )
        if (launched) {
            markJobDispatchedViaSystemPlugin(context, job.id)
        } else {
            lastSystemHandoffMsByJobId.remove(job.id)
        }
        return launched
    }

    // =========================================================================
    // IPP 1.1 / IPPS PROTOCOL BUILDERS & PARSERS
    // =========================================================================

    internal fun buildGetPrinterAttributesRequest(
        printerUri: String,
        requestId: Int = 1
    ): ByteArray {
        val baos = ByteArrayOutputStream(320)
        val out = DataOutputStream(baos)

        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x000B) // Get-Printer-Attributes
        out.writeInt(requestId)

        out.writeByte(0x01) // Operation Attributes
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppStringAttr(out, 0x44, "requested-attributes", "document-format-supported")
        writeIppAdditionalStringValue(out, 0x44, "sides-supported")
        writeIppAdditionalStringValue(out, 0x44, "color-supported")
        writeIppAdditionalStringValue(out, 0x44, "print-color-mode-supported")
        writeIppAdditionalStringValue(out, 0x44, "print-quality-supported")
        writeIppAdditionalStringValue(out, 0x44, "pwg-raster-document-resolution-supported")
        writeIppAdditionalStringValue(out, 0x44, "pwg-raster-document-type-supported")
        writeIppAdditionalStringValue(out, 0x44, "printer-resolution-supported")
        writeIppAdditionalStringValue(out, 0x44, "media-supported")
        writeIppAdditionalStringValue(out, 0x44, "media-ready")
        writeIppAdditionalStringValue(out, 0x44, "printer-input-tray")
        writeIppAdditionalStringValue(out, 0x44, "marker-names")
        writeIppAdditionalStringValue(out, 0x44, "marker-levels")
        writeIppAdditionalStringValue(out, 0x44, "marker-colors")
        writeIppAdditionalStringValue(out, 0x44, "marker-types")
        writeIppAdditionalStringValue(out, 0x44, "printer-is-accepting-jobs")
        writeIppAdditionalStringValue(out, 0x44, "printer-make-and-model")
        writeIppAdditionalStringValue(out, 0x44, "printer-state")
        writeIppAdditionalStringValue(out, 0x44, "printer-state-reasons")

        out.writeByte(0x03) // End of Attributes
        out.flush()
        return baos.toByteArray()
    }

    internal fun buildGetJobAttributesRequest(
        printerUri: String,
        jobId: Int,
        requestId: Int = 2
    ): ByteArray {
        val baos = ByteArrayOutputStream(200)
        val out = DataOutputStream(baos)
        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0009) // Get-Job-Attributes
        out.writeInt(requestId)

        out.writeByte(0x01)
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppIntAttr(out, 0x21, "job-id", jobId)
        writeIppStringAttr(out, 0x44, "requested-attributes", "job-state")
        writeIppAdditionalStringValue(out, 0x44, "job-state-reasons")
        out.writeByte(0x03)
        out.flush()
        return baos.toByteArray()
    }

    internal fun buildCancelJobRequest(
        printerUri: String,
        jobId: Int,
        requestId: Int = 3
    ): ByteArray {
        val baos = ByteArrayOutputStream(200)
        val out = DataOutputStream(baos)
        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0008) // Cancel-Job
        out.writeInt(requestId)

        out.writeByte(0x01)
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppIntAttr(out, 0x21, "job-id", jobId)
        writeIppStringAttr(out, 0x42, "requesting-user-name", "ImposePrint")
        out.writeByte(0x03)
        out.flush()
        return baos.toByteArray()
    }

    internal fun parseIppCapabilitiesResponse(body: ByteArray): IppPrinterCapabilities {
        if (body.size < 9) return IppPrinterCapabilities()
        val formats = linkedSetOf<String>()
        val sides = linkedSetOf<String>()
        val colorModes = linkedSetOf<String>()
        val rasterTypes = linkedSetOf<String>()
        val dpis = linkedSetOf<Int>()
        val qualities = linkedSetOf<Int>()
        val media = linkedSetOf<String>()
        val mediaReady = mutableListOf<String>()
        val markerNames = mutableListOf<String>()
        val markerLevels = mutableListOf<Int>()
        val markerColors = mutableListOf<String>()
        val markerTypes = mutableListOf<String>()
        val rawInputTrays = mutableListOf<String>()
        val stateReasons = linkedSetOf<String>()
        var colorSupported: Boolean? = null
        var isAcceptingJobs: Boolean? = null
        var makeAndModel = ""
        var printerState = 0

        var idx = 8
        var currentAttrName = ""
        while (idx < body.size) {
            val tag = body[idx].toInt() and 0xFF
            idx++
            if (tag == 0x03) break
            if (tag in 0x00..0x0F) {
                currentAttrName = ""
                continue
            }
            if (idx + 2 > body.size) break
            val nameLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + nameLen > body.size) break
            if (nameLen > 0) {
                currentAttrName = String(body, idx, nameLen, StandardCharsets.UTF_8)
                idx += nameLen
            }
            if (idx + 2 > body.size) break
            val valLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + valLen > body.size) break

            when (tag) {
                0x22 -> { // boolean
                    if (valLen == 1) {
                        val bVal = (body[idx].toInt() and 0xFF) != 0
                        when (currentAttrName) {
                            "color-supported" -> colorSupported = bVal
                            "printer-is-accepting-jobs" -> isAcceptingJobs = bVal
                        }
                    }
                }
                0x21, 0x23 -> { // integer / enum
                    if (valLen == 4) {
                        val intVal = ((body[idx].toInt() and 0xFF) shl 24) or
                            ((body[idx + 1].toInt() and 0xFF) shl 16) or
                            ((body[idx + 2].toInt() and 0xFF) shl 8) or
                            (body[idx + 3].toInt() and 0xFF)
                        when (currentAttrName) {
                            "printer-state" -> printerState = intVal
                            "print-quality-supported" -> if (intVal in 3..5) qualities.add(intVal)
                            "marker-levels" -> markerLevels.add(intVal)
                        }
                    }
                }
                0x30 -> { // octetString (e.g., printer-input-tray per PWG 5100.13)
                    if (currentAttrName == "printer-input-tray" && valLen > 0) {
                        val trayRaw = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                        if (trayRaw.isNotEmpty()) rawInputTrays.add(trayRaw)
                    }
                }
                in 0x41..0x4F -> {
                    val strVal = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                    if (strVal.isNotEmpty()) {
                        when (currentAttrName) {
                            "document-format-supported" -> formats.add(strVal)
                            "sides-supported" -> sides.add(strVal)
                            "print-color-mode-supported" -> colorModes.add(strVal)
                            "pwg-raster-document-type-supported" -> rasterTypes.add(strVal)
                            "media-supported" -> media.add(strVal)
                            "media-ready" -> if (strVal !in mediaReady) mediaReady.add(strVal)
                            "marker-names" -> markerNames.add(strVal)
                            "marker-colors" -> markerColors.add(strVal)
                            "marker-types" -> markerTypes.add(strVal)
                            "printer-input-tray" -> rawInputTrays.add(strVal)
                            "printer-make-and-model" -> if (makeAndModel.isBlank()) makeAndModel = strVal
                            "printer-state-reasons" -> if (!strVal.equals("none", ignoreCase = true)) stateReasons.add(strVal)
                        }
                    }
                }
                0x32 -> { // resolution
                    if (valLen == 9 && (
                            currentAttrName == "pwg-raster-document-resolution-supported" ||
                                currentAttrName == "printer-resolution-supported"
                            )
                    ) {
                        val xRes = ((body[idx].toInt() and 0xFF) shl 24) or
                            ((body[idx + 1].toInt() and 0xFF) shl 16) or
                            ((body[idx + 2].toInt() and 0xFF) shl 8) or
                            (body[idx + 3].toInt() and 0xFF)
                        val unit = body[idx + 8].toInt() and 0xFF
                        val dpi = if (unit == 4) (xRes * 2.54).toInt() else xRes
                        if (dpi in 72..2400) dpis.add(dpi)
                    }
                }
            }
            idx += valLen
        }

        // Build live Ink/Toner supply list from paired IPP marker-* attributes
        val supplyCount = maxOf(markerNames.size, markerLevels.size)
        val inkSupplies = mutableListOf<PrinterInkSupply>()
        for (i in 0 until supplyCount) {
            val mType = markerTypes.getOrNull(i).orEmpty()
            if (mType.contains("waste", ignoreCase = true) || mType.contains("fuser", ignoreCase = true)) {
                continue
            }
            val rawName = markerNames.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "Supply ${i + 1}"
            val rawLevel = markerLevels.getOrNull(i) ?: -2
            val rawColor = markerColors.getOrNull(i)?.takeIf { it.startsWith("#") }
                ?: inferMarkerColorHex(rawName)
            inkSupplies.add(
                PrinterInkSupply(
                    name = rawName,
                    levelPercent = rawLevel.coerceIn(-3, 100),
                    colorHex = rawColor,
                    type = mType
                )
            )
        }

        // Build live Paper Tray list from printer-input-tray (or fallback to media-ready + paper state reasons)
        val parsedTrays = rawInputTrays.mapIndexedNotNull { idxTray, spec ->
            parseInputTraySpec(spec, idxTray, mediaReady)
        }.toMutableList()

        if (parsedTrays.isEmpty()) {
            val hasEmptyPaper = stateReasons.any { it.contains("media-empty", ignoreCase = true) || it.contains("media-needed", ignoreCase = true) }
            val hasLowPaper = stateReasons.any { it.contains("media-low", ignoreCase = true) }
            if (mediaReady.isNotEmpty() || hasEmptyPaper || hasLowPaper) {
                val primaryMedia = mediaReady.firstOrNull()?.let { formatIppMediaName(it) } ?: "Paper"
                parsedTrays.add(
                    PrinterPaperTray(
                        name = "Main Tray",
                        mediaLabel = primaryMedia,
                        levelPercent = if (hasEmptyPaper) 0 else null,
                        statusLabel = when {
                            hasEmptyPaper -> "Empty"
                            hasLowPaper -> "Low"
                            else -> "Loaded"
                        },
                        isEmpty = hasEmptyPaper,
                        isLow = hasLowPaper
                    )
                )
            }
        }

        return IppPrinterCapabilities(
            documentFormats = formats,
            sidesSupported = sides,
            colorSupported = colorSupported,
            colorModesSupported = colorModes,
            pwgRasterTypes = rasterTypes,
            supportedDpis = dpis,
            supportedQualities = qualities,
            mediaSupported = media,
            mediaReady = mediaReady,
            inkSupplies = inkSupplies,
            paperTrays = parsedTrays,
            isAcceptingJobs = isAcceptingJobs,
            makeAndModel = makeAndModel,
            printerState = printerState,
            stateReasons = stateReasons
        )
    }

    internal fun parseInputTraySpec(
        rawSpec: String,
        trayIndex: Int,
        mediaReady: List<String> = emptyList()
    ): PrinterPaperTray? {
        if (rawSpec.isBlank()) return null
        val fields = mutableMapOf<String, String>()
        rawSpec.split(';').forEach { token ->
            val eq = token.indexOf('=')
            if (eq > 0) {
                val k = token.substring(0, eq).trim().lowercase()
                val v = token.substring(eq + 1).trim()
                if (k.isNotEmpty()) fields[k] = v
            }
        }
        if (fields.isEmpty()) return null

        val rawType = fields["type"].orEmpty()
        val rawName = fields["name"]?.takeIf { it.isNotBlank() } ?: when {
            rawType.contains("manual", ignoreCase = true) -> "Manual Feed"
            rawType.contains("bypass", ignoreCase = true) -> "Bypass Tray"
            trayIndex == 0 -> "Main Tray"
            else -> "Tray ${trayIndex + 1}"
        }
        val maxCap = fields["maxcapacity"]?.toIntOrNull() ?: -2
        val rawLevel = fields["level"]?.toIntOrNull() ?: -2
        val rawStatus = fields["status"]?.toIntOrNull() ?: 0

        val levelPct: Int? = when {
            rawLevel == 0 -> 0
            rawLevel in 1..100 && (maxCap <= 0 || maxCap == 100) -> rawLevel
            rawLevel > 0 && maxCap > 0 -> ((rawLevel * 100f) / maxCap).toInt().coerceIn(0, 100)
            else -> null
        }

        val isEmpty = rawLevel == 0 || (rawStatus and 0x08) != 0 && levelPct == 0
        val isLow = !isEmpty && (levelPct != null && levelPct <= 15)
        val statusLabel = when {
            isEmpty -> "Empty"
            isLow -> "Low"
            levelPct != null -> "$levelPct%"
            rawLevel == -3 -> "OK"
            else -> "Ready"
        }

        val mediaFromDim = run {
            val feed = fields["mediafeed"]?.toIntOrNull() ?: 0
            val xfeed = fields["mediaxfeed"]?.toIntOrNull() ?: 0
            when {
                feed in 290000..305000 && xfeed in 205000..215000 -> "A4"
                feed in 275000..285000 && xfeed in 210000..220000 -> "Letter"
                feed in 415000..425000 && xfeed in 290000..305000 -> "A3"
                else -> ""
            }
        }
        val mediaLabel = mediaFromDim.ifBlank {
            mediaReady.getOrNull(trayIndex)?.let { formatIppMediaName(it) }
                ?: mediaReady.firstOrNull()?.let { formatIppMediaName(it) }
                ?: ""
        }

        return PrinterPaperTray(
            name = rawName,
            mediaLabel = mediaLabel,
            levelPercent = levelPct,
            statusLabel = statusLabel,
            isEmpty = isEmpty,
            isLow = isLow
        )
    }

    private fun inferMarkerColorHex(name: String): String {
        val lower = name.lowercase()
        return when {
            "cyan" in lower -> "#06B6D4"
            "magenta" in lower -> "#EC4899"
            "yellow" in lower -> "#EAB308"
            "black" in lower -> "#1E293B"
            "gray" in lower || "grey" in lower -> "#64748B"
            "tri" in lower || "color" in lower -> "#06B6D4#EC4899#EAB308"
            else -> "#475569"
        }
    }

    internal fun formatIppMediaName(rawMedia: String): String {
        val lower = rawMedia.lowercase()
        return when {
            "iso_a4" in lower -> "A4"
            "iso_a3" in lower -> "A3"
            "iso_a5" in lower -> "A5"
            "na_letter" in lower -> "Letter"
            "na_legal" in lower -> "Legal"
            "na_ledger" in lower || "tabloid" in lower -> "Tabloid"
            "4x6" in lower || "100x150" in lower || "101.6x152.4" in lower -> "4×6 Photo"
            "5x7" in lower -> "5×7 Photo"
            "envelope" in lower || "dl_" in lower || "number-10" in lower -> "Envelope"
            else -> rawMedia.substringAfter('_').substringBefore('_').replaceFirstChar { it.uppercase() }.take(12)
        }
    }

    internal fun parseIppJobResponse(body: ByteArray): IppJobResponseInfo {
        val statusCode = parseIppStatusCode(body)
        if (body.size < 9) return IppJobResponseInfo(statusCode = statusCode)
        var jobId = -1
        var jobUri = ""
        var jobState = 0
        var statusMsg = ""
        val reasons = linkedSetOf<String>()

        var idx = 8
        var currentAttrName = ""
        while (idx < body.size) {
            val tag = body[idx].toInt() and 0xFF
            idx++
            if (tag == 0x03) break
            if (tag in 0x00..0x0F) {
                currentAttrName = ""
                continue
            }
            if (idx + 2 > body.size) break
            val nameLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + nameLen > body.size) break
            if (nameLen > 0) {
                currentAttrName = String(body, idx, nameLen, StandardCharsets.UTF_8)
                idx += nameLen
            }
            if (idx + 2 > body.size) break
            val valLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + valLen > body.size) break

            when (tag) {
                0x21, 0x23 -> if (valLen == 4) {
                    val v = ((body[idx].toInt() and 0xFF) shl 24) or
                        ((body[idx + 1].toInt() and 0xFF) shl 16) or
                        ((body[idx + 2].toInt() and 0xFF) shl 8) or
                        (body[idx + 3].toInt() and 0xFF)
                    when (currentAttrName) {
                        "job-id" -> jobId = v
                        "job-state" -> jobState = v
                    }
                }
                in 0x41..0x4F -> {
                    val s = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                    if (s.isNotEmpty()) {
                        when (currentAttrName) {
                            "job-uri" -> jobUri = s
                            "status-message" -> statusMsg = s
                            "job-state-reasons" -> if (!s.equals("none", ignoreCase = true)) reasons.add(s)
                        }
                    }
                }
            }
            idx += valLen
        }

        return IppJobResponseInfo(
            statusCode = statusCode,
            jobId = jobId,
            jobUri = jobUri,
            jobState = jobState,
            jobStateReasons = reasons,
            statusMessage = statusMsg
        )
    }

    internal fun buildIppPrintJobHeader(
        printerUri: String,
        jobName: String,
        copies: Int = 1,
        requestId: Int = 1,
        colorMode: PrintStationColorMode = PrintStationColorMode.COLOR,
        duplexMode: PrintStationDuplexMode = PrintStationDuplexMode.LONG_EDGE,
        quality: PrintStationQuality = PrintStationQuality.NORMAL,
        paperSize: PaperSize = PaperSize.A4,
        orientation: SheetOrientation = SheetOrientation.AUTO,
        documentFormat: String = "application/pdf",
        includeSidesAttribute: Boolean = true,
        includeOrientationAttribute: Boolean = true,
        includeCopiesAttribute: Boolean = true
    ): ByteArray {
        val baos = ByteArrayOutputStream(360)
        val out = DataOutputStream(baos)

        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0002) // Print-Job
        out.writeInt(requestId)

        out.writeByte(0x01) // Operation Attributes
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppStringAttr(out, 0x42, "requesting-user-name", "ImposePrint")
        writeIppStringAttr(out, 0x42, "job-name", jobName.take(120))
        writeIppStringAttr(out, 0x49, "document-format", documentFormat)

        out.writeByte(0x02) // Job Attributes
        if (includeCopiesAttribute) {
            writeIppIntAttr(out, 0x21, "copies", copies.coerceIn(1, 99))
        }
        if (includeSidesAttribute) {
            writeIppStringAttr(out, 0x44, "sides", duplexMode.ippSidesValue)
        }
        writeIppStringAttr(out, 0x44, "print-color-mode", colorMode.ippColorValue)
        writeIppIntAttr(out, 0x23, "print-quality", quality.ippQualityEnum)
        val ippMedia = when (paperSize) {
            PaperSize.A4 -> "iso_a4_210x297mm"
            PaperSize.LETTER -> "na_letter_8.5x11in"
            PaperSize.LEGAL -> "na_legal_8.5x14in"
            PaperSize.TABLOID -> "na_ledger_11x17in"
            PaperSize.A3 -> "iso_a3_297x420mm"
        }
        writeIppStringAttr(out, 0x44, "media", ippMedia)
        if (includeOrientationAttribute &&
            (orientation == SheetOrientation.PORTRAIT || orientation == SheetOrientation.LANDSCAPE)
        ) {
            val orientCode = if (orientation == SheetOrientation.PORTRAIT) 3 else 4
            writeIppIntAttr(out, 0x23, "orientation-requested", orientCode)
        }

        out.writeByte(0x03) // End of Attributes
        out.flush()
        return baos.toByteArray()
    }

    internal fun parseIppStatusCode(responseBytes: ByteArray): Int {
        if (responseBytes.size < 4) return -1
        return ((responseBytes[2].toInt() and 0xFF) shl 8) or (responseBytes[3].toInt() and 0xFF)
    }

    private fun writeIppStringAttr(out: DataOutputStream, valueTag: Int, name: String, value: String) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        val valueBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(valueBytes.size)
        out.write(valueBytes)
    }

    private fun writeIppAdditionalStringValue(out: DataOutputStream, valueTag: Int, value: String) {
        val valueBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(0)
        out.writeShort(valueBytes.size)
        out.write(valueBytes)
    }

    private fun writeIppIntAttr(out: DataOutputStream, valueTag: Int, name: String, value: Int) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(4)
        out.writeInt(value)
    }

    private fun openIppSocket(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        readTimeoutMs: Int = 60000
    ): Socket {
        return if (useTls) {
            LocalLanTlsPinStore.createSecureSocket(
                context = context,
                host = host,
                port = port,
                connectTimeoutMs = 8000,
                readTimeoutMs = readTimeoutMs
            )
        } else {
            Socket().apply {
                connect(InetSocketAddress(host, port), 8000)
                soTimeout = readTimeoutMs
            }
        }
    }

    private fun queryIppPrinterCapabilities(
        context: Context,
        printer: PrintStationPrinter,
        useTls: Boolean
    ): IppPrinterCapabilities? {
        val normalizedPath = if (printer.resourcePath.startsWith("/")) printer.resourcePath else "/${printer.resourcePath}"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://${printer.host}:${printer.port}$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = buildGetPrinterAttributesRequest(
                printerUri = ippUri,
                requestId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt().coerceAtLeast(1)
            )
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: ${printer.host}:${printer.port}\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, printer.host, printer.port, useTls, readTimeoutMs = 12000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            if (httpCode in 200..299 && bodyBytes.size >= 8) {
                parseIppCapabilitiesResponse(bodyBytes)
            } else {
                null
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.d(TAG, "Get-Printer-Attributes probe failed for ${printer.host}:${printer.port} (tls=$useTls): ${t.localizedMessage}")
            null
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    private fun queryIppJobAttributes(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        resourcePath: String,
        remoteJobId: Int
    ): IppJobResponseInfo? {
        val normalizedPath = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://$host:$port$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = buildGetJobAttributesRequest(ippUri, remoteJobId)
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: $host:$port\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, host, port, useTls, readTimeoutMs = 8000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            if (httpCode in 200..299 && bodyBytes.size >= 8) {
                parseIppJobResponse(bodyBytes)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    private fun sendIppCancelJob(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        resourcePath: String,
        remoteJobId: Int,
        remoteJobUri: String
    ): Boolean {
        val normalizedPath = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://$host:$port$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = buildCancelJobRequest(ippUri, remoteJobId)
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: $host:$port\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, host, port, useTls, readTimeoutMs = 8000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            val status = parseIppStatusCode(bodyBytes)
            httpCode in 200..299 && status in 0x0000..0x00FF
        } catch (t: Throwable) {
            AppLogger.d(TAG, "IPP Cancel-Job failed for job #$remoteJobId ($remoteJobUri): ${t.localizedMessage}")
            false
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    /**
     * Intelligent driverless IPP/IPPS dispatch with real printer confirmation and brand error diagnostics.
     */
    private suspend fun sendSmartIppJob(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean
    ): PrintDispatchResult {
        updateJobStatus(
            context,
            job.id,
            PrintStationJobStatus.PRINTING,
            "Scanning ${printer.name} capabilities...",
            0.12f,
            printer
        )

        val cachedCaps = _printerCapabilities.value[printer.id]
        val queriedCaps = queryIppPrinterCapabilities(context, printer, useTls) ?: cachedCaps
        val mergedFormats = buildSet {
            addAll(printer.advertisedPdls)
            if (queriedCaps != null) addAll(queriedCaps.documentFormats)
        }
        val effectiveCaps = (queriedCaps ?: IppPrinterCapabilities()).copy(
            documentFormats = mergedFormats,
            isEncryptedConnection = useTls,
            scannedAtMs = if (queriedCaps != null) System.currentTimeMillis() else (cachedCaps?.scannedAtMs ?: 0L)
        )
        if (queriedCaps != null) {
            _printerCapabilities.value = _printerCapabilities.value + (printer.id to effectiveCaps)
        }

        // Check for blocking hardware alerts before streaming (e.g., paper jam / cover open / out of paper)
        val brand = PrinterBrand.detect(printer.name, effectiveCaps.makeAndModel)
        val preflightDiag = PrinterErrorCatalog.diagnoseStateReasons(effectiveCaps.stateReasons, brand)
        if (preflightDiag != null && !preflightDiag.isWarningOnly && effectiveCaps.printerState == 5) {
            return PrintDispatchResult(
                success = false,
                message = preflightDiag.compactMessage,
                errorCode = preflightDiag.code
            )
        }

        val preferPwgRasterFirst = !effectiveCaps.supportsPdf && effectiveCaps.supportsPwgRaster
        if (preferPwgRasterFirst) {
            return renderAndSendPwgRaster(context, job, pdfFile, printer, useTls, effectiveCaps, brand)
        }

        val pdfResult = sendPayloadViaIppSocket(
            context = context,
            job = job,
            payloadFile = pdfFile,
            printer = printer,
            useTls = useTls,
            documentFormat = "application/pdf",
            effectiveCaps = effectiveCaps,
            brand = brand,
            isPreRasterized = false
        )

        if (!pdfResult.success && pdfResult.suggestRasterFallback) {
            return renderAndSendPwgRaster(context, job, pdfFile, printer, useTls, effectiveCaps, brand)
        }
        return pdfResult
    }

    private suspend fun renderAndSendPwgRaster(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean,
        caps: IppPrinterCapabilities,
        brand: PrinterBrand
    ): PrintDispatchResult {
        val rasterDpi = caps.resolveBestRasterDpi(job.quality)
        val useDuplex = job.duplexMode != PrintStationDuplexMode.SIMPLEX &&
            caps.supportsSides(job.duplexMode.ippSidesValue)
        val effectiveMono = job.colorMode == PrintStationColorMode.MONOCHROME || !caps.supportsColor
        val rasterFile = File(context.cacheDir, "pwg_${job.id}_${System.currentTimeMillis()}.pwg")
        return try {
            updateJobStatus(
                context,
                job.id,
                PrintStationJobStatus.PRINTING,
                "Rendering ${job.quality.label} (${rasterDpi} DPI) raster for ${printer.name}...",
                0.20f,
                printer
            )

            val writtenPages = PwgRasterEncoder.encodePdfToPwgRaster(
                pdfFile = pdfFile,
                outputFile = rasterFile,
                paperSize = job.paperSize,
                dpi = rasterDpi,
                copies = job.copies,
                monochrome = effectiveMono,
                useSGrayColorSpace = caps.supportsSGray,
                duplex = useDuplex,
                shortEdgeTumble = job.duplexMode == PrintStationDuplexMode.SHORT_EDGE,
                printQualityEnum = job.quality.ippQualityEnum,
                onPageProgress = { current, total ->
                    val pct = 0.20f + (current.toFloat() / total.coerceAtLeast(1)) * 0.35f
                    updateJobStatus(
                        context,
                        job.id,
                        PrintStationJobStatus.PRINTING,
                        "Preparing ${job.quality.label} ${rasterDpi} DPI sheet $current/$total...",
                        pct.coerceIn(0.20f, 0.55f),
                        printer
                    )
                }
            )
            if (writtenPages <= 0 || !rasterFile.exists() || rasterFile.length() == 0L) {
                return PrintDispatchResult(
                    success = false,
                    message = "Failed to rasterize PDF for ${printer.name}",
                    errorCode = "RASTER_ERROR"
                )
            }

            sendPayloadViaIppSocket(
                context = context,
                job = job,
                payloadFile = rasterFile,
                printer = printer,
                useTls = useTls,
                documentFormat = "image/pwg-raster",
                effectiveCaps = caps,
                brand = brand,
                isPreRasterized = true,
                rasterDpiLabel = "${job.quality.label} ${rasterDpi} DPI"
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(TAG, "PWG Raster background print failed for ${printer.name}", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, printer.port)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                errorCode = diag.code
            )
        } finally {
            runCatching { rasterFile.delete() }
        }
    }

    private suspend fun sendPayloadViaIppSocket(
        context: Context,
        job: PrintStationJob,
        payloadFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean,
        documentFormat: String,
        effectiveCaps: IppPrinterCapabilities,
        brand: PrinterBrand,
        isPreRasterized: Boolean,
        rasterDpiLabel: String? = null
    ): PrintDispatchResult {
        val normalizedPath = if (printer.resourcePath.startsWith("/")) printer.resourcePath else "/${printer.resourcePath}"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://${printer.host}:${printer.port}$normalizedPath"
        var socket: Socket? = null
        var payloadUploaded = false
        return try {
            val effectiveDuplex = if (effectiveCaps.supportsSides(job.duplexMode.ippSidesValue)) {
                job.duplexMode
            } else {
                PrintStationDuplexMode.SIMPLEX
            }
            val effectiveColor = if (!effectiveCaps.supportsColor) {
                PrintStationColorMode.MONOCHROME
            } else {
                job.colorMode
            }
            val ippHeader = buildIppPrintJobHeader(
                printerUri = ippUri,
                jobName = job.title,
                copies = if (isPreRasterized) 1 else job.copies,
                requestId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt().coerceAtLeast(1),
                colorMode = effectiveColor,
                duplexMode = effectiveDuplex,
                quality = job.quality,
                paperSize = job.paperSize,
                orientation = job.orientation,
                documentFormat = documentFormat,
                includeSidesAttribute = effectiveCaps.sidesSupported.isEmpty() ||
                    effectiveCaps.supportsSides(effectiveDuplex.ippSidesValue),
                includeOrientationAttribute = !isPreRasterized,
                includeCopiesAttribute = !isPreRasterized || job.copies == 1
            )
            val totalContentLength = ippHeader.size.toLong() + payloadFile.length()
            val httpRequestHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: ${printer.host}:${printer.port}\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: $totalContentLength\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, printer.host, printer.port, useTls, readTimeoutMs = 60000)
            activeSockets[job.id] = socket

            val out = socket.getOutputStream()
            out.write(httpRequestHead)
            out.write(ippHeader)

            val buf = ByteArray(65536)
            var sent = ippHeader.size.toLong()
            val baseProgress = if (isPreRasterized) 55 else 15
            var lastProgressPct = baseProgress
            val secTag = if (useTls) "TLS IPPS" else "IPP"
            val streamLabel = rasterDpiLabel ?: "$secTag PDF"

            BufferedInputStream(FileInputStream(payloadFile)).use { input ->
                var read: Int
                while (input.read(buf).also { read = it } >= 0) {
                    if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                        throw CancellationException("Canceled by user")
                    }
                    out.write(buf, 0, read)
                    sent += read
                    val frac = sent.toFloat() / totalContentLength.coerceAtLeast(1L)
                    val pct = baseProgress + (frac * (92 - baseProgress)).toInt()
                    if (pct >= lastProgressPct + 8) {
                        lastProgressPct = pct
                        updateJobStatus(
                            context,
                            job.id,
                            PrintStationJobStatus.PRINTING,
                            "Sending $streamLabel via $secTag ($pct%)...",
                            (pct / 100f).coerceIn(0.15f, 0.92f),
                            printer
                        )
                    }
                }
            }
            out.flush()
            // All document bytes reached the printer stream; never re-send via fallback protocol.
            payloadUploaded = true

            // Properly framed HTTP/1.1 response read (returns immediately on Content-Length / chunked end!)
            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            val jobResp = parseIppJobResponse(bodyBytes)
            val ippStatus = jobResp.statusCode

            if (httpCode in 200..299 && (ippStatus == -1 || ippStatus in 0x0000..0x00FF)) {
                val remoteId = jobResp.jobId
                val remoteUri = jobResp.jobUri
                // Save remote job info immediately so Cancel button can cancel the real printer job!
                val current = _jobs.value.find { it.id == job.id }
                if (current != null && remoteId > 0) {
                    upsertJob(
                        context,
                        current.copy(
                            remoteJobId = remoteId,
                            remoteJobUri = remoteUri,
                            remoteHost = printer.host,
                            remotePort = printer.port,
                            remoteUseTls = useTls,
                            remoteResourcePath = normalizedPath,
                            status = PrintStationJobStatus.PRINTING,
                            statusDetail = "Accepted by ${printer.name} (Job #$remoteId) • Confirming...",
                            progress = 0.95f
                        )
                    )
                }

                // Poll Get-Job-Attributes briefly to confirm physical printing & detect paper/ink faults
                val confirmMsg = confirmRemoteJobStatus(
                    context = context,
                    jobId = job.id,
                    printer = printer,
                    useTls = useTls,
                    normalizedPath = normalizedPath,
                    remoteJobId = remoteId,
                    brand = brand,
                    streamLabel = streamLabel,
                    secTag = secTag
                )
                return confirmMsg.copy(
                    remoteJobId = remoteId,
                    remoteJobUri = remoteUri,
                    payloadSent = true
                )
            } else if (ippStatus == 0x040A || (ippStatus == 0x040B && !isPreRasterized)) {
                val diag = PrinterErrorCatalog.diagnoseIppStatus(ippStatus, httpCode, brand, printer.name, effectiveCaps.stateReasons)
                PrintDispatchResult(
                    success = false,
                    message = diag.compactMessage,
                    suggestRasterFallback = !isPreRasterized,
                    errorCode = diag.code,
                    payloadSent = true
                )
            } else {
                val diag = PrinterErrorCatalog.diagnoseIppStatus(ippStatus, httpCode, brand, printer.name, effectiveCaps.stateReasons)
                PrintDispatchResult(
                    success = false,
                    message = diag.compactMessage,
                    suggestRasterFallback = false,
                    errorCode = diag.code,
                    payloadSent = true
                )
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(TAG, "Direct ${if (useTls) "IPPS" else "IPP"} ($documentFormat) failed for ${printer.host}:${printer.port}", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, printer.port)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                suggestRasterFallback = false,
                errorCode = diag.code,
                payloadSent = payloadUploaded
            )
        } finally {
            activeSockets.remove(job.id)
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    private suspend fun confirmRemoteJobStatus(
        context: Context,
        jobId: String,
        printer: PrintStationPrinter,
        useTls: Boolean,
        normalizedPath: String,
        remoteJobId: Int,
        brand: PrinterBrand,
        streamLabel: String,
        secTag: String
    ): PrintDispatchResult {
        val idSuffix = if (remoteJobId > 0) " • Job #$remoteJobId" else ""
        if (remoteJobId <= 0) {
            return PrintDispatchResult(
                success = true,
                message = "Confirmed on ${printer.name} ($streamLabel • $secTag)"
            )
        }

        // Check up to 3 lightweight polls (~6s total) for immediate completion, cancellation, or hardware alert
        for (attempt in 0 until 3) {
            if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                throw CancellationException("Canceled by user")
            }
            if (attempt > 0) delay(2000L)
            val info = queryIppJobAttributes(context, printer.host, printer.port, useTls, normalizedPath, remoteJobId)
                ?: break
            when (info.jobState) {
                9 -> { // completed
                    return PrintDispatchResult(
                        success = true,
                        message = "Printed & Confirmed on ${printer.name} ($streamLabel$idSuffix)"
                    )
                }
                7 -> { // canceled
                    return PrintDispatchResult(
                        success = false,
                        message = "Job #$remoteJobId was canceled on ${printer.name}",
                        errorCode = "JOB_CANCELED"
                    )
                }
                8 -> { // aborted
                    val diag = PrinterErrorCatalog.diagnoseStateReasons(info.jobStateReasons, brand)
                    return PrintDispatchResult(
                        success = false,
                        message = diag?.compactMessage ?: "Job #$remoteJobId aborted by ${printer.name}",
                        errorCode = diag?.code ?: "JOB_ABORTED"
                    )
                }
                6 -> { // processing-stopped
                    val diag = PrinterErrorCatalog.diagnoseStateReasons(info.jobStateReasons, brand)
                    if (diag != null && !diag.isWarningOnly) {
                        return PrintDispatchResult(
                            success = false,
                            message = diag.compactMessage,
                            errorCode = diag.code
                        )
                    }
                }
                5 -> { // processing
                    updateJobStatus(
                        context,
                        jobId,
                        PrintStationJobStatus.PRINTING,
                        "Printing on ${printer.name}$idSuffix...",
                        0.96f,
                        printer
                    )
                }
            }
        }

        // Printer confirmed acceptance & is actively printing the page cleanly
        return PrintDispatchResult(
            success = true,
            message = "Confirmed & Printing on ${printer.name} ($streamLabel • $secTag$idSuffix)"
        )
    }

    /**
     * Proper HTTP/1.1 streaming response reader:
     * - Reads header lines until `\r\n\r\n` (automatically skipping `HTTP/1.1 100 Continue`).
     * - If `Content-Length` is present, reads **exact** N bytes and returns immediately (no EOF hang!).
     * - If `Transfer-Encoding: chunked`, reads chunks until `0\r\n\r\n` and returns immediately!
     * - Otherwise reads until EOF.
     */
    internal fun readHttpIppResponse(rawInput: InputStream): Pair<Int, ByteArray> {
        val input = BufferedInputStream(rawInput, 8192)
        var httpCode = -1
        var headerStr = ""

        while (true) {
            val headerBytes = readUntilHeaderEnd(input) ?: return httpCode to ByteArray(0)
            headerStr = String(headerBytes, StandardCharsets.US_ASCII)
            httpCode = parseHttpStatusCode(headerStr)
            if (httpCode == 100) {
                continue
            }
            break
        }

        val isChunked = headerStr.lineSequence().any { line ->
            line.startsWith("Transfer-Encoding:", ignoreCase = true) &&
                line.contains("chunked", ignoreCase = true)
        }
        val contentLength = headerStr.lineSequence()
            .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.toIntOrNull()

        val body = when {
            isChunked -> readChunkedStream(input)
            contentLength != null && contentLength >= 0 -> readExactBytes(input, contentLength)
            else -> input.readBytes()
        }
        return httpCode to body
    }

    private fun readUntilHeaderEnd(input: InputStream): ByteArray? {
        val baos = ByteArrayOutputStream(512)
        var state = 0
        while (baos.size() < 65536) {
            val b = input.read()
            if (b < 0) {
                return if (baos.size() == 0) null else baos.toByteArray()
            }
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

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        if (count <= 0) return ByteArray(0)
        val out = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(out, offset, count - offset)
            if (read < 0) return out.copyOf(offset)
            offset += read
        }
        return out
    }

    private fun readLineAscii(input: InputStream): String? {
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

    private fun readChunkedStream(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream(1024)
        while (true) {
            val sizeLine = readLineAscii(input) ?: break
            val cleanHex = sizeLine.substringBefore(';').trim()
            if (cleanHex.isEmpty()) continue
            val chunkSize = cleanHex.toIntOrNull(16) ?: break
            if (chunkSize <= 0) {
                // Consume trailing headers until blank line
                while (true) {
                    val trailer = readLineAscii(input) ?: break
                    if (trailer.isEmpty()) break
                }
                break
            }
            val chunk = readExactBytes(input, chunkSize)
            out.write(chunk)
            // Consume chunk trailing CRLF
            readLineAscii(input)
        }
        return out.toByteArray()
    }

    /**
     * Convenience helper for unit tests and byte-array HTTP/IPP response parsing.
     */
    internal fun parseHttpIppResponse(respRaw: ByteArray): Pair<Int, ByteArray> {
        return readHttpIppResponse(respRaw.inputStream())
    }

    private fun parseHttpStatusCode(headerBlock: String): Int {
        val firstLine = headerBlock.lineSequence().firstOrNull()?.trim() ?: return -1
        val parts = firstLine.split(" ")
        return parts.getOrNull(1)?.toIntOrNull() ?: -1
    }

    private fun sendViaRawTcp(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        targetPort: Int
    ): PrintDispatchResult {
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(printer.host, targetPort), 8000)
            socket.soTimeout = 30000
            activeSockets[job.id] = socket
            val totalBytes = (pdfFile.length() * job.copies.coerceAtLeast(1)).coerceAtLeast(1L)
            var sent = 0L
            var lastProgressPct = 15
            socket.getOutputStream().use { out ->
                val buf = ByteArray(65536)
                repeat(job.copies.coerceIn(1, 99)) {
                    BufferedInputStream(FileInputStream(pdfFile)).use { input ->
                        var read: Int
                        while (input.read(buf).also { read = it } >= 0) {
                            out.write(buf, 0, read)
                            sent += read
                            val pct = ((sent.toFloat() / totalBytes) * 85f).toInt() + 10
                            if (pct >= lastProgressPct + 12) {
                                lastProgressPct = pct
                                updateJobStatus(
                                    context,
                                    job.id,
                                    PrintStationJobStatus.PRINTING,
                                    "Streaming Raw TCP ($pct%)...",
                                    (pct / 100f).coerceIn(0.15f, 0.95f),
                                    printer
                                )
                            }
                        }
                    }
                }
                out.flush()
            }
            PrintDispatchResult(true, "Streamed to ${printer.name} (Port $targetPort)")
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(TAG, "Raw TCP transmission failed for ${printer.host}:$targetPort", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, targetPort)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                errorCode = diag.code
            )
        } finally {
            activeSockets.remove(job.id)
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    // =========================================================================
    // INTERNAL JOB PERSISTENCE
    // =========================================================================

    private fun upsertJob(context: Context, job: PrintStationJob, persistToDisk: Boolean = true) {
        synchronized(jobsLock) {
            val current = _jobs.value.toMutableList()
            val idx = current.indexOfFirst { it.id == job.id }
            if (idx >= 0) {
                current[idx] = job
            } else {
                current.add(0, job)
            }
            val trimmed = if (current.size > MAX_STORED_JOBS) {
                val overflow = current.drop(MAX_STORED_JOBS)
                overflow.forEach { old -> runCatching { File(old.filePath).delete() } }
                current.take(MAX_STORED_JOBS)
            } else {
                current
            }
            _jobs.value = trimmed
        }
        if (persistToDisk) {
            persistJobsIndex(context)
        }
        if (job.status != PrintStationJobStatus.QUEUED) {
            PrintQueueNotificationHelper.updateForJob(context, job)
        }
    }

    private fun updateJobStatus(
        context: Context,
        jobId: String,
        status: PrintStationJobStatus,
        detail: String,
        progress: Float,
        printer: PrintStationPrinter? = null
    ) {
        val current = _jobs.value.find { it.id == jobId } ?: return
        // Skip redundant JSON disk writes on intermediate PRINTING progress ticks
        val shouldPersist = status != PrintStationJobStatus.PRINTING || current.status != PrintStationJobStatus.PRINTING
        upsertJob(
            context = context,
            job = current.copy(
                printerId = printer?.id ?: current.printerId,
                printerName = printer?.name ?: current.printerName,
                status = status,
                statusDetail = detail,
                progress = progress
            ),
            persistToDisk = shouldPersist
        )
    }

    private fun loadJobsIndex(context: Context) {
        try {
            val indexFile = File(getSpoolDirectory(context), JOBS_INDEX_FILE)
            if (!indexFile.exists()) return
            val arr = JSONArray(indexFile.readText())
            val loaded = mutableListOf<PrintStationJob>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val filePath = obj.optString("filePath")
                if (filePath.isBlank() || !File(filePath).exists()) continue
                loaded.add(
                    PrintStationJob(
                        id = obj.optString("id"),
                        title = obj.optString("title", "Print Job"),
                        filePath = filePath,
                        source = runCatching { PrintStationJobSource.valueOf(obj.optString("source")) }
                            .getOrDefault(PrintStationJobSource.IN_APP),
                        printerId = obj.optString("printerId", IN_APP_STATION_ID),
                        printerName = obj.optString("printerName", IN_APP_STATION_NAME),
                        copies = obj.optInt("copies", 1).coerceIn(1, 99),
                        colorMode = runCatching { PrintStationColorMode.valueOf(obj.optString("colorMode")) }
                            .getOrDefault(PrintStationColorMode.COLOR),
                        duplexMode = runCatching { PrintStationDuplexMode.valueOf(obj.optString("duplexMode")) }
                            .getOrDefault(PrintStationDuplexMode.LONG_EDGE),
                        quality = PrintStationQuality.fromStoredName(obj.optString("quality")),
                        sheetFilter = runCatching { SheetExportFilter.valueOf(obj.optString("sheetFilter")) }
                            .getOrDefault(SheetExportFilter.ALL),
                        paperSize = runCatching { PaperSize.valueOf(obj.optString("paperSize")) }
                            .getOrDefault(PaperSize.A4),
                        orientation = runCatching { SheetOrientation.valueOf(obj.optString("orientation")) }
                            .getOrDefault(SheetOrientation.AUTO),
                        pageCount = obj.optInt("pageCount", 1).coerceAtLeast(1),
                        fileSizeBytes = obj.optLong("fileSizeBytes", File(filePath).length()),
                        status = runCatching { PrintStationJobStatus.valueOf(obj.optString("status")) }
                            .getOrDefault(PrintStationJobStatus.QUEUED)
                            .let { if (it == PrintStationJobStatus.PRINTING) PrintStationJobStatus.QUEUED else it },
                        statusDetail = obj.optString("statusDetail", "Ready in Print Station"),
                        progress = obj.optDouble("progress", 1.0).toFloat(),
                        createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        remoteJobId = obj.optInt("remoteJobId", -1),
                        remoteJobUri = obj.optString("remoteJobUri", ""),
                        remoteHost = obj.optString("remoteHost", ""),
                        remotePort = obj.optInt("remotePort", 0),
                        remoteUseTls = obj.optBoolean("remoteUseTls", false),
                        remoteResourcePath = obj.optString("remoteResourcePath", "/ipp/print"),
                        errorCode = obj.optString("errorCode", "")
                    )
                )
            }
            _jobs.value = loaded.sortedByDescending { it.createdAtMs }
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to load Print Station jobs index", t)
        }
    }

    private fun persistJobsIndex(context: Context) {
        try {
            val arr = JSONArray()
            _jobs.value.forEach { j ->
                arr.put(
                    JSONObject().apply {
                        put("id", j.id)
                        put("title", j.title)
                        put("filePath", j.filePath)
                        put("source", j.source.name)
                        put("printerId", j.printerId)
                        put("printerName", j.printerName)
                        put("copies", j.copies)
                        put("colorMode", j.colorMode.name)
                        put("duplexMode", j.duplexMode.name)
                        put("quality", j.quality.name)
                        put("sheetFilter", j.sheetFilter.name)
                        put("paperSize", j.paperSize.name)
                        put("orientation", j.orientation.name)
                        put("pageCount", j.pageCount)
                        put("fileSizeBytes", j.fileSizeBytes)
                        put("status", j.status.name)
                        put("statusDetail", j.statusDetail)
                        put("progress", j.progress.toDouble())
                        put("createdAtMs", j.createdAtMs)
                        put("remoteJobId", j.remoteJobId)
                        put("remoteJobUri", j.remoteJobUri)
                        put("remoteHost", j.remoteHost)
                        put("remotePort", j.remotePort)
                        put("remoteUseTls", j.remoteUseTls)
                        put("remoteResourcePath", j.remoteResourcePath)
                        put("errorCode", j.errorCode)
                    }
                )
            }
            File(getSpoolDirectory(context), JOBS_INDEX_FILE).writeText(arr.toString())
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Failed to persist Print Station jobs index", t)
        }
    }
}
