package io.github.azevedo1z.maku.ui

import android.os.Build
import android.view.View
import android.view.WindowInsets

/**
 * Keeps the screen content clear of the always-visible navigation bar. Below Android 15 the window
 * already lays out around it (these insets are then 0); from Android 15 apps draw edge to edge, so
 * the bar's size is added as padding here.
 */
object NavigationBarInsets {

    private class Edges(val left: Int, val top: Int, val right: Int, val bottom: Int)

    fun padAround(view: View) {
        val base = Edges(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
        view.setOnApplyWindowInsetsListener { target, insets ->
            val bar = navigationBar(insets)
            target.setPadding(base.left + bar.left, base.top + bar.top, base.right + bar.right, base.bottom + bar.bottom)
            insets
        }
        view.requestApplyInsets()
    }

    private fun navigationBar(insets: WindowInsets): Edges =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bar = insets.getInsets(WindowInsets.Type.navigationBars())
            Edges(bar.left, bar.top, bar.right, bar.bottom)
        } else {
            @Suppress("DEPRECATION") // the only way before API 30; the status bar is hidden, so this is the nav bar
            Edges(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                insets.systemWindowInsetBottom,
            )
        }
}
