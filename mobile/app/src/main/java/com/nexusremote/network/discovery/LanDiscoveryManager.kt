package com.nexusremote.network.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.domain.models.DiscoveredHost
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LanDiscoveryManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Browses local Wi-Fi mDNS `_nexus-remote._tcp.` matching desktop `app/networking/lan_discovery.py`.
     */
    fun discoverHosts(): Flow<List<DiscoveredHost>> = callbackFlow {
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("nexus_mdns_lock")?.apply {
            setReferenceCounted(true)
            acquire()
        }

        val discoveredMap = linkedMapOf<String, DiscoveredHost>()

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_nexus-remote")) return
                @Suppress("DEPRECATION")
                nsdManager.resolveService(
                    serviceInfo,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit

                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val ip = resolved.host?.hostAddress ?: return
                            val attrs = resolved.attributes
                            fun attr(key: String): String =
                                attrs[key]?.let { String(it, StandardCharsets.UTF_8) }.orEmpty()

                            val host = DiscoveredHost(
                                hostname = attr("hostname").ifBlank { resolved.serviceName },
                                hostIp = ip,
                                port = resolved.port,
                                tlsFingerprintSha256 = attr("tls_fingerprint"),
                                protocolVersion = attr("protocol").ifBlank { ProtocolConstants.PROTOCOL_VERSION },
                                agentVersion = attr("version").ifBlank { "1.0.0" },
                            )
                            synchronized(discoveredMap) {
                                discoveredMap["${host.hostIp}:${host.port}"] = host
                                trySend(discoveredMap.values.toList())
                            }
                        }
                    },
                )
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(discoveredMap) {
                    discoveredMap.entries.removeIf { it.value.hostname == serviceInfo.serviceName }
                    trySend(discoveredMap.values.toList())
                }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                trySend(emptyList())
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }

        trySend(emptyList())
        nsdManager.discoverServices(
            ProtocolConstants.MDNS_SERVICE_TYPE,
            NsdManager.PROTOCOL_DNS_SD,
            discoveryListener,
        )

        awaitClose {
            runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }
}
