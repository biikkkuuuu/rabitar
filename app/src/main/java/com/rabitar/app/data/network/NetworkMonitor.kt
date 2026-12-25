package com.rabitar.app.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

interface ConnectivityObserver {
    val isOnline: StateFlow<Boolean>
    fun refresh(): Boolean
}

class NetworkMonitor(context: Context) : ConnectivityObserver {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(computeIsOnline())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val isRegistered = AtomicBoolean(false)

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            refresh()
        }

        override fun onLost(network: Network) {
            refresh()
        }

        override fun onUnavailable() {
            refresh()
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, networkCallback)
            isRegistered.set(true)
        }
    }

    override fun refresh(): Boolean {
        val online = computeIsOnline()
        _isOnline.value = online
        return online
    }

    fun unregister() {
        if (isRegistered.compareAndSet(true, false)) {
            runCatching {
                connectivityManager.unregisterNetworkCallback(networkCallback)
            }
        }
    }

    private fun computeIsOnline(): Boolean = runCatching {
        val activeNetwork = connectivityManager.activeNetwork ?: return@runCatching false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
            ?: return@runCatching false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)
}
