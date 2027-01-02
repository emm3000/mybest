package com.emm.mybest.data.reminder

import android.app.UiAutomation
import android.os.ParcelFileDescriptor
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

private const val ROW_TIMEOUT_MS = 10_000L
private const val ROW_INTERVAL_MS = 200L

internal class NotificationShade(private val uiAutomation: UiAutomation) {

    suspend fun swipeAway(text: String) {
        run("cmd statusbar expand-notifications")
        withTimeout(ROW_TIMEOUT_MS) {
            while (rowWith(text)?.performAction(AccessibilityNodeInfo.ACTION_DISMISS) != true) delay(ROW_INTERVAL_MS)
        }
    }

    fun close() = run("cmd statusbar collapse")

    private fun rowWith(text: String): AccessibilityNodeInfo? {
        val root = uiAutomation.rootInActiveWindow ?: return null
        val words = root.withDescendants().firstOrNull { it.text?.contains(text) == true }
        return generateSequence(words) { it.parent }
            .firstOrNull { AccessibilityAction.ACTION_DISMISS in it.actionList }
    }

    private fun AccessibilityNodeInfo.withDescendants(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@withDescendants)
        repeat(childCount) { index -> getChild(index)?.let { yieldAll(it.withDescendants()) } }
    }

    private fun run(command: String) {
        ParcelFileDescriptor.AutoCloseInputStream(uiAutomation.executeShellCommand(command)).use { it.readBytes() }
    }
}
