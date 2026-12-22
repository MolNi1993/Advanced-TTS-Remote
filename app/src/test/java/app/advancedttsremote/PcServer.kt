package app.advancedttsremote

import java.io.Closeable
import java.io.File
import java.nio.file.Files

/** Startet Advanced TTS mit Sprach-Attrappe aus dem Nachbarordner (oder aus ADVANCED_TTS_DIR). */
class PcServer(delay: Double = 0.08) : Closeable {
    private val dir = Files.createTempDirectory("advtts").toFile()
    val out = File(dir, "mp3")
    private val process: Process
    private val lines: java.io.BufferedReader

    init {
        val project = File(System.getenv("ADVANCED_TTS_DIR") ?: "../../advanced-tts")
        process = ProcessBuilder("python3", "tests/remote_demo.py", dir.path, "$delay").directory(project).redirectError(File("/dev/null")).start()
        lines = process.inputStream.bufferedReader()
        while (lines.readLine().let { it ?: error("Server startet nicht") } != "READY") Unit
    }

    fun command(text: String): String {
        process.outputStream.apply { write("$text\n".toByteArray()); flush() }
        return lines.readLine()
    }

    fun newPairLink() = command("pair")

    override fun close() {
        process.destroy()
        dir.deleteRecursively()
    }
}
