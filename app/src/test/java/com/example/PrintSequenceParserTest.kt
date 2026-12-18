package com.example

import com.example.util.PrintSequenceParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintSequenceParserTest {

    @Test
    fun testOddAndEvenSequences() {
        assertEquals(listOf(1, 3, 5, 7, 9), PrintSequenceParser.oddSequence(10))
        assertEquals(listOf(2, 4, 6, 8, 10), PrintSequenceParser.evenSequence(10))
        assertEquals(listOf(1), PrintSequenceParser.oddSequence(1))
        assertEquals(emptyList<Int>(), PrintSequenceParser.evenSequence(1))
        assertEquals(emptyList<Int>(), PrintSequenceParser.oddSequence(0))
    }

    @Test
    fun testCustomCommaSeparatedSequence() {
        val res = PrintSequenceParser.parseCustomSequence("1, 2, 5, 7, 10", totalSheets = 12)
        assertTrue(res.isValid)
        assertNull(res.errorMessage)
        assertEquals(listOf(1, 2, 5, 7, 10), res.sheetNumbers)
    }

    @Test
    fun testCustomRangesAndReverseRangesPreserveOrder() {
        val res = PrintSequenceParser.parseCustomSequence("1-3, 8, 6-4", totalSheets = 10)
        assertTrue(res.isValid)
        assertEquals(listOf(1, 2, 3, 8, 6, 5, 4), res.sheetNumbers)
    }

    @Test
    fun testSpaceAndSemicolonDelimiters() {
        val res = PrintSequenceParser.parseCustomSequence("2 4; 6 , 9", totalSheets = 10)
        assertTrue(res.isValid)
        assertEquals(listOf(2, 4, 6, 9), res.sheetNumbers)
    }

    @Test
    fun testOutOfBoundsValidation() {
        val high = PrintSequenceParser.parseCustomSequence("1, 2, 15", totalSheets = 10)
        assertFalse(high.isValid)
        assertNotNull(high.errorMessage)

        val zero = PrintSequenceParser.parseCustomSequence("0, 1", totalSheets = 10)
        assertFalse(zero.isValid)
        assertNotNull(zero.errorMessage)
    }

    @Test
    fun testInvalidSyntaxValidation() {
        val alpha = PrintSequenceParser.parseCustomSequence("1, abc, 3", totalSheets = 10)
        assertFalse(alpha.isValid)
        assertNotNull(alpha.errorMessage)

        val malformedRange = PrintSequenceParser.parseCustomSequence("1-2-3", totalSheets = 10)
        assertFalse(malformedRange.isValid)
        assertNotNull(malformedRange.errorMessage)

        val blank = PrintSequenceParser.parseCustomSequence("   ", totalSheets = 10)
        assertFalse(blank.isValid)
        assertNotNull(blank.errorMessage)
    }
}
