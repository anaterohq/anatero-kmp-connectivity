package com.anatero.kmp.connectivity

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * The default network, counted as online once Android has validated that it reaches the internet. Without a
 * context (a unit test), it reports online and never changes.
 */
internal actual fun networkChanges(): Flow<Boolean> = callbackFlow {
    val manager = AppContext.application?.getSystemService(ConnectivityManager::class.java)
    if (manager == null) {
        trySend(true)
        awaitClose { }
        return@callbackFlow
    }
    trySend(manager.getNetworkCapabilities(manager.activeNetwork).validated())
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(capabilities.validated())
        }

        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}

private fun NetworkCapabilities?.validated() =
    this != null && hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

/**
 * Gets the application context when the app starts, the way libraries do without asking the app for it: Android
 * creates every content provider in the merged manifest before Application.onCreate.
 */
internal class AppContext : ContentProvider() {
    override fun onCreate(): Boolean {
        application = context?.applicationContext
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        @Volatile
        var application: Context? = null
            private set
    }
}
