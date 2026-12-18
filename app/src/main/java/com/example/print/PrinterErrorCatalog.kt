package com.example.print

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

enum class PrinterBrand(val displayName: String) {
    HP("HP"),
    CANON("Canon"),
    EPSON("Epson"),
    BROTHER("Brother"),
    XEROX("Xerox"),
    KYOCERA("Kyocera"),
    RICOH("Ricoh"),
    LEXMARK("Lexmark"),
    GENERIC("IPP Printer");

    companion object {
        fun detect(printerName: String, makeAndModel: String = ""): PrinterBrand {
            val combined = "$printerName $makeAndModel".lowercase()
            return when {
                combined.contains("hp ") || combined.startsWith("hp") ||
                    combined.contains("hewlett") || combined.contains("deskjet") ||
                    combined.contains("ink tank") || combined.contains("smart tank") ||
                    combined.contains("laserjet") || combined.contains("officejet") ||
                    combined.contains("envy") -> HP
                combined.contains("canon") || combined.contains("pixma") ||
                    combined.contains("maxify") || combined.contains("imageclass") -> CANON
                combined.contains("epson") || combined.contains("ecotank") ||
                    combined.contains("workforce") || combined.contains("expression") -> EPSON
                combined.contains("brother") || combined.contains("mfc-") ||
                    combined.contains("dcp-") || combined.contains("hl-") -> BROTHER
                combined.contains("xerox") || combined.contains("phaser") ||
                    combined.contains("versalink") -> XEROX
                combined.contains("kyocera") || combined.contains("ecosys") -> KYOCERA
                combined.contains("ricoh") || combined.contains("savins") -> RICOH
                combined.contains("lexmark") -> LEXMARK
                else -> GENERIC
            }
        }
    }
}

data class PrinterErrorDiagnosis(
    val code: String,
    val title: String,
    val meaning: String,
    val actionHint: String,
    val isWarningOnly: Boolean = false
) {
    val compactMessage: String
        get() = "$code • $title: $meaning ($actionHint)"
}

/**
 * Decodes real IPP status codes (RFC 8011), IPP `printer-state-reasons`, and brand-specific
 * printer hardware/driver conditions across HP, Canon, Epson, Brother, Xerox, and generic printers.
 */
object PrinterErrorCatalog {

    fun diagnoseIppStatus(
        ippStatusCode: Int,
        httpCode: Int,
        brand: PrinterBrand,
        printerName: String,
        stateReasons: Set<String> = emptySet()
    ): PrinterErrorDiagnosis {
        // First check if the printer also reported a specific physical hardware reason
        val hardwareReason = diagnoseStateReasons(stateReasons, brand)
        if (hardwareReason != null && !hardwareReason.isWarningOnly && ippStatusCode !in 0x0000..0x00FF) {
            return hardwareReason
        }

        val hex = "IPP 0x%04X".format(ippStatusCode)
        return when (ippStatusCode) {
            0x0400 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Bad Print Request",
                meaning = "$printerName rejected the print header syntax.",
                actionHint = "Try switching quality to Normal or rescan printer capabilities."
            )
            0x0401, 0x0402, 0x0403 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Authentication Required",
                meaning = "$printerName requires a PIN, user code, or admin permission to accept jobs.",
                actionHint = "Check PIN/Access Control settings in ${brand.displayName} Web Admin (EWS)."
            )
            0x0404 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Printer Cannot Accept Right Now",
                meaning = "$printerName reported operation-not-possible (job finished, canceled, or printer busy).",
                actionHint = "Check the printer front panel for alerts or wait for the current sheet to finish."
            )
            0x0405 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Printer Transfer Timeout",
                meaning = "$printerName stopped receiving data before the page finished.",
                actionHint = "Move closer to Wi-Fi and retry at Normal quality."
            )
            0x0406 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Print Endpoint Not Found",
                meaning = "IPP resource path was not found on $printerName.",
                actionHint = "Check IPP Resource Path (usually /ipp/print or /ipp/printer)."
            )
            0x0408 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Job Too Large for Printer Memory",
                meaning = "The rasterized print file exceeded $printerName's internal buffer.",
                actionHint = "Switch Print Quality to Draft or Normal, or print fewer sheets at once."
            )
            0x040A -> PrinterErrorDiagnosis(
                code = hex,
                title = "Document Format Unsupported",
                meaning = "$printerName does not accept this raw page format directly.",
                actionHint = "Rescan capabilities so ImposePrint uses PWG Raster automatically."
            )
            0x040B -> PrinterErrorDiagnosis(
                code = hex,
                title = "Unsupported Print Setting",
                meaning = brandUnsupportedAttrHint(brand, printerName),
                actionHint = "Check paper size (A4/Letter), turn off 2-Sided if simplex-only, and retry."
            )
            0x0412 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Document Data Error",
                meaning = "$printerName could not decode the page stream.",
                actionHint = "Retry at Normal (300 DPI) quality."
            )
            0x0500 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Internal Printer Firmware Error",
                meaning = "$printerName encountered an internal controller error.",
                actionHint = "Power-cycle the printer and wait 15 seconds before retrying."
            )
            0x0502, 0x0505, 0x0508 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Printer Busy",
                meaning = "$printerName is currently printing or cleaning printheads.",
                actionHint = "Wait a few seconds for the current task to finish and tap Retry."
            )
            0x0507 -> PrinterErrorDiagnosis(
                code = hex,
                title = "Hardware Device Fault",
                meaning = brandHardwareFaultHint(brand),
                actionHint = "Inspect the printer screen/LEDs for paper jam, door open, or ink alert."
            )
            0x0509, 0x050A -> PrinterErrorDiagnosis(
                code = hex,
                title = "Printer Paused / Not Accepting Jobs",
                meaning = "$printerName is currently paused or offline in its print queue.",
                actionHint = "Press Resume/OK on the printer panel or wake it from sleep."
            )
            else -> {
                val codeLabel = if (ippStatusCode >= 0) hex else "HTTP $httpCode"
                PrinterErrorDiagnosis(
                    code = codeLabel,
                    title = "Printer Declined Job",
                    meaning = "$printerName returned status $codeLabel.",
                    actionHint = "Check the printer display for paper/ink alerts or rescan capabilities."
                )
            }
        }
    }

    /**
     * Translates IPP `printer-state-reasons` tokens (e.g. `media-empty-error`, `media-jam`,
     * `cover-open-warning`, `marker-supply-empty`) into brand-aware diagnostics.
     */
    fun diagnoseStateReasons(reasons: Set<String>, brand: PrinterBrand): PrinterErrorDiagnosis? {
        if (reasons.isEmpty()) return null
        val cleaned = reasons.map { it.lowercase().trim() }.filter { it != "none" && it.isNotBlank() }
        if (cleaned.isEmpty()) return null

        fun has(prefix: String): Boolean = cleaned.any { it == prefix || it.startsWith("$prefix-") }
        fun isReportOnly(prefix: String): Boolean = cleaned.filter { it == prefix || it.startsWith("$prefix-") }
            .all { it.endsWith("-report") || it.endsWith("-warning") }

        return when {
            has("media-jam") -> PrinterErrorDiagnosis(
                code = when (brand) {
                    PrinterBrand.HP -> "HP E4 / media-jam"
                    PrinterBrand.CANON -> "Canon 1300 / media-jam"
                    PrinterBrand.EPSON -> "Epson Paper Jam"
                    PrinterBrand.BROTHER -> "Brother Jam"
                    else -> "IPP media-jam"
                },
                title = "Paper Jam Detected",
                meaning = "Paper is jammed inside the feed or output rollers.",
                actionHint = "Clear jammed paper from input tray and rear/access door, then press Resume."
            )
            has("media-empty") || has("media-needed") -> PrinterErrorDiagnosis(
                code = when (brand) {
                    PrinterBrand.HP -> "HP E1/E2 / media-empty"
                    PrinterBrand.CANON -> "Canon 1000 / media-empty"
                    PrinterBrand.EPSON -> "Epson Paper Out"
                    PrinterBrand.BROTHER -> "Brother No Paper"
                    else -> "IPP media-empty"
                },
                title = "Out of Paper or Paper Mismatch",
                meaning = "Input tray is empty or loaded paper size does not match selected media.",
                actionHint = "Load matching paper (A4/Letter) into the tray and press OK/Resume."
            )
            has("cover-open") || has("door-open") || has("interlock-open") -> PrinterErrorDiagnosis(
                code = when (brand) {
                    PrinterBrand.HP -> "HP Door Open"
                    PrinterBrand.CANON -> "Canon 1200 / Cover Open"
                    PrinterBrand.EPSON -> "Epson Cover Open"
                    PrinterBrand.BROTHER -> "Brother Cover Open"
                    else -> "IPP cover-open"
                },
                title = "Printer Cover or Door Open",
                meaning = "The cartridge, ink tank, or scanner access cover is open.",
                actionHint = "Firmly close all printer doors and covers."
            )
            has("toner-empty") || has("marker-supply-empty") -> PrinterErrorDiagnosis(
                code = when (brand) {
                    PrinterBrand.HP -> "HP Ink/Toner Empty"
                    PrinterBrand.CANON -> "Canon 1688 / Ink Empty"
                    PrinterBrand.EPSON -> "Epson Ink Empty"
                    PrinterBrand.BROTHER -> "Brother Replace Toner"
                    else -> "IPP marker-supply-empty"
                },
                title = "Ink or Toner Empty",
                meaning = "One or more ink tanks/cartridges are depleted.",
                actionHint = "Refill the ink tank or replace the empty cartridge."
            )
            has("marker-waste-full") -> PrinterErrorDiagnosis(
                code = "IPP marker-waste-full",
                title = "Maintenance Box / Waste Ink Full",
                meaning = "The printer's waste ink pad or toner collection box is full.",
                actionHint = "Replace or service the maintenance cartridge."
            )
            has("output-area-full") -> PrinterErrorDiagnosis(
                code = "IPP output-area-full",
                title = "Output Tray Full",
                meaning = "Printed sheets are blocking the output tray sensor.",
                actionHint = "Remove printed sheets from the output tray."
            )
            has("fuser-over-temp") || has("fuser-under-temp") -> PrinterErrorDiagnosis(
                code = "IPP fuser-temp",
                title = "Fuser Temperature Fault",
                meaning = "Laser fuser unit temperature is out of operating range.",
                actionHint = "Power off for 5 minutes and restart the printer."
            )
            has("offline") || has("shutdown") -> PrinterErrorDiagnosis(
                code = "IPP offline",
                title = "Printer Offline",
                meaning = "The printer is powered off, asleep, or disconnected from Wi-Fi.",
                actionHint = "Turn on the printer and check its Wi-Fi indicator LED."
            )
            has("paused") || has("moving-to-paused") -> PrinterErrorDiagnosis(
                code = "IPP paused",
                title = "Printer Paused",
                meaning = "Printing is currently paused on the device.",
                actionHint = "Press Resume on the printer control panel."
            )
            has("toner-low") || has("marker-supply-low") -> PrinterErrorDiagnosis(
                code = "${brand.displayName} Low Ink/Toner",
                title = "Low Ink / Toner",
                meaning = "Ink or toner supply is running low (printing can still continue).",
                actionHint = "Plan to refill or replace ink soon.",
                isWarningOnly = true
            )
            has("media-low") -> PrinterErrorDiagnosis(
                code = "IPP media-low",
                title = "Low Paper",
                meaning = "Paper tray is nearly empty.",
                actionHint = "Add more paper soon.",
                isWarningOnly = true
            )
            cleaned.any { !it.endsWith("-report") && !it.endsWith("-warning") && it != "other" } -> {
                val first = cleaned.first()
                PrinterErrorDiagnosis(
                    code = "IPP $first",
                    title = "Printer Alert",
                    meaning = "${brand.displayName} reported state reason '$first'.",
                    actionHint = "Check the printer's front panel or status page.",
                    isWarningOnly = isReportOnly(first)
                )
            }
            else -> null
        }
    }

    fun diagnoseNetworkError(t: Throwable, host: String, port: Int): PrinterErrorDiagnosis {
        val isTlsPinMismatch = generateSequence(t) { it.cause }.any { cause ->
            cause is java.security.cert.CertificateException ||
                cause.message?.contains("certificate changed", ignoreCase = true) == true
        }
        return when {
            isTlsPinMismatch -> PrinterErrorDiagnosis(
                code = "TLS-PIN",
                title = "Printer Security Certificate Changed",
                meaning = t.localizedMessage ?: "TLS certificate fingerprint changed for $host:$port.",
                actionHint = "If you recently updated printer firmware or replaced the printer, tap Reset TLS Pin to trust the new certificate."
            )
            t is SSLHandshakeException -> PrinterErrorDiagnosis(
                code = "TLS Handshake Error",
                title = "Secure Connection Verification Failed",
                meaning = t.localizedMessage ?: "TLS handshake with $host:$port failed.",
                actionHint = "If printer firmware updated its certificate, reset trust or verify same Wi-Fi."
            )
            t is UnknownHostException -> PrinterErrorDiagnosis(
                code = "DNS / Host Unreachable",
                title = "Printer Address Not Found",
                meaning = "Could not resolve '$host' on your local network.",
                actionHint = "Confirm phone and printer are on the exact same Wi-Fi network."
            )
            t is ConnectException || t is NoRouteToHostException -> PrinterErrorDiagnosis(
                code = "TCP Connection Refused",
                title = "Printer Not Responding",
                meaning = "Could not connect to $host:$port.",
                actionHint = "Make sure the printer is awake, Wi-Fi is solid blue/green, and IP hasn't changed."
            )
            t is SocketTimeoutException -> PrinterErrorDiagnosis(
                code = "Network Timeout",
                title = "Printer Timed Out",
                meaning = "Printer at $host:$port took too long to reply.",
                actionHint = "Check if the printer is busy or sleeping, and verify if the sheet already started printing."
            )
            else -> PrinterErrorDiagnosis(
                code = "Network Error",
                title = "Communication Error",
                meaning = t.localizedMessage ?: "Connection to $host:$port was interrupted.",
                actionHint = "Check Wi-Fi signal and retry."
            )
        }
    }

    private fun brandUnsupportedAttrHint(brand: PrinterBrand, printerName: String): String = when (brand) {
        PrinterBrand.HP -> "$printerName rejected a print option (e.g., HP E1 paper-size mismatch or 2-Sided on a single-sided Ink Tank)."
        PrinterBrand.CANON -> "$printerName rejected a media or duplex attribute not installed on this PIXMA/MAXIFY model."
        PrinterBrand.EPSON -> "$printerName rejected the requested paper size, duplex, or color attribute."
        PrinterBrand.BROTHER -> "$printerName rejected an unsupported duplex, tray, or media option."
        else -> "$printerName does not support one of the selected print attributes (duplex, paper size, or color mode)."
    }

    private fun brandHardwareFaultHint(brand: PrinterBrand): String = when (brand) {
        PrinterBrand.HP -> "HP printer reported a hardware fault (such as E3 carriage jam, E4 paper jam, or printhead cover open)."
        PrinterBrand.CANON -> "Canon printer reported a hardware fault (such as 5100 carriage error or 1300 paper jam)."
        PrinterBrand.EPSON -> "Epson printer reported a hardware fault (paper feed jam, cover open, or ink pad alert)."
        PrinterBrand.BROTHER -> "Brother printer reported a hardware fault (jam, cover open, or drum/toner alert)."
        else -> "Printer reported a hardware fault on the device."
    }
}
