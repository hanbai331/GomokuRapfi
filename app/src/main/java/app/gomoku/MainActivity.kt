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
    private lateinit var sizeText: TextView
    private lateinit var depthBox: Spinner
    private lateinit var showDepth: CheckBox
    private var n = 15
    private var human = 0          // 0: người cầm đen, 1: người cầm trắng
    private var thinking = false
    private var gen = 0            // bỏ qua kết quả của lần tìm cũ
    private val analysing get() = mode.selectedItemPosition == 1

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        engine = Engine(this)
        board = BoardView(this, ::tap)
        status = TextView(this).apply { textSize = 15f; setPadding(24, 16, 24, 16) }
        mode = spinner("Đấu bot", "Phân tích tự do") { reset() }
        rule = spinner("Luật tự do", "Đúng 5 quân", "Chặn hai đầu") { reset() }
        level = spinner("Dễ", "Trung bình", "Khó", "Tối đa") { reset() }
        sizeText = TextView(this).apply { text = "15"; textSize = 20f; gravity = android.view.Gravity.CENTER }
        depthBox = spinner("Không giới hạn", "Sâu 8", "Sâu 12", "Sâu 16", "Sâu 20", "Sâu 25", "Sâu 30") { update() }
        showDepth = CheckBox(this).apply { text = "Hiện độ sâu"; isChecked = true
            setOnCheckedChangeListener { _, _ -> update() } }
        board.size = 15
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        col.addView(row(mode, rule))
        col.addView(row(level))
        col.addView(row(
            TextView(this).apply { text = "Kích thước bàn cờ"; textSize = 16f; setPadding(24, 0, 0, 0) },
            button("−") { resize(-1) }, sizeText, button("+") { resize(1) }).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL })
        col.addView(row(depthBox, showDepth))
        col.addView(board)
        col.addView(row(
            button("Ván mới") { reset() },
            button("Đi lại") { undo() },
            button("Đổi bên") { human = 1 - human; reset() },
            button("Dừng") { if (analysing && thinking) { engine.stop(); gen++; thinking = false; board.keepScreenOn = false
                status.text = "Đã dừng\n" + status.text } }))
        col.addView(status)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onDestroy() { engine.stop(); super.onDestroy() }

    private fun row(vararg v: View) = LinearLayout(this).also { r ->
        v.forEach { r.addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
    }

    private fun button(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

    private fun spinner(vararg items: String, start: Int = 0, f: () -> Unit) = Spinner(this).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, items)
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            var last = start
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != last) { last = pos; f() }
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
    }

    private fun resize(d: Int) {
        val next = (n + d).coerceIn(10, 20)
        if (next == n) return
        n = next; sizeText.text = "$n"; reset()
    }

    private fun reset() { moves.clear(); update() }

    private fun undo() {
        if (moves.isEmpty()) return
        moves.removeAt(moves.lastIndex)
        while (!analysing && moves.isNotEmpty() && moves.size % 2 != human) moves.removeAt(moves.lastIndex)
        update()
    }

    private fun tap(m: Int) {
        if (m >= n * n || m in moves || winner() || (!analysing && (thinking || moves.size % 2 != human))) return
        moves.add(m); update()
    }

    private fun winner(): Boolean {
        val last = moves.lastOrNull() ?: return false
        val side = (moves.size - 1) % 2
        val own = moves.filterIndexed { i, _ -> i % 2 == side }.toSet()
        val opp = moves.filterIndexed { i, _ -> i % 2 != side }.toSet()
        fun at(set: Set<Int>, x: Int, y: Int) = x in 0 until n && y in 0 until n && y * n + x in set
        return listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1).any { (dx, dy) ->
            var a = 0; var b = 0
            while (at(own, last % n - (a + 1) * dx, last / n - (a + 1) * dy)) a++
            while (at(own, last % n + (b + 1) * dx, last / n + (b + 1) * dy)) b++
            val n = a + b + 1
            when (rule.selectedItemPosition) {
                0 -> n >= 5
                1 -> n == 5
                else -> n == 5 && !(at(opp, last % n - (a + 1) * dx, last / n - (a + 1) * dy) &&
                                    at(opp, last % n + (b + 1) * dx, last / n + (b + 1) * dy))
            }
        }
    }

    private fun name(m: Int) = "${'A' + m % n}${n - m / n}"

    private fun show(text: String, hints: List<Int> = emptyList()) {
        status.text = text; board.size = n; board.moves = moves.toList(); board.hints = hints; board.invalidate()
    }

    private fun report(lines: List<Line>) {
        val top = lines.filter { it.moves.isNotEmpty() }.sortedByDescending { it.win }
        show(top.mapIndexed { i, l ->
            val depth = if (showDepth.isChecked) " (độ sâu ${l.depth})" else ""
            "${i + 1}. ${"%.1f".format(l.win)}%$depth: ${l.moves.take(8).joinToString(" ", transform = ::name)}"
        }.joinToString("\n"), top.map { it.moves.first() })
    }

    private fun update() {
        engine.stop(); thinking = false; board.keepScreenOn = false
        val g = ++gen
        if (winner()) return show(if (moves.size % 2 == 1) "Đen thắng" else "Trắng thắng")
        if (moves.size == n * n) return show("Hoà")
        if (!analysing && moves.size % 2 == human) return show("Lượt của bạn")
        thinking = true
        show(if (analysing) "Đang phân tích…" else "Bot đang nghĩ…")
        board.keepScreenOn = true
        val lv = level.selectedItemPosition
        val bot = !analysing
        engine.search(moves.toList(), rule.selectedItemPosition,
            if (bot) intArrayOf(300, 800, 2000, 5000)[lv] else 2000000000,   // phân tích: coi như không giới hạn
            if (bot) intArrayOf(15, 45, 75, 100)[lv] else 100,
            if (bot) 1 else 3, n,
            if (bot) 0 else intArrayOf(0, 8, 12, 16, 20, 25, 30)[depthBox.selectedItemPosition],
            { depth, lines -> runOnUiThread {
                if (g == gen && thinking) {
                    if (!bot) report(lines)
                    else if (showDepth.isChecked) status.text = "Bot đang nghĩ… độ sâu $depth"
                }
            } }) { best, lines, error -> runOnUiThread {
                if (g != gen) return@runOnUiThread
                thinking = false; board.keepScreenOn = false
                if (best == null) show("Engine lỗi: $error")
                else if (bot) { if (best !in moves) moves.add(best); update() }
                else { report(lines); status.text = "Đã phân tích xong\n" + status.text }
            } }
    }
}
