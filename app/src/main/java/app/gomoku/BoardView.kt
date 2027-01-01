package app.gomoku

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

class BoardView(ctx: Context, val onTap: (Int) -> Unit) : View(ctx) {
    var moves: List<Int> = emptyList()
    var hints: List<Int> = emptyList()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, w)

    override fun onDraw(c: Canvas) {
        val g = width / 15f
        c.drawColor(Color.rgb(222, 184, 120))
        p.color = Color.rgb(80, 55, 30); p.strokeWidth = 2f
        for (i in 0..14) {
            val a = g / 2 + i * g
            c.drawLine(g / 2, a, width - g / 2, a, p)
            c.drawLine(a, g / 2, a, width - g / 2, p)
        }
        p.textSize = g * 0.5f
        moves.forEachIndexed { i, m ->
            val x = g / 2 + m % 15 * g; val y = g / 2 + m / 15 * g
            p.color = if (i % 2 == 0) Color.BLACK else Color.WHITE
            c.drawCircle(x, y, g * 0.43f, p)
            if (i == moves.lastIndex) { p.color = Color.RED; c.drawCircle(x, y, g * 0.1f, p) }
        }
        hints.forEachIndexed { i, m ->
            val x = g / 2 + m % 15 * g; val y = g / 2 + m / 15 * g
            p.color = if (i == 0) Color.rgb(0, 110, 70) else Color.rgb(50, 90, 160)
            c.drawCircle(x, y, g * 0.38f, p)
            p.color = Color.WHITE; c.drawText("${i + 1}", x, y + g * 0.18f, p)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) {
            val g = width / 15f
            val x = ((e.x - g / 2) / g).roundToInt(); val y = ((e.y - g / 2) / g).roundToInt()
            if (x in 0..14 && y in 0..14) onTap(y * 15 + x)
        }
        return true
    }
}
