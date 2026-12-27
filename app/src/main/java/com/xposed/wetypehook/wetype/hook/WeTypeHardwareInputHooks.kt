package com.xposed.wetypehook.wetype.hook

import android.inputmethodservice.InputMethodService
import android.view.KeyCharacterMap
import android.view.KeyEvent
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethod
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.xposed.sameAs

/**
 * 让 adb `input text`（虚拟键盘注入）输入的字符直接提交到输入框，不再弹出微信输入法的“打字浮层”。
 *
 * 宿主把硬件/虚拟键盘的字符按键交给内部硬件键盘处理器（HardwareKeyProcessor）：字符被包装成普通
 * 输入法按键参数送进候选词引擎，形成 composing 文本并弹出候选浮层。这里仅在事件来自虚拟键盘设备
 * （deviceId == [KeyCharacterMap.VIRTUAL_KEYBOARD] = -1，adb `input text` / `input keyevent` 注入的
 * 按键都是 -1）且是普通可见字符时，跳过宿主原有流程，直接 commitText 到当前 InputConnection。
 * 外接实体键盘（真实 deviceId 不为 -1）仍保留微信输入法原有的硬件键盘候选体验；退格、回车、
 * 方向键、Shift 等功能键以及 Ctrl/Alt/Meta 组合键不拦截，继续交给宿主处理。
 */
internal object WeTypeHardwareInputHooks {
    private const val IME_SERVICE_CLASS = "com.tencent.wetype.plugin.hld.WxHldService"

    fun hook() {
        val serviceClass = loadClassOrNull(IME_SERVICE_CLASS)
        if (serviceClass == null) {
            Log.e("Skip hardware input hook: missing $IME_SERVICE_CLASS")
            return
        }
        runCatching {
            serviceClass.findMethod {
                name == "onKeyDown" &&
                    parameterTypes.sameAs(Int::class.java, KeyEvent::class.java)
            }
        }.onSuccess { method ->
            method.hookBefore { param ->
                val event = param.argumentOrNull(1) as? KeyEvent ?: return@hookBefore
                val text = directCommitText(event) ?: return@hookBefore
                val service = param.thisObject as? InputMethodService ?: return@hookBefore
                val connection = service.currentInputConnection ?: return@hookBefore
                connection.commitText(text, 1)
                param.result = true
            }
        }.onFailure { Log.e(it) }

        runCatching {
            serviceClass.findMethod {
                name == "onKeyUp" &&
                    parameterTypes.sameAs(Int::class.java, KeyEvent::class.java)
            }
        }.onSuccess { method ->
            method.hookBefore { param ->
                val event = param.argumentOrNull(1) as? KeyEvent ?: return@hookBefore
                if (directCommitText(event) == null) return@hookBefore
                // 对应的按下事件已被直接提交并吞掉，抬起事件也一并吞掉，避免宿主做多余的收尾处理。
                param.result = true
            }
        }.onFailure { Log.e(it) }
    }

    private fun directCommitText(event: KeyEvent): String? =
        directCommitTextForVirtualKey(event.deviceId, event.metaState, event.unicodeChar)
}

/**
 * 虚拟键盘注入的普通可见字符返回应直接提交的文本；其他按键返回 null，交回宿主处理。
 */
internal fun directCommitTextForVirtualKey(deviceId: Int, metaState: Int, unicode: Int): String? {
    if (deviceId != KeyCharacterMap.VIRTUAL_KEYBOARD) return null
    val shortcutModifiers = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or
        KeyEvent.META_CTRL_RIGHT_ON or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON or
        KeyEvent.META_ALT_RIGHT_ON or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON or
        KeyEvent.META_META_RIGHT_ON
    if (metaState and shortcutModifiers != 0) return null
    if (unicode <= 0 || unicode < 0x20 || unicode == 0x7F) return null
    return String(Character.toChars(unicode))
}