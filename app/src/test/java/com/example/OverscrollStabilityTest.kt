package com.example

import com.example.ui.theme.RubberBandOverscrollMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OverscrollStabilityTest {

    @Test
    fun consumeOverscroll_fromBottomPull_returnsSameSignConsumedDelta() {
        // Pulled up from the bottom -> negative overscroll offset (-80f).
        // Moving finger back down -> positive delta (+25f).
        // Consumed delta MUST be positive (+25f) so remaining = available - consumed = 0f,
        // NOT negative (-25f) which previously caused remaining = +50f violent bounce loops.
        val result = RubberBandOverscrollMath.consumeOverscroll(
            currentOffset = -80f,
            delta = 25f
        )

        assertEquals(-55f, result.newOffset, 0.001f)
        assertEquals(25f, result.consumedDelta, 0.001f)
        assertEquals(0f, 25f - result.consumedDelta, 0.001f)
    }

    @Test
    fun consumeOverscroll_fromBottomPull_exceedingOffset_clampsCleanlyToZero() {
        val result = RubberBandOverscrollMath.consumeOverscroll(
            currentOffset = -30f,
            delta = 90f
        )

        assertEquals(0f, result.newOffset, 0.001f)
        assertEquals(30f, result.consumedDelta, 0.001f)
        // Remaining scroll passed to list is strictly positive and strictly smaller than raw delta
        val remaining = 90f - result.consumedDelta
        assertEquals(60f, remaining, 0.001f)
    }

    @Test
    fun consumeOverscroll_fromTopPull_returnsSameSignNegativeConsumedDelta() {
        val result = RubberBandOverscrollMath.consumeOverscroll(
            currentOffset = 60f,
            delta = -20f
        )

        assertEquals(40f, result.newOffset, 0.001f)
        assertEquals(-20f, result.consumedDelta, 0.001f)
        assertEquals(0f, -20f - result.consumedDelta, 0.001f)
    }

    @Test
    fun consumeOverscroll_sameDirectionPull_consumesNothingInPreScroll() {
        val bottomPull = RubberBandOverscrollMath.consumeOverscroll(
            currentOffset = -50f,
            delta = -15f
        )
        assertEquals(-50f, bottomPull.newOffset, 0.001f)
        assertEquals(0f, bottomPull.consumedDelta, 0.001f)

        val topPull = RubberBandOverscrollMath.consumeOverscroll(
            currentOffset = 50f,
            delta = 15f
        )
        assertEquals(50f, topPull.newOffset, 0.001f)
        assertEquals(0f, topPull.consumedDelta, 0.001f)
    }

    @Test
    fun accumulateOverscroll_repeatedHeavyBottomPull_staysStrictlyBoundedAndMonotonic() {
        val maxPx = 200f
        var offset = 0f
        repeat(50) {
            val next = RubberBandOverscrollMath.accumulateOverscroll(
                currentOffset = offset,
                delta = -120f,
                maxOverscrollPx = maxPx
            )
            assertTrue("Offset must remain <= previous offset during bottom pull", next <= offset)
            assertTrue("Offset must stay within -maxOverscrollPx", next >= -maxPx)
            offset = next
        }
        assertTrue("Offset magnitude must never exceed maxOverscrollPx", abs(offset) <= maxPx)
    }

    @Test
    fun alternatingJitterNearBottom_neverAmplifiesRemainingScrollDelta() {
        var offset = -95f
        val jitterDeltas = listOf(12f, -10f, 18f, -15f, 30f, -20f, 50f, 40f, 20f)
        for (delta in jitterDeltas) {
            val pre = RubberBandOverscrollMath.consumeOverscroll(offset, delta)
            offset = pre.newOffset
            val remaining = delta - pre.consumedDelta
            assertTrue(
                "Remaining delta ($remaining) must never exceed raw delta ($delta) magnitude",
                abs(remaining) <= abs(delta) + 0.001f
            )
            if (remaining != 0f) {
                offset = RubberBandOverscrollMath.accumulateOverscroll(offset, remaining, 240f)
            }
            assertTrue("Offset must remain strictly bounded", abs(offset) <= 240f)
        }
    }
}
