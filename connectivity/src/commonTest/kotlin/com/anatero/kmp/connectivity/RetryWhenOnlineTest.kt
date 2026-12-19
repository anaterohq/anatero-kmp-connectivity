package com.anatero.kmp.connectivity

import com.anatero.kmp.connectivity.testing.FakeConnectivityRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class RetryWhenOnlineTest {

    @Test
    fun aLoadThatFailsOfflineIsTriedAgain() = runTest {
        var tries = 0
        val values = flow {
            tries++
            if (tries == 1) throw OfflineException()
            emit("project")
        }.retryWhenOnline(FakeConnectivityRepository()) {}.toList()
        assertEquals(listOf("project"), values)
        assertEquals(2, tries)
    }

    @Test
    fun otherFailuresGoDownstreamWithoutARetry() = runTest {
        var tries = 0
        val offline = mutableListOf<OfflineException>()
        val connectivity = FakeConnectivityRepository()
        val error = IllegalStateException("forbidden")
        val thrown = assertFailsWith<IllegalStateException> {
            flow<String> {
                tries++
                throw error
            }.retryWhenOnline(connectivity) { offline += it }.toList()
        }
        assertSame(error, thrown)
        assertEquals(1, tries)
        assertEquals(emptyList(), offline)
        assertEquals(0, connectivity.waits)
    }

    @Test
    fun onOfflineReceivesEachOfflineFailure() = runTest {
        val failures = listOf(OfflineException(), OfflineException())
        var tries = 0
        val offline = mutableListOf<OfflineException>()
        flow {
            if (tries < failures.size) throw failures[tries++]
            emit(Unit)
        }.retryWhenOnline(FakeConnectivityRepository()) { offline += it }.toList()
        assertEquals(failures, offline)
    }

    @Test
    fun theRetryWaitsForTheNetwork() = runTest {
        var tries = 0
        var offlineCalls = 0
        val values = mutableListOf<String>()
        val connectivity = FakeConnectivityRepository(online = false)
        backgroundScope.launch {
            flow {
                tries++
                if (tries == 1) throw OfflineException()
                emit("project")
            }.retryWhenOnline(connectivity) { offlineCalls++ }.collect { values += it }
        }
        runCurrent()
        advanceTimeBy(600_000)
        assertEquals(1, tries)
        assertEquals(1, offlineCalls)
        assertEquals(1, connectivity.waits)

        connectivity.online.value = true
        runCurrent()
        advanceTimeBy(999)
        assertEquals(1, tries)
        advanceTimeBy(2)
        assertEquals(2, tries)
        assertEquals(listOf("project"), values)
    }

    @Test
    fun theWaitGrowsWhileRequestsKeepFailingOnline() = runTest {
        val tries = mutableListOf<Long>()
        val values = flow {
            tries += testScheduler.currentTime
            if (tries.size < 9) throw OfflineException()
            emit("project")
        }.retryWhenOnline(FakeConnectivityRepository()) {}.toList()
        assertEquals(listOf("project"), values)
        assertEquals(listOf(0L, 1_000, 3_000, 7_000, 15_000, 31_000, 61_000, 91_000, 121_000), tries)
    }

    @Test
    fun theWaitStartsAgainFromOneSecondOnceSomethingLoads() = runTest {
        val tries = mutableListOf<Long>()
        val values = flow {
            tries += testScheduler.currentTime
            emit(tries.size)
            if (tries.size < 4) throw OfflineException()
        }.retryWhenOnline(FakeConnectivityRepository()) {}.toList()
        assertEquals(listOf(1, 2, 3, 4), values)
        assertEquals(listOf(0L, 1_000, 2_000, 3_000), tries)
    }

    @Test
    fun theWaitGrowsAgainAfterAReset() = runTest {
        val tries = mutableListOf<Long>()
        flow {
            tries += testScheduler.currentTime
            if (tries.size == 3) emit(Unit)
            if (tries.size < 5) throw OfflineException()
        }.retryWhenOnline(FakeConnectivityRepository()) {}.toList()
        assertEquals(listOf(0L, 1_000, 3_000, 4_000, 6_000), tries)
    }

    @Test
    fun eachCollectionCountsItsOwnAttempts() = runTest {
        val connectivity = FakeConnectivityRepository()
        var tries = 0
        val load = flow {
            tries++
            if (tries % 3 != 0) throw OfflineException()
            emit(testScheduler.currentTime)
        }.retryWhenOnline(connectivity) {}
        val first = load.toList().single()
        val second = load.toList().single()
        assertEquals(3_000, first)
        assertEquals(6_000, second)
        assertEquals(4, connectivity.waits)
    }
}
