package com.anatero.kmp.connectivity

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

/**
 * The repository of the device's network state: whether it has a network. Screens use it to reload by themselves
 * once a load that failed offline can work again (see [retryWhenOnline]).
 */
public interface ConnectivityRepository {
    /**
     * True while the device has a network. A hint for when to try again, not proof the server can be reached: never
     * show a screen as offline from this alone, only when a request fails with an [OfflineException].
     */
    public val online: StateFlow<Boolean>

    /** Returns once the device has a network, at once if it has one now. */
    public suspend fun awaitOnline() {
        online.first { it }
    }
}

/**
 * The device's [ConnectivityRepository]. Create one for the whole app (a Koin `single`, say): it watches the
 * platform only while someone waits on it. Each one holds a coroutine scope for as long as the app runs and is
 * never closed, so don't create one per screen or per request.
 */
public fun ConnectivityRepository(): ConnectivityRepository = DefaultConnectivityRepository(networkChanges())
