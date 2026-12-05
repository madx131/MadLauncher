package com.madlauncher.a11y

import android.accessibilityservice.AccessibilityService
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.madlauncher.notif.SystemShadeController

/**
 * Swipes a card off the phone Overview. Sideloaded launchers cannot call removeTask,
 * so this opens the system Overview and dismisses the card the way a finger would.
 */
object SystemOverviewDismiss {
    private val handler = Handler(Looper.getMainLooper())
    private var pending = mutableListOf<String>()
    private val seen = HashSet<String>()
    private var attempt = 0
    private var clearAll = false
    private var service: MadAccessibilityService? = null
    private val pollRunnable = Runnable { poll() }
    private const val TAG = "SystemOverviewDismiss"
    private var lastLogMs = 0L

    fun logWindows(svc: AccessibilityService) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastLogMs < 800L) return
        lastLogMs = now
        val lines = ArrayList<String>()
        svc.windows?.forEach { window ->
            val root = window.root ?: return@forEach
            val bits = ArrayList<String>()
            walk(root) { node ->
                val text = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
                if (text.length in 2..40 && bits.size < 12) bits += text
            }
            lines += "${root.packageName} type=${window.type} ${bits.joinToString("|")}"
        }
        Log.i(TAG, "windows ${lines.joinToString(" || ")}")
    }

    fun start(labels: List<String>, clearAll: Boolean) {
        val next = labels.map { it.trim() }.filter { it.length >= 2 }.distinct()
        if (next.isEmpty()) return
        handler.post {
            val svc = MadAccessibilityService.instance ?: return@post
            service = svc
            pending = next.toMutableList()
            seen.clear()
            attempt = 0
            this.clearAll = clearAll
            SystemShadeController.expandRecents(svc)
            handler.removeCallbacks(pollRunnable)
            schedule(280L)
        }
    }

    private fun schedule(delayMs: Long) {
        handler.removeCallbacks(pollRunnable)
        handler.postDelayed(pollRunnable, delayMs)
    }

    private fun poll() {
        val svc = service ?: MadAccessibilityService.instance
        if (svc == null || pending.isEmpty() || attempt++ > 14) {
            finish(svc)
            return
        }
        val roots = roots(svc)
        if (clearAll && clickClearAll(roots)) {
            pending.clear()
            schedule(360L)
            return
        }
        val visible = pending.filter { label -> findCard(roots, label) != null }
        Log.i(TAG, "poll $attempt pending=$pending visible=$visible roots=${roots.size}")
        seen += visible
        for (label in visible) {
            val card = findCard(roots, label) ?: continue
            val close = findClose(card.node)
            if (close != null && close.performAction(AccessibilityNodeInfo.ACTION_CLICK)) continue
            swipe(svc, card.bounds, up = attempt % 2 == 1)
        }
        pending.removeAll { label -> label in seen && findCard(roots, label) == null }
        if (pending.isEmpty()) finish(svc) else schedule(320L)
    }

    private fun finish(svc: AccessibilityService?) {
        handler.removeCallbacks(pollRunnable)
        pending.clear()
        seen.clear()
        service = null
        svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
    }

    private fun roots(svc: AccessibilityService): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        svc.rootInActiveWindow?.let { out += it }
        runCatching {
            svc.windows?.forEach { window ->
                window.root?.let { out += it }
            }
        }
        return out
    }

    private fun findCard(roots: List<AccessibilityNodeInfo>, label: String): Card? {
        val needle = label.lowercase()
        var best: Card? = null
        for (root in roots) {
            walk(root) { node ->
                val hay = haystack(node)
                if (!hay.contains(needle)) return@walk
                val card = cardOf(node)
                val area = card.bounds.width() * card.bounds.height()
                if (area < 8_000) return@walk
                if (best == null || area > best!!.bounds.width() * best!!.bounds.height()) {
                    best = card
                }
            }
        }
        return best
    }

    private fun cardOf(node: AccessibilityNodeInfo): Card {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        var owner = node
        var current = node.parent
        var guard = 0
        while (current != null && guard++ < 8) {
            val parent = Rect()
            current.getBoundsInScreen(parent)
            val taller = parent.height() > rect.height() && parent.height() < 2400
            val wider = parent.width() > rect.width()
            if (taller || (wider && parent.height() > 200)) {
                rect.set(parent)
                owner = current
            }
            if (rect.height() > 500 && rect.width() > 400) break
            current = current.parent
        }
        return Card(owner, rect)
    }

    private fun findClose(card: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var found: AccessibilityNodeInfo? = null
        walk(card) { node ->
            if (found != null) return@walk
            val hay = haystack(node)
            val close = hay.contains("close") || hay.contains("dismiss") || hay.contains("关闭") || hay.contains("清除")
            if (close && node.isClickable) found = node
        }
        return found
    }

    private fun clickClearAll(roots: List<AccessibilityNodeInfo>): Boolean {
        for (root in roots) {
            var clicked = false
            walk(root) { node ->
                if (clicked) return@walk
                val hay = haystack(node)
                val match = hay.contains("clear all") || hay.contains("close all") ||
                    hay.contains("清除全部") || hay.contains("全部清除") || hay.contains("清除所有")
                if (!match) return@walk
                val target = if (node.isClickable) node else clickableParent(node)
                if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    clicked = true
                }
            }
            if (clicked) return true
        }
        return false
    }

    private fun clickableParent(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current = node.parent
        var guard = 0
        while (current != null && guard++ < 5) {
            if (current.isClickable) return current
            current = current.parent
        }
        return null
    }

    private fun swipe(svc: AccessibilityService, rect: Rect, up: Boolean) {
        val path = Path()
        if (up) {
            path.moveTo(rect.centerX().toFloat(), rect.centerY().toFloat())
            path.lineTo(rect.centerX().toFloat(), (rect.top - 280).coerceAtLeast(40).toFloat())
        } else {
            path.moveTo(rect.centerX().toFloat(), rect.centerY().toFloat())
            path.lineTo(40f, rect.centerY().toFloat())
        }
        val stroke = android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 260)
        val gesture = android.accessibilityservice.GestureDescription.Builder().addStroke(stroke).build()
        svc.dispatchGesture(gesture, null, null)
    }

    private fun haystack(node: AccessibilityNodeInfo): String {
        return buildString {
            append(node.contentDescription ?: "")
            append(' ')
            append(node.text ?: "")
            append(' ')
            append(node.viewIdResourceName ?: "")
        }.lowercase()
    }

    private fun walk(root: AccessibilityNodeInfo, visit: (AccessibilityNodeInfo) -> Unit) {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var guard = 0
        while (queue.isNotEmpty() && guard++ < 800) {
            val node = queue.removeFirst()
            visit(node)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
    }

    private data class Card(val node: AccessibilityNodeInfo, val bounds: Rect)

}
