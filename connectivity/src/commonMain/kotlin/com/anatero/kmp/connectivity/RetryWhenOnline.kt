package com.anatero.kmp.connectivity

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Tries a load again when it fails offline: [onOffline] shows it, then this waits for the network and tries
 * again. If the device says it's online but requests still fail, it waits longer each time (1, 2, 4 seconds, up
 * to 30), and starts again from 1 second once something loads. Other failures go on downstream, to `catch`.
 * The wait is part of the flow, so it stops when the screen leaves, and Retry (`reload()`) cuts it short.
 */
public fun <T> Flow<T>.retryWhenOnline(connectivity: ConnectivityRepository, onOffline: suspend (OfflineException) -> Unit): Flow<T> = flow {
    var attempt = 0
    val upstream = this@retryWhenOnline
        .onEach { attempt = 0 }
        .retryWhen { e, _ ->
            if (e !is OfflineException) return@retryWhen false
            onOffline(e)
            connectivity.awaitOnline()
            delay(backoff(attempt++))
            true
        }
    emitAll(upstream)
}

/** 1, 2, 4, 8, 16, then 30 seconds. The first second also lets the network settle: devices say online before requests work. */
internal fun backoff(attempt: Int): Duration = if (attempt >= 5) 30.seconds else (1 shl attempt).seconds
