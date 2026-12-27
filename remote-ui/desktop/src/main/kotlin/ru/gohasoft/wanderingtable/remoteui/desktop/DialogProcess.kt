package ru.gohasoft.wanderingtable.remoteui.desktop

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** Swing requires a desktop JVM. Robolectric can force its own worker into headless mode. */
object DialogProcess {
    fun choose(paths: List<String>): String? = exchange(
        send = {
            writeUTF("choose")
            writeInt(paths.size)
            paths.forEach { writeUTF(it) }
        },
        receive = { readUTF() },
    )

    fun login(server: String, id: String): Credentials? = exchange(
        send = { writeUTF("login"); writeUTF(server); writeUTF(id) },
        receive = { Credentials(readUTF(), CharArray(readInt()) { readChar() }) },
    )

    // These are private binary pipes, never inherited by the Gradle console. No command line
    // arguments, environment variables, files or logging carry credentials.
    private fun <T> exchange(send: DataOutputStream.() -> Unit, receive: DataInputStream.() -> T): T? {
        val java = File(System.getProperty("java.home"), "bin/java")
        val classes = File(requireNotNull(System.getProperty("news.dialog.lib")), "*")
        val process = ProcessBuilder(java.path, "-Djava.awt.headless=false", "-cp", classes.path,
            DialogProcess::class.java.name).start()
        try {
            DataOutputStream(process.outputStream.buffered()).use { it.send() }
            val result = DataInputStream(process.inputStream.buffered()).use {
                if (it.readBoolean()) it.receive() else null
            }
            if (process.waitFor() != 0) throw PublicationFailure("Не удалось закрыть окно публикации")
            return result
        } catch (_: IOException) {
            throw PublicationFailure("Не удалось открыть окно публикации. Проверьте графический сеанс и JDK")
        } finally {
            if (process.isAlive) process.destroy()
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        // A stopped Gradle worker must not leave the author waiting in an orphaned window.
        ProcessHandle.current().parent().ifPresent { parent ->
            parent.onExit().thenRun { kotlin.system.exitProcess(1) }
        }
        val input = DataInputStream(System.`in`.buffered())
        val pipe = DataOutputStream(System.out)
        try {
            when (input.readUTF()) {
                "choose" -> {
                    val file = chooseSource(List(input.readInt()) { input.readUTF() })
                    pipe.writeBoolean(true)
                    pipe.writeUTF(file)
                }
                "login" -> {
                    val credentials = prompt(input.readUTF(), input.readUTF())
                    try {
                        pipe.writeBoolean(true)
                        pipe.writeUTF(credentials.email)
                        pipe.writeInt(credentials.password.size)
                        credentials.password.forEach { pipe.writeChar(it.code) }
                    } finally {
                        credentials.password.fill('\u0000')
                    }
                }
                else -> error("Unknown dialog")
            }
        } catch (_: PublicationFailure) {
            pipe.writeBoolean(false)
        } finally {
            pipe.flush()
        }
    }
}
