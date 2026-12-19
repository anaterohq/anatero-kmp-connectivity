package com.anatero.kmp.connectivity

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.NetworkInterface

/** The JVM has no network callback, so this looks at the network interfaces every few seconds while collected. */
internal actual fun networkChanges(): Flow<Boolean> = flow {
    while (true) {
        emit(hasNetwork())
        delay(POLL_MILLIS)
    }
}.flowOn(Dispatchers.IO)

private const val POLL_MILLIS = 3_000L

/** True when an interface other than loopback is up and has an address. */
private fun hasNetwork(): Boolean = runCatching {
    NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().any { nic ->
        nic.isUp && !nic.isLoopback && !nic.isVirtual && nic.inetAddresses.hasMoreElements()
    }
}.getOrDefault(true)
