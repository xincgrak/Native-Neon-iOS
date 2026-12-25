package com.example.lan

import com.example.game.model.CustomRoomSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets

data class StageShareState(
    val isRunning: Boolean = false,
    val shareUrl: String = "",
    val hostIp: String = LanStageShareServer.DEFAULT_DISPLAY_IP,
    val port: Int = 0,
    val roomName: String = "",
    val error: String? = null
)

/**
 * Lightweight browser-accessible LAN HTTP server for sharing Room Builder `.ns` stages (#23).
 * Binds to an ephemeral random available port on 0.0.0.0 and advertises http://10.28.49.20:<port>.
 */
class LanStageShareServer {
    companion object {
        const val DEFAULT_DISPLAY_IP = "10.28.49.20"

        private fun escapeHtml(raw: String): String = raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

        private fun sanitizeFileName(raw: String): String = raw
            .lowercase()
            .replace(Regex("[^a-z0-9_-]"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "neon_stage" }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    fun start(room: CustomRoomSpec): StageShareState {
        stop()
        val nsBytes = room.encodeNsFile().toByteArray(StandardCharsets.UTF_8)
        val safeFileName = "${sanitizeFileName(room.name)}.ns"
        val safeRoomTitle = escapeHtml(room.name.ifBlank { "Custom Stage" })
        val safeMode = escapeHtml(room.creationMode.label)
        val wavesInfo = if (room.isInfiniteWaves) "Endless"
        else if (room.creationMode.name == "ADVANCED") "${room.advancedWaveCount} custom waves"
        else "${room.waveCount} waves"

        return try {
            val srv = ServerSocket(0)
            serverSocket = srv
            val port = srv.localPort
            val url = "http://$DEFAULT_DISPLAY_IP:$port"

            acceptJob = scope.launch {
                while (isActive && !srv.isClosed) {
                    val client = runCatching { srv.accept() }.getOrNull() ?: break
                    launch { handleClient(client, safeRoomTitle, safeMode, wavesInfo, room.blocks.size, safeFileName, nsBytes) }
                }
            }

            StageShareState(
                isRunning = true,
                shareUrl = url,
                hostIp = DEFAULT_DISPLAY_IP,
                port = port,
                roomName = room.name,
                error = null
            )
        } catch (e: Exception) {
            StageShareState(
                isRunning = false,
                error = "Could not start stage sharing right now."
            )
        }
    }

    private fun handleClient(
        socket: Socket,
        safeTitle: String,
        safeMode: String,
        wavesInfo: String,
        blockCount: Int,
        fileName: String,
        nsBytes: ByteArray
    ) {
        runCatching {
            socket.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
            val requestLine = reader.readLine().orEmpty()
            val path = requestLine.split(" ").getOrNull(1).orEmpty().substringBefore('?')

            val out = socket.getOutputStream()
            if (path == "/download" || path == "/$fileName") {
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: application/octet-stream\r\n")
                    append("Content-Disposition: attachment; filename=\"$fileName\"\r\n")
                    append("Content-Length: ${nsBytes.size}\r\n")
                    append("X-Content-Type-Options: nosniff\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(StandardCharsets.UTF_8)
                out.write(headers)
                out.write(nsBytes)
            } else {
                val html = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="utf-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1" />
                      <title>$safeTitle — Neon Stage</title>
                      <style>
                        * { box-sizing: border-box; }
                        body {
                          margin: 0; padding: 24px;
                          font-family: system-ui, -apple-system, sans-serif;
                          background: #060914; color: #e2e8f0;
                          display: flex; align-items: center; justify-content: center;
                          min-height: 100vh;
                        }
                        .card {
                          width: 100%; max-width: 440px;
                          background: #0f172a; border: 1px solid #00f5ff55;
                          border-radius: 16px; padding: 24px;
                          box-shadow: 0 0 32px #00f5ff22;
                        }
                        .tag { color: #00f5ff; font-size: 12px; font-weight: 700; letter-spacing: 0.12em; text-transform: uppercase; }
                        h1 { margin: 8px 0 12px; font-size: 24px; }
                        .meta { color: #94a3b8; font-size: 14px; line-height: 1.6; margin-bottom: 20px; }
                        .btn {
                          display: block; text-align: center; text-decoration: none;
                          background: #00f5ff; color: #04101c; font-weight: 800;
                          padding: 14px 18px; border-radius: 12px; font-size: 15px;
                        }
                        .hint { margin-top: 14px; font-size: 12px; color: #64748b; text-align: center; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <div class="tag">Neon Striker Stage Share</div>
                        <h1>$safeTitle</h1>
                        <div class="meta">
                          Mode: <strong>$safeMode</strong><br/>
                          Waves: <strong>${escapeHtml(wavesInfo)}</strong><br/>
                          Cover Blocks: <strong>$blockCount</strong><br/>
                          File: <strong>${escapeHtml(fileName)}</strong>
                        </div>
                        <a class="btn" href="/download">Download Stage (.ns)</a>
                        <div class="hint">Open Neon Striker → Room Builder → Import .ns to play this stage.</div>
                      </div>
                    </body>
                    </html>
                """.trimIndent().toByteArray(StandardCharsets.UTF_8)
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: text/html; charset=utf-8\r\n")
                    append("Content-Length: ${html.size}\r\n")
                    append("X-Content-Type-Options: nosniff\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(StandardCharsets.UTF_8)
                out.write(headers)
                out.write(html)
            }
            out.flush()
            socket.close()
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}
