package com.videograbber.app.download

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Response
import java.io.IOException

/**
 * Runs a blocking OkHttp request while keeping the call cancellable.
 *
 * The watcher is a child of the current coroutine, so parent cancellation
 * cancels the in-flight call instead of waiting for the socket read timeout.
 */
internal suspend fun <T> withCancellableCall(
    call: Call,
    block: (Response) -> T
): T = coroutineScope {
    val cancellationWatcher = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }

    try {
        call.execute().use(block)
    } catch (error: IOException) {
        currentCoroutineContext().ensureActive()
        throw error
    } finally {
        cancellationWatcher.cancel()
    }
}
