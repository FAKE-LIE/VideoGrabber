package com.videograbber.app.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import okio.Timeout
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class CancellableCallTest {

    @Test
    fun cancellationCancelsBlockingCall() = runBlocking {
        val call = BlockingCall()
        val job = launch(Dispatchers.Default) {
            withCancellableCall(call) {
                error("A cancelled request must not reach the response block")
            }
        }

        assertTrue(call.started.await(5, TimeUnit.SECONDS))
        withTimeout(5_000) {
            job.cancelAndJoin()
        }

        assertTrue(call.canceled.get())
    }

    private class BlockingCall : Call {
        val started = CountDownLatch(1)
        val canceled = AtomicBoolean(false)
        private val executed = AtomicBoolean(false)
        private val release = CountDownLatch(1)

        override fun request(): Request =
            Request.Builder().url("https://example.com/media").build()

        override fun execute(): Response {
            executed.set(true)
            started.countDown()
            release.await(10, TimeUnit.SECONDS)
            throw IOException("connection cancelled")
        }

        override fun enqueue(responseCallback: Callback) {
            error("enqueue is not used by this test")
        }

        override fun cancel() {
            canceled.set(true)
            release.countDown()
        }

        override fun isExecuted(): Boolean = executed.get()

        override fun isCanceled(): Boolean = canceled.get()

        override fun timeout(): Timeout = Timeout()

        override fun clone(): Call = this
    }
}
