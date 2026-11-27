package com.codex.remote.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.io.Closeable

class MeteredNetworkMonitor(
    context: Context,
    private val onMeteredChanged: (Boolean) -> Unit,
) : Closeable {
    private val connectivityManager =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            onMeteredChanged(!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
        }

        override fun onLost(network: Network) {
            onMeteredChanged(connectivityManager.isActiveNetworkMetered)
        }
    }

    init {
        onMeteredChanged(connectivityManager.isActiveNetworkMetered)
        connectivityManager.registerDefaultNetworkCallback(callback)
    }

    override fun close() {
        runCatching { connectivityManager.unregisterNetworkCallback(callback) }
    }
}
