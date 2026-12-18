package com.example.util

/**
 * Result of parsing a user-entered custom page/sheet print sequence
 * (e.g. "1, 2, 5, 7, 10" or "1-3, 6, 9-7").
 */
data class PrintSequenceParseResult(
    /** Valid 1-based sheet numbers in the exact order requested by the user. */
    val sheetNumbers: List<Int>,
    /** Optional human-readable error message when syntax is invalid or numbers are out of range. */
    val errorMessage: String? = null
) {
    val isValid: Boolean
        get() = errorMessage == null && sheetNumbers.isNotEmpty()
}

/**
 * Utility for building and validating Odd, Even, and Custom Sheet/Page print sequences.
 */
object PrintSequenceParser {

    internal const val MAX_EXPANDED_SHEETS = 2000

    /** Returns 1-based odd sheet numbers: 1, 3, 5, ... up to [totalSheets]. */
    fun oddSequence(totalSheets: Int): List<Int> {
        if (totalSheets <= 0) return emptyList()
        return (1..totalSheets step 2).toList()
    }

    /** Returns 1-based even sheet numbers: 2, 4, 6, ... up to [totalSheets]. */
    fun evenSequence(totalSheets: Int): List<Int> {
        if (totalSheets < 2) return emptyList()
        return (2..totalSheets step 2).toList()
    }

    /**
     * Parses a custom sequence string such as:
     * - "1, 2, 5, 7, 10"
     * - "1-3, 5, 8-6"
     * - "2 4 6"
     *
     * Preserves the exact sequence order typed by the user and validates against `1..totalSheets`.
     */
    fun parseCustomSequence(rawInput: String, totalSheets: Int): PrintSequenceParseResult {
        if (totalSheets <= 0) {
            return PrintSequenceParseResult(
                sheetNumbers = emptyList(),
                errorMessage = "No sheets available to print."
            )
        }

        val normalized = rawInput.trim()
        if (normalized.isEmpty()) {
            return PrintSequenceParseResult(
                sheetNumbers = emptyList(),
                errorMessage = "Enter sheet numbers, e.g. 1, 2, 5, 7, 10"
            )
        }

        // Normalize en-dash / em-dash to ASCII hyphen and strip surrounding spaces around hyphens
        val unified = normalized
            .replace('\u2013', '-')
            .replace('\u2014', '-')
            .replace(Regex("""\s*-\s*"""), "-")

        val tokens = unified
            .split(Regex("""[,;\s]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) {
            return PrintSequenceParseResult(
                sheetNumbers = emptyList(),
                errorMessage = "Enter sheet numbers, e.g. 1, 2, 5, 7, 10"
            )
        }

        val result = mutableListOf<Int>()
        for (token in tokens) {
            if (token.contains('-')) {
                val bounds = token.split('-')
                if (bounds.size != 2 || bounds[0].isEmpty() || bounds[1].isEmpty()) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Invalid range '$token'. Use format like 2-5."
                    )
                }
                val start = bounds[0].toIntOrNull()
                val end = bounds[1].toIntOrNull()
                if (start == null || end == null) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Invalid numbers in range '$token'."
                    )
                }
                if (start < 1 || end < 1 || start > totalSheets || end > totalSheets) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Range '$token' is out of bounds (1–$totalSheets)."
                    )
                }
                val rangeLen = kotlin.math.abs(end - start) + 1
                if (result.size + rangeLen > MAX_EXPANDED_SHEETS) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Sequence exceeds maximum of $MAX_EXPANDED_SHEETS sheets."
                    )
                }
                if (start <= end) {
                    for (n in start..end) result.add(n)
                } else {
                    for (n in start downTo end) result.add(n)
                }
            } else {
                val num = token.toIntOrNull()
                    ?: return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Invalid entry '$token'. Use numbers separated by commas."
                    )
                if (num < 1 || num > totalSheets) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Sheet $num is out of bounds (1–$totalSheets)."
                    )
                }
                if (result.size + 1 > MAX_EXPANDED_SHEETS) {
                    return PrintSequenceParseResult(
                        sheetNumbers = emptyList(),
                        errorMessage = "Sequence exceeds maximum of $MAX_EXPANDED_SHEETS sheets."
                    )
                }
                result.add(num)
            }
        }

        if (result.isEmpty()) {
            return PrintSequenceParseResult(
                sheetNumbers = emptyList(),
                errorMessage = "No valid sheets matched."
            )
        }

        return PrintSequenceParseResult(sheetNumbers = result, errorMessage = null)
    }

    /** Formats a compact readable summary of a sequence, e.g. "1, 2, 5, 7, 10". */
    fun formatPreviewSummary(sequence: List<Int>, maxDisplay: Int = 8): String {
        if (sequence.isEmpty()) return "None"
        val limit = maxDisplay.coerceAtLeast(1)
        return if (sequence.size <= limit) {
            sequence.joinToString(", ")
        } else {
            sequence.take(limit).joinToString(", ") + ", … (+${sequence.size - limit})"
        }
    }
}
