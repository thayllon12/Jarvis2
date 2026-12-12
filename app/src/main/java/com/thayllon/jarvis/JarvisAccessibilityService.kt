package com.thayllon.jarvis

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: JarvisAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 120
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun readVisibleText(maxChars: Int = 3500): String {
        val root = rootInActiveWindow ?: return ""
        val output = StringBuilder()
        collectText(root, output, maxChars)
        root.recycle()
        return output.toString().trim()
    }

    private fun collectText(node: AccessibilityNodeInfo?, output: StringBuilder, maxChars: Int) {
        if (node == null || output.length >= maxChars) return
        val text = node.text?.toString()?.trim().orEmpty()
        val description = node.contentDescription?.toString()?.trim().orEmpty()
        if (text.isNotBlank() && output.length < maxChars) output.append(text).append('\n')
        if (description.isNotBlank() && description != text && output.length < maxChars) output.append(description).append('\n')
        for (index in 0 until node.childCount) {
            if (output.length >= maxChars) break
            val child = node.getChild(index)
            collectText(child, output, maxChars)
            child?.recycle()
        }
    }

    fun clickVisibleText(target: String): Boolean {
        if (target.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        val matches = root.findAccessibilityNodeInfosByText(target)
        var clicked = false
        for (node in matches) {
            var candidate: AccessibilityNodeInfo? = node
            while (candidate != null) {
                if (candidate.isClickable && candidate.isEnabled) {
                    clicked = candidate.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    break
                }
                val parent = candidate.parent
                if (candidate !== node) candidate.recycle()
                candidate = parent
            }
            if (clicked) break
        }
        root.recycle()
        return clicked
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}
