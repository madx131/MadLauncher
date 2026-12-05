package com.madlauncher

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/**
 * Opens two apps in split screen the way a normal activity can:
 * start the first app, then the second with [Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT]
 * while this activity is still alive. An open foldable inner screen is sent left and right.
 */
class SplitScreenActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            finishAndRemoveTask()
            return
        }
        val primary = intent.getStringExtra(EXTRA_FIRST)?.let { packageManager.getLaunchIntentForPackage(it) }
        val adjacent = intent.getStringExtra(EXTRA_SECOND)?.let { packageManager.getLaunchIntentForPackage(it) }
        if (primary == null || adjacent == null) {
            finishAndRemoveTask()
            return
        }
        primary.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET,
        )
        adjacent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK,
        )
        val book = SplitAxis.book(this)
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        val left = Rect(0, 0, width / 2, height)
        val right = Rect(width / 2, 0, width, height)
        if (book) startActivity(primary, splitHalf(MODE_PRIMARY, left)) else startActivity(primary)
        handler.postDelayed({
            runCatching {
                if (book) startActivity(adjacent, splitHalf(MODE_SECONDARY, right)) else startActivity(adjacent)
            }
            finishAndRemoveTask()
        }, ADJACENT_DELAY_MS)
    }

    private fun splitHalf(mode: Int, bounds: Rect): Bundle {
        val options = ActivityOptions.makeBasic()
        options.launchBounds = bounds
        runCatching {
            ActivityOptions::class.java
                .getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                .invoke(options, mode)
        }
        val bundle = options.toBundle() ?: Bundle()
        bundle.putInt("android.activity.windowingMode", mode)
        return bundle
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FIRST = "split_first"
        const val EXTRA_SECOND = "split_second"
        private const val ADJACENT_DELAY_MS = 350L
        private const val MODE_PRIMARY = 3
        private const val MODE_SECONDARY = 4
    }
}

/** Left/right when the screen is wide, or when a foldable's inner screen is open. */
object SplitAxis {
    private const val BOOK_WIDTH_DP = 585

    fun sideBySide(context: Context): Boolean {
        val dm = context.resources.displayMetrics
        val widthDp = dm.widthPixels / dm.density
        val heightDp = dm.heightPixels / dm.density
        return widthDp > heightDp || book(context)
    }

    /** Open inner screen of a fold, even while that screen is taller than it is wide. */
    fun book(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)) return false
        val dm = context.resources.displayMetrics
        val widthDp = dm.widthPixels / dm.density
        val heightDp = dm.heightPixels / dm.density
        return widthDp >= BOOK_WIDTH_DP && widthDp <= heightDp
    }
}
