package com.example

import com.example.util.LocaleMapAr
import com.example.util.LocaleMapDe
import com.example.util.LocaleMapEs
import com.example.util.LocaleMapFr
import com.example.util.LocaleMapHi
import com.example.util.LocaleMapJa
import com.example.util.LocaleMapPt
import com.example.util.LocaleMapRu
import com.example.util.LocaleMapZh
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ensures all 9 bundled translation maps stay strictly in key parity and contain
 * no blank translated values, preventing silent drift across the ~2.5k-entry locale files.
 */
class LocaleMapParityTest {

    private val allLocaleMaps: Map<String, Map<String, String>> = linkedMapOf(
        "es" to LocaleMapEs.map,
        "fr" to LocaleMapFr.map,
        "de" to LocaleMapDe.map,
        "hi" to LocaleMapHi.map,
        "ja" to LocaleMapJa.map,
        "pt" to LocaleMapPt.map,
        "ru" to LocaleMapRu.map,
        "zh" to LocaleMapZh.map,
        "ar" to LocaleMapAr.map
    )

    @Test
    fun allLocaleMapsHaveExactKeyParity() {
        val baselineKeys = LocaleMapEs.map.keys
        assertTrue("Baseline locale map (es) should not be empty", baselineKeys.isNotEmpty())

        allLocaleMaps.forEach { (code, map) ->
            val missing = baselineKeys - map.keys
            val extra = map.keys - baselineKeys
            assertTrue(
                "Locale '$code' is missing ${missing.size} key(s): ${missing.take(5)}",
                missing.isEmpty()
            )
            assertTrue(
                "Locale '$code' has ${extra.size} extra key(s): ${extra.take(5)}",
                extra.isEmpty()
            )
        }
    }

    @Test
    fun allLocaleMapsContainNoBlankTranslations() {
        allLocaleMaps.forEach { (code, map) ->
            val blankKeys = map.entries
                .filter { (key, value) -> key.isNotBlank() && value.isBlank() }
                .map { it.key }
            assertTrue(
                "Locale '$code' has ${blankKeys.size} blank translation(s): ${blankKeys.take(5)}",
                blankKeys.isEmpty()
            )
        }
    }
}
