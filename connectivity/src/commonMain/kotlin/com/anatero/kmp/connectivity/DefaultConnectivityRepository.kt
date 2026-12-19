package com.anatero.kmp.connectivity

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/**
 * The platform's network listener, which runs only while someone collects [online] (and five seconds after, so a
 * screen that comes straight back doesn't restart it). [watch] emits the current state first, then every change.
 */
internal class DefaultConnectivityRepository(
    watch: Flow<Boolean>,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : ConnectivityRepository {
    /** What the listener said last, forgotten when it stops, so a new wait never trusts an old answer. */
    private val changes = watch
        .distinctUntilChanged()
        .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS, replayExpirationMillis = 0), replay = 1)

    override val online: StateFlow<Boolean> = changes.stateIn(scope, SharingStarted.WhileSubscribed(), initialValue = true)

    /** Waits for the listener's own answer rather than [online]'s value, which is only a guess before it reports. */
    override suspend fun awaitOnline() {
        changes.first { it }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
