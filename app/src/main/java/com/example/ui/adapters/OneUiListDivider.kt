package com.example.ui.adapters

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.TypedValue
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView

/**
 * The One UI list divider: one hairline between rows, inset to the row text, taken from the
 * theme's own text colour at 12% alpha so it follows dark mode and the colour palette.
 */
class OneUiListDivider(
    context: Context,
    private val startInsetDp: Float = 22f,
) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density
    private val paint = Paint().apply {
        color = ColorUtils.setAlphaComponent(themeTextColor(context), 31)
    }

    /**
     * textColorPrimary can be a plain colour or a colour state list depending on the theme (and on
     * dark mode), so resolve both shapes and never throw while a list is being set up.
     */
    private fun themeTextColor(context: Context): Int {
        val typed = TypedValue()
        if (!context.theme.resolveAttribute(android.R.attr.textColorPrimary, typed, true)) return Color.GRAY
        if (typed.type >= TypedValue.TYPE_FIRST_COLOR_INT && typed.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return typed.data
        }
        return try {
            if (typed.resourceId != 0) ContextCompat.getColor(context, typed.resourceId) else Color.GRAY
        } catch (_: Throwable) {
            Color.GRAY
        }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val inset = (startInsetDp * density).toInt()
        val thickness = density.toInt().coerceAtLeast(1)
        for (index in 0 until parent.childCount - 1) {
            val child = parent.getChildAt(index)
            val params = child.layoutParams as? RecyclerView.LayoutParams ?: continue
            val top = child.bottom + params.bottomMargin
            canvas.drawRect(
                (child.left + inset).toFloat(),
                top.toFloat(),
                (child.right - inset).toFloat(),
                (top + thickness).toFloat(),
                paint,
            )
        }
    }
}
