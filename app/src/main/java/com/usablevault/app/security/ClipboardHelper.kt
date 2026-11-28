package com.usablevault.app.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object ClipboardHelper {
    var defaultClearDelayMs: Long = 30_000L
    private var autoClearJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        clearDelayMs: Long = defaultClearDelayMs,
        isSensitive: Boolean = true,
        onCleared: (() -> Unit)? = null
    ) {
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return

        val clip = ClipData.newPlainText(label, text)
        if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            clip.description.extras = PersistableBundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                } else {
                    putBoolean("android.content.extra.IS_SENSITIVE", true)
                }
            }
        }

        clipboardManager.setPrimaryClip(clip)

        autoClearJob?.cancel()
        autoClearJob = scope.launch {
            delay(clearDelayMs)
            clearClipboardIfTextMatches(clipboardManager, text, onCleared)
        }
    }

    private fun clearClipboardIfTextMatches(
        clipboardManager: ClipboardManager,
        expectedText: String,
        onCleared: (() -> Unit)?
    ) {
        try {
            val clip = clipboardManager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val currentText = clip.getItemAt(0).text?.toString()
                if (currentText == expectedText) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        clipboardManager.clearPrimaryClip()
                    } else {
                        clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
                    }
                    onCleared?.invoke()
                }
            }
        } catch (_: Exception) {
            // Ignore security or state exceptions during background clipboard operations
        }
    }

    fun clearClipboardImmediately(context: Context) {
        autoClearJob?.cancel()
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboardManager.clearPrimaryClip()
        } else {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }
}
