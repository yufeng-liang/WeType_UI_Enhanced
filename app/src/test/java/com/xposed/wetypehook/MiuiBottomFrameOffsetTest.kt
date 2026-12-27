package com.xposed.wetypehook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiuiBottomFrameOffsetTest {
    private val noChange = MiuiBottomFrameOffsetUpdate()

    @Test
    fun appliesAndUpdatesTheFrameTranslationWithoutTouchingTheHostValue() {
        val state = MiuiBottomFrameOffset()
        assertEquals(MiuiBottomFrameOffsetUpdate(48f), state.reconcile(true, 48, 0f))
        assertTrue(state.hasAdjusted)
        assertEquals(noChange, state.reconcile(true, 48, 48f))
        assertEquals(MiuiBottomFrameOffsetUpdate(72f), state.reconcile(true, 72, 48f))
        assertEquals(MiuiBottomFrameOffsetUpdate(0f), state.reconcile(false, 0, 72f))
        assertFalse(state.hasAdjusted)
        assertEquals(noChange, state.reconcile(false, 0, 0f))
    }

    @Test
    fun hostTranslationRewriteMakesTheCompensationYield() {
        val state = MiuiBottomFrameOffset()
        assertEquals(MiuiBottomFrameOffsetUpdate(48f), state.reconcile(true, 48, 0f))
        assertEquals(noChange, state.reconcile(true, 48, 12f))
        assertTrue(state.isRelinquished)
        assertFalse(state.hasAdjusted)
        assertEquals(noChange, state.reconcile(true, 48, 0f))
    }

    @Test
    fun refusesToOwnAFrameTheHostAlreadyTranslates() {
        val state = MiuiBottomFrameOffset()
        assertEquals(noChange, state.reconcile(true, 48, 12f))
        assertTrue(state.isRelinquished)
        assertFalse(state.hasAdjusted)
    }

    @Test
    fun zeroInsetDoesNotAcquireOwnership() {
        val state = MiuiBottomFrameOffset()
        assertEquals(noChange, state.reconcile(true, 0, 0f))
        assertFalse(state.hasAdjusted)
        assertFalse(state.isRelinquished)
    }
}