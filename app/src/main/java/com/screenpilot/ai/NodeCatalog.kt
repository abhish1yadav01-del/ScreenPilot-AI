package com.screenpilot.ai

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

object NodeCatalog {
    data class Target(val id: String, val label: String, val bounds: Rect, val nodePath: String)

    fun scan(service: AccessibilityService): List<Target> {
        val root = service.rootInActiveWindow ?: return emptyList()
        val rootBounds = Rect()
        root.getBoundsInScreen(rootBounds)
        service.getSharedPreferences("sp_ui", 0).edit()
            .putString("content_bounds", listOf(rootBounds.left, rootBounds.top, rootBounds.right, rootBounds.bottom).joinToString(","))
            .apply()

        val found = mutableListOf<Pair<AccessibilityNodeInfo, Rect>>()
        fun walk(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 18 || found.size >= 100) return
            if (node.isVisibleToUser) {
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                val text = node.text?.toString().orEmpty().ifBlank { node.contentDescription?.toString().orEmpty() }
                if (bounds.width() > 18 && bounds.height() > 18 && (node.isClickable || node.isFocusable || text.isNotBlank())) {
                    found.add(AccessibilityNodeInfo.obtain(node) to bounds)
                }
            }
            for (index in 0 until node.childCount) {
                val child = node.getChild(index) ?: continue
                try { walk(child, depth + 1) } finally { child.recycle() }
            }
        }
        try { walk(root, 0) } finally { root.recycle() }

        val result = found.sortedWith(compareBy<Pair<AccessibilityNodeInfo, Rect>> { it.second.top }.thenBy { it.second.left })
            .take(60).mapIndexed { index, pair ->
                val node = pair.first
                val label = node.text?.toString().orEmpty()
                    .ifBlank { node.contentDescription?.toString().orEmpty() }
                    .ifBlank { node.viewIdResourceName?.substringAfterLast("/") ?: if (node.isClickable) "Clickable control" else "UI element" }
                Target("UI" + (index + 1).toString().padStart(2, '0'),
                    label.replace("|", " ").replace("\n", " ").take(42), pair.second, node.viewIdResourceName.orEmpty())
            }
        found.forEach { it.first.recycle() }
        service.getSharedPreferences("sp_ui", 0).edit()
            .putString("targets", encode(result)).putLong("updated", System.currentTimeMillis()).apply()
        return result
    }

    fun setOcrTargets(context: android.content.Context, boxes: List<Pair<String, Rect>>) {
        val targets = boxes.take(60).mapIndexed { index, pair ->
            Target("TXT" + (index + 1).toString().padStart(2, '0'),
                pair.first.replace("|", " ").replace("\n", " ").take(60), Rect(pair.second), "OCR")
        }
        context.getSharedPreferences("sp_ui", 0).edit()
            .putString("ocr_targets", encode(targets)).putLong("ocr_updated", System.currentTimeMillis()).apply()
    }

    fun targets(context: android.content.Context): List<Target> {
        val prefs = context.getSharedPreferences("sp_ui", 0)
        return decode(prefs.getString("targets", "").orEmpty())
    }

    fun ocrTargets(context: android.content.Context): List<Target> {
        val prefs = context.getSharedPreferences("sp_ui", 0)
        if (System.currentTimeMillis() - prefs.getLong("ocr_updated", 0L) > 5000L) return emptyList()
        return decode(prefs.getString("ocr_targets", "").orEmpty())
    }

    fun allTargets(context: android.content.Context): List<Target> = targets(context) + ocrTargets(context)

    private fun encode(items: List<Target>): String {
        return items.joinToString("\n") { item ->
            item.id + "|" + item.label + "|" +
                listOf(item.bounds.left, item.bounds.top, item.bounds.right, item.bounds.bottom).joinToString(",") +
                "|" + item.nodePath
        }
    }

    private fun decode(raw: String): List<Target> {
        val result = mutableListOf<Target>()
        for (line in raw.lineSequence()) {
            val parts = line.split("|", limit = 4)
            if (parts.size < 3) continue
            val values = parts[2].split(",").mapNotNull { it.toIntOrNull() }
            if (values.size != 4) continue
            result.add(Target(parts[0], parts[1], Rect(values[0], values[1], values[2], values[3]), parts.getOrElse(3) { "" }))
        }
        return result
    }
}
