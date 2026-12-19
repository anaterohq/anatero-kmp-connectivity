package com.anatero.kmp.connectivity

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultConnectivityRepositoryTest {

    @Test
    fun awaitOnlineReturnsWhenTheNetworkComesBack() = runTest {
        val network = MutableStateFlow(false)
        val connectivity = DefaultConnectivityRepository(network, backgroundScope)
        val wait = async { connectivity.awaitOnline() }
        runCurrent()
        assertFalse(wait.isCompleted)
        network.value = true
        runCurrent()
        assertTrue(wait.isCompleted)
    }

    @Test
    fun theListenerRunsOnlyWhileSomeoneCollects() = runTest {
        var listening = 0
        val network = MutableStateFlow(true)
        val connectivity = DefaultConnectivityRepository(network.onStart { listening++ }.onCompletion { listening-- }, backgroundScope)
        runCurrent()
        assertEquals(0, listening)
        val screen = launch { connectivity.online.collect {} }
        runCurrent()
        assertEquals(1, listening)
        screen.cancel()
        advanceTimeBy(5_001)
        assertEquals(0, listening)
    }
}
