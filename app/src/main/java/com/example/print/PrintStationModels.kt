package com.example.print

import com.example.model.PaperSize
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetOrientation
import com.example.util.SheetExportFilter
import java.util.UUID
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

