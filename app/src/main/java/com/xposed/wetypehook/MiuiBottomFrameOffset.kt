package com.xposed.wetypehook

internal data class MiuiBottomFrameOffsetUpdate(val translationY: Float? = null) {
    companion object {
        val NO_CHANGE = MiuiBottomFrameOffsetUpdate()
    }
}

/**
 * Owns a vertical translation applied to the MIUI IME input frame so the frame's
 * padding-only bottom inset is hidden behind MIUI's bottom bar instead of
 * shrinking the keyboard height. The host never writes this translation, so we
 * yield if it changes unexpectedly.
 */
internal class MiuiBottomFrameOffset {
    private var originalTranslationY: Float? = null
    private var appliedTranslationY: Float? = null
    private var relinquished = false

    val hasAdjusted: Boolean
        get() = originalTranslationY != null

    val isRelinquished: Boolean
        get() = relinquished

    fun reconcile(
        enabled: Boolean,
        targetOffset: Int,
        currentTranslationY: Float
    ): MiuiBottomFrameOffsetUpdate {
        if (relinquished) return MiuiBottomFrameOffsetUpdate.NO_CHANGE
        val original = originalTranslationY
        if (original != null && currentTranslationY != appliedTranslationY) {
            // The host repositioned the frame while we owned it; leave its value alone.
            relinquished = true
            originalTranslationY = null
            appliedTranslationY = null
            return MiuiBottomFrameOffsetUpdate.NO_CHANGE
        }
        if (!enabled || targetOffset <= 0) {
            if (original == null) return MiuiBottomFrameOffsetUpdate.NO_CHANGE
            originalTranslationY = null
            appliedTranslationY = null
            return if (currentTranslationY == original) MiuiBottomFrameOffsetUpdate.NO_CHANGE
            else MiuiBottomFrameOffsetUpdate(original)
        }
        if (original == null) {
            if (currentTranslationY != 0f) {
                relinquished = true
                return MiuiBottomFrameOffsetUpdate.NO_CHANGE
            }
            originalTranslationY = 0f
            appliedTranslationY = targetOffset.toFloat()
            return MiuiBottomFrameOffsetUpdate(appliedTranslationY)
        }
        val target = targetOffset.toFloat()
        if (currentTranslationY == target) {
            appliedTranslationY = target
            return MiuiBottomFrameOffsetUpdate.NO_CHANGE
        }
        appliedTranslationY = target
        return MiuiBottomFrameOffsetUpdate(target)
    }
}