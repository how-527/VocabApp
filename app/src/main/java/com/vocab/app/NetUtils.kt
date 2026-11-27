package com.vocab.app

import android.content.Context
import android.net.ConnectivityManager
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

object NetUtils {

    private val skippedPrefixes = listOf("rmnet", "ccmni", "dummy", "tun", "v4-", "lo")

    /** Returns this device's IPv4 addresses on local networks (Wi-Fi or hotspot). */
    fun localIpv4(context: Context): List<String> {
        val result = linkedSetOf<String>()

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                for (ni in Collections.list(interfaces)) {
                    if (!ni.isUp || ni.isLoopback) continue
                    val name = ni.name ?: ""
                    if (skippedPrefixes.any { name.startsWith(it) }) continue
                    for (addr in Collections.list(ni.inetAddresses)) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress
                            if (host != null) result.add(host)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // fall through to the fallback below
        }

        if (result.isEmpty()) {
            try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val network = cm.activeNetwork
                if (network != null) {
                    val props = cm.getLinkProperties(network)
                    if (props != null) {
                        for (la in props.linkAddresses) {
                            val addr = la.address
                            if (addr is Inet4Address) {
                                val host = addr.hostAddress
                                if (host != null) result.add(host)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        return result.toList()
    }
}
