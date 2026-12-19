package com.anatero.kmp.connectivity

import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.w3c.dom.events.Event

/** The window's online and offline events. */
internal actual fun networkChanges(): Flow<Boolean> = callbackFlow {
    trySend(window.navigator.onLine)
    val listener: (Event) -> Unit = { trySend(window.navigator.onLine) }
    window.addEventListener("online", listener)
    window.addEventListener("offline", listener)
    awaitClose {
        window.removeEventListener("online", listener)
        window.removeEventListener("offline", listener)
    }
}
