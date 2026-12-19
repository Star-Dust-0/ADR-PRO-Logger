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
        val typed = TypedValue()
        val resolved = context.theme.resolveAttribute(android.R.attr.textColorPrimary, typed, true)
        val base = if (resolved && typed.resourceId != 0) {
            ContextCompat.getColor(context, typed.resourceId)
        } else {
            Color.GRAY
        }
        color = ColorUtils.setAlphaComponent(base, 31)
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
