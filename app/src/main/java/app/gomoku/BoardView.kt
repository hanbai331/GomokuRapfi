package app.gomoku

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

class BoardView(ctx: Context, val onTap: (Int) -> Unit) : View(ctx) {
    var moves: List<Int> = emptyList()
    var size = 15
    var hints: List<Int> = emptyList()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, w)

    // Mỗi bên chừa một ô lề để ghi toạ độ
    private val cell get() = width / (size + 1f)
    private fun pos(i: Int) = cell * (i + 1)

    override fun onDraw(c: Canvas) {
        val g = cell
        c.drawColor(Color.rgb(222, 184, 120))
        p.color = Color.rgb(80, 55, 30); p.strokeWidth = 2f; p.textSize = g * 0.42f
        for (i in 0 until size) {
            c.drawLine(pos(0), pos(i), pos(size - 1), pos(i), p)
            c.drawLine(pos(i), pos(0), pos(i), pos(size - 1), p)
            c.drawText("${'A' + i}", pos(i), height - g * 0.12f, p)
            c.drawText("${size - i}", g * 0.28f, pos(i) + g * 0.15f, p)
        }
        p.textSize = g * 0.5f
        moves.forEachIndexed { i, m ->
            val x = pos(m % size); val y = pos(m / size)
            p.color = if (i % 2 == 0) Color.BLACK else Color.WHITE
            c.drawCircle(x, y, g * 0.43f, p)
            if (i == moves.lastIndex) { p.color = Color.RED; c.drawCircle(x, y, g * 0.1f, p) }
        }
        hints.forEachIndexed { i, m ->
            val x = pos(m % size); val y = pos(m / size)
            p.color = if (i == 0) Color.rgb(0, 110, 70) else Color.rgb(50, 90, 160)
            c.drawCircle(x, y, g * 0.38f, p)
            p.color = Color.WHITE; c.drawText("${i + 1}", x, y + g * 0.18f, p)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) {
            val x = (e.x / cell - 1).roundToInt(); val y = (e.y / cell - 1).roundToInt()
            if (x in 0 until size && y in 0 until size) onTap(y * size + x)
        }
        return true
    }
}
