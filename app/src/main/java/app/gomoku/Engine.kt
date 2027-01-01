package app.gomoku

import android.content.Context
import java.io.File
import kotlin.concurrent.thread

data class Line(val win: Float, val depth: String, val moves: List<Int>)

/** Mỗi lần tìm nước chạy một tiến trình Rapfi mới; huỷ = kill tiến trình. */
class Engine(private val ctx: Context) {
    private var proc: Process? = null

    init {
        for (name in ctx.assets.list("engine")!!) {
            ctx.assets.open("engine/$name").use { i ->
                File(ctx.filesDir, name).outputStream().use { i.copyTo(it) }
            }
        }
    }

    fun stop() { proc?.destroy(); proc = null }

    fun search(moves: List<Int>, rule: Int, ms: Int, strength: Int, nbest: Int, size: Int, maxDepth: Int, progress: (String, List<Line>) -> Unit,
               done: (best: Int?, lines: List<Line>, error: String?) -> Unit) {
        stop()
        val p = try {
            ProcessBuilder(ctx.applicationInfo.nativeLibraryDir + "/librapfi.so")
                .directory(ctx.filesDir).redirectErrorStream(true).start()
        } catch (e: Exception) { done(null, emptyList(), e.message); return }
        proc = p
        val cmd = buildString {
            appendLine("START $size")
            appendLine("INFO RULE ${if (rule == 0) 0 else 1}")
            appendLine("INFO TIMEOUT_TURN $ms")
            appendLine("INFO TIMEOUT_MATCH 2000000000")
            appendLine("INFO STRENGTH $strength")
            appendLine("INFO SHOW_DETAIL 2")
            if (maxDepth > 0) appendLine("INFO MAX_DEPTH $maxDepth")
            appendLine("YXBOARD")
            moves.forEachIndexed { i, m ->
                appendLine("${m % size},${m / size},${if (i % 2 == moves.size % 2) 1 else 2}")
            }
            appendLine("DONE")
            appendLine("YXNBEST $nbest")
        }
        thread {
            val lines = sortedMapOf<Int, Line>()
            var best: Int? = null
            var log = ""
            try {
                p.outputStream.write(cmd.toByteArray()); p.outputStream.flush()
                val r = p.inputStream.bufferedReader()
                var pv = 0; var win = 0f; var depth = ""
                while (best == null) {
                    val s = r.readLine() ?: break
                    val v = s.substringAfterLast(' ')
                    when {
                        s.startsWith("INFO PV ") -> v.toIntOrNull()?.let { pv = it }
                        s.startsWith("INFO DEPTH ") -> depth = v
                        s == "INFO PV DONE" -> if (p === proc) progress(depth, lines.values.toList())
                        s.startsWith("INFO WINRATE ") -> win = (v.toFloatOrNull() ?: 0f) * 100
                        s.startsWith("INFO BESTLINE ") ->
                            lines[pv] = Line(win, depth, s.drop(14).trim().split(" ").mapNotNull { parse(it, size) })
                        s.matches(Regex("\\d+,\\d+")) -> best = parse(s, size)
                        else -> log = s
                    }
                }
            } catch (e: Exception) { log = e.message ?: "" }
            p.destroy()
            if (proc === p) done(best, lines.values.toList(), if (best == null) log else null)
        }
    }

    private fun parse(s: String, size: Int): Int? {
        val (x, y) = s.split(",").map { it.toIntOrNull() ?: return null }
            .takeIf { it.size == 2 } ?: return null
        return y * size + x
    }
}
