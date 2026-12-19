package com.anatero.kmp.connectivity

/**
 * A request that failed before reaching the server: no network, a timeout, a host that doesn't resolve. The API
 * client throws it for every transport failure, so screens tell offline apart from an error by its type.
 */
public class OfflineException(cause: Throwable? = null) : Exception("The device couldn't reach the server", cause)
