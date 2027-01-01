package com.videograbber.app.download

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DownloadCancellationCleanupTest {

    @Test
    fun cancelStopsRequestAndRemovesTempDirectory() = runBlocking {
        val requestStarted = CountDownLatch(1)
        val stopServer = AtomicBoolean(false)
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val serverThread = Thread {
            serveSlowChunkedResponse(server, requestStarted, stopServer)
        }.apply {
            isDaemon = true
            start()
        }

        try {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val task = DownloadTask(
                candidate = VideoCandidate(
                    url = "http://127.0.0.1:${server.localPort}/media.mp4",
                    title = "cancel",
                    streamType = VideoStreamType.MP4
                ),
                fileName = "cancel.mp4"
            )
            val tempDir = File(context.cacheDir, "dl_${task.id}")
            val job = launch(Dispatchers.IO) {
                DownloadEngine.runDownload(
                    context = context,
                    task = task,
                    useDesktopUa = false,
                    hlsConcurrency = 1,
                    onUpdate = {}
                )
            }

            assertTrue(requestStarted.await(10, TimeUnit.SECONDS))
            assertTrue(tempDir.exists())
            withTimeout(5_000) {
                job.cancelAndJoin()
            }

            assertFalse(tempDir.exists())
        } finally {
            stopServer.set(true)
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    private fun serveSlowChunkedResponse(
        server: ServerSocket,
        requestStarted: CountDownLatch,
        stopServer: AtomicBoolean
    ) {
        try {
            server.accept().use { socket ->
                readRequestHeaders(socket)
                requestStarted.countDown()
                socket.getOutputStream().apply {
                    write(
                        (
                            "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: video/mp4\r\n" +
                                "Transfer-Encoding: chunked\r\n" +
                                "Connection: close\r\n\r\n"
                            ).toByteArray(Charsets.US_ASCII)
                    )
                    flush()

                    val chunk = ByteArray(64 * 1024)
                    val chunkHeader = "${chunk.size.toString(16)}\r\n"
                        .toByteArray(Charsets.US_ASCII)
                    val chunkEnd = "\r\n".toByteArray(Charsets.US_ASCII)
                    while (!stopServer.get()) {
                        write(chunkHeader)
                        write(chunk)
                        write(chunkEnd)
                        flush()
                        Thread.sleep(20)
                    }
                }
            }
        } catch (_: IOException) {
            // Expected when the client cancels the request.
        }
    }

    private fun readRequestHeaders(socket: Socket) {
        val input = socket.getInputStream().bufferedReader(Charsets.US_ASCII)
        while (true) {
            val line = input.readLine() ?: return
            if (line.isEmpty()) return
        }
    }
}
