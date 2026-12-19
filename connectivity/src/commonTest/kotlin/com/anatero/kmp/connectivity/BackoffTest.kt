package com.anatero.kmp.connectivity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class BackoffTest {
    @Test
    fun backoffDoublesUpToThirtySeconds() {
        assertEquals(listOf(1, 2, 4, 8, 16, 30, 30).map { it.seconds }, (0..6).map(::backoff))
    }
}
