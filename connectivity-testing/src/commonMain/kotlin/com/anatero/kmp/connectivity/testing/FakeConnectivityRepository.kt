package com.anatero.kmp.connectivity.testing

import com.anatero.kmp.connectivity.ConnectivityRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** For tests: a network the test switches with [online], counting how many times something waited on it. */
public class FakeConnectivityRepository(online: Boolean = true) : ConnectivityRepository {
    override val online: MutableStateFlow<Boolean> = MutableStateFlow(online)

    public var waits: Int = 0
        private set

    override suspend fun awaitOnline() {
        waits++
        super.awaitOnline()
    }
}
