package com.anatero.kmp.connectivity

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private fun navigatorOnline(): Boolean = js("navigator.onLine")

private fun listen(onChange: (Boolean) -> Unit): JsAny =
    js("{ const f = () => onChange(navigator.onLine); window.addEventListener('online', f); window.addEventListener('offline', f); return f; }")

private fun unlisten(listener: JsAny): Unit =
    js("{ window.removeEventListener('online', listener); window.removeEventListener('offline', listener); }")

/** The window's online and offline events. */
internal actual fun networkChanges(): Flow<Boolean> = callbackFlow {
    trySend(navigatorOnline())
    val listener = listen { trySend(it) }
    awaitClose { unlisten(listener) }
}
