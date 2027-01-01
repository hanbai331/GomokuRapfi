package app.gomoku

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val moves = mutableListOf<Int>()
    private lateinit var engine: Engine
    private lateinit var board: BoardView
    private lateinit var status: TextView
    private lateinit var mode: Spinner
    private lateinit var rule: Spinner
    private lateinit var level: Spinner
    private var human = 0          // 0: người cầm đen, 1: người cầm trắng
    private var thinking = false
    private val analysing get() = mode.selectedItemPosition == 1

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        engine = Engine(this)
        board = BoardView(this, ::tap)
        status = TextView(this).apply { textSize = 15f; setPadding(24, 16, 24, 16) }
        mode = spinner("Đấu bot", "Phân tích tự do") { reset() }
        rule = spinner("Luật tự do", "Đúng 5 quân", "Chặn hai đầu") { reset() }
        level = spinner("Dễ", "Trung bình", "Khó", "Tối đa") { reset() }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        col.addView(row(mode, rule, level))
        col.addView(board)
        col.addView(row(
            button("Ván mới") { reset() },
            button("Đi lại") { undo() },
            button("Đổi bên") { human = 1 - human; reset() }))
        col.addView(status)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onDestroy() { engine.stop(); super.onDestroy() }

    private fun row(vararg v: View) = LinearLayout(this).also { r ->
        v.forEach { r.addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
    }

    private fun button(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

    private fun spinner(vararg items: String, f: () -> Unit) = Spinner(this).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, items)
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            var last = 0
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != last) { last = pos; f() }
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
    }

    private fun reset() { moves.clear(); update() }

    private fun undo() {
        if (moves.isEmpty()) return
        moves.removeAt(moves.lastIndex)
        while (!analysing && moves.isNotEmpty() && moves.size % 2 != human) moves.removeAt(moves.lastIndex)
        update()
    }

    private fun tap(m: Int) {
        if (m in moves || winner() || (!analysing && (thinking || moves.size % 2 != human))) return
        moves.add(m); update()
    }

    private fun winner(): Boolean {
        val last = moves.lastOrNull() ?: return false
        val side = (moves.size - 1) % 2
        val own = moves.filterIndexed { i, _ -> i % 2 == side }.toSet()
        val opp = moves.filterIndexed { i, _ -> i % 2 != side }.toSet()
        fun at(set: Set<Int>, x: Int, y: Int) = x in 0..14 && y in 0..14 && y * 15 + x in set
        return listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1).any { (dx, dy) ->
            var a = 0; var b = 0
            while (at(own, last % 15 - (a + 1) * dx, last / 15 - (a + 1) * dy)) a++
            while (at(own, last % 15 + (b + 1) * dx, last / 15 + (b + 1) * dy)) b++
            val n = a + b + 1
            when (rule.selectedItemPosition) {
                0 -> n >= 5
                1 -> n == 5
                else -> n == 5 && !(at(opp, last % 15 - (a + 1) * dx, last / 15 - (a + 1) * dy) &&
                                    at(opp, last % 15 + (b + 1) * dx, last / 15 + (b + 1) * dy))
            }
        }
    }

    private fun name(m: Int) = "${'A' + m % 15}${15 - m / 15}"

    private fun show(text: String, hints: List<Int> = emptyList()) {
        status.text = text; board.moves = moves.toList(); board.hints = hints; board.invalidate()
    }

    private fun update() {
        engine.stop(); thinking = false
        if (winner()) return show(if (moves.size % 2 == 1) "Đen thắng" else "Trắng thắng")
        if (moves.size == 225) return show("Hoà")
        if (!analysing && moves.size % 2 == human) return show("Lượt của bạn")
        thinking = true
        show(if (analysing) "Đang phân tích…" else "Bot đang nghĩ…")
        val lv = level.selectedItemPosition
        val bot = !analysing
        engine.search(moves.toList(), rule.selectedItemPosition,
            if (bot) intArrayOf(300, 800, 2000, 5000)[lv] else 5000,
            if (bot) intArrayOf(15, 45, 75, 100)[lv] else 100,
            if (bot) 1 else 3) { best, lines, error ->
            val snapshot = moves.size
            runOnUiThread {
                if (snapshot != moves.size || !thinking) return@runOnUiThread
                thinking = false
                if (best == null) show("Engine lỗi: $error")
                else if (bot) { if (best !in moves) moves.add(best); update() }
                else show(lines.mapIndexed { i, l ->
                    "${i + 1}. ${l.win}% (độ sâu ${l.depth}): ${l.moves.take(8).joinToString(" ", transform = ::name)}"
                }.joinToString("\n"), lines.mapNotNull { it.moves.firstOrNull() })
            }
        }
    }
}
