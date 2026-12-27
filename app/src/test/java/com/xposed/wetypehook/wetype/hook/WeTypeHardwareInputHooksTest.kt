package com.xposed.wetypehook.wetype.hook

import android.view.KeyCharacterMap
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeTypeHardwareInputHooksTest {
    private val virtualKeyboard = KeyCharacterMap.VIRTUAL_KEYBOARD
    private val shiftMeta = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON

    @Test
    fun virtualKeyboardPrintableCharsAreCommittedDirectly() {
        assertEquals("h", directCommitTextForVirtualKey(virtualKeyboard, 0, 'h'.code))
        assertEquals("Z", directCommitTextForVirtualKey(virtualKeyboard, shiftMeta, 'Z'.code))
        assertEquals(" ", directCommitTextForVirtualKey(virtualKeyboard, 0, ' '.code))
        assertEquals("_", directCommitTextForVirtualKey(virtualKeyboard, shiftMeta, '_'.code))
        assertEquals("中", directCommitTextForVirtualKey(virtualKeyboard, 0, 0x4E2D))
    }

    @Test
    fun physicalKeyboardsKeepTheirOriginalHardwareKeyboardFlow() {
        assertNull(directCommitTextForVirtualKey(0, 0, 'a'.code))
        assertNull(directCommitTextForVirtualKey(3, 0, 'a'.code))
    }

    @Test
    fun nonPrintableAndShortcutKeysAreLeftToHost() {
        // adb input keyevent 67 / 66：退格、回车
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, 0, 0))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, 0, '\n'.code))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, 0, '\t'.code))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, 0, 0x7F))
        // adb input text 注入大写字母时会先带一个 Shift 按键事件（unicodeChar 为 0）
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, KeyEvent.META_SHIFT_ON, 0))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, KeyEvent.META_CTRL_ON, 'a'.code))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, KeyEvent.META_ALT_ON, 'a'.code))
        assertNull(directCommitTextForVirtualKey(virtualKeyboard, KeyEvent.META_META_ON, 'a'.code))
    }
}