
package com.iman.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

internal data class VpnConnectionTestResult(
    val success: Boolean,
    val message: String
)

internal suspend fun testVpnConnection(
    context: Context
): VpnConnectionTestResult = withContext(Dispatchers.IO) {

    val manager = context.getSystemService(
        Context.CONNECTIVITY_SERVICE
    ) as ConnectivityManager

    var vpnNetwork: Network? = null

    // Wait up to 10 seconds for Android to activate the VPN network.
    for (attempt in 0 until 20) {
        val network = manager.activeNetwork
        val capabilities =
            if (network != null) {
                manager.getNetworkCapabilities(network)
            } else {
                null
            }

        if (
            network != null &&
            capabilities?.hasTransport(
                NetworkCapabilities.TRANSPORT_VPN
            ) == true
        ) {
            vpnNetwork = network
            break
        }

        delay(500)
    }

    if (vpnNetwork == null) {
        return@withContext VpnConnectionTestResult(
            false,
            "تونل VPN در اندروید فعال نشد."
        )
    }

    val endpoints = listOf(
        "https://www.google.com/generate_204",
        "https://connectivitycheck.gstatic.com/generate_204"
    )

    val errors = mutableListOf<String>()

    for (endpoint in endpoints) {
        var connection: HttpURLConnection? = null

        try {
            val startedAt = SystemClock.elapsedRealtime()

            // Explicitly send the test through the VPN network.
            connection = vpnNetwork.openConnection(
                URL(endpoint)
            ) as HttpURLConnection

            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.requestMethod = "GET"
            connection.useCaches = false
            connection.setRequestProperty(
                "Cache-Control",
                "no-cache"
            )
            connection.setRequestProperty(
                "Connection",
                "close"
            )

            val responseCode = connection.responseCode

            val elapsed =
                SystemClock.elapsedRealtime() - startedAt

            if (responseCode == 204) {
                return@withContext VpnConnectionTestResult(
                    true,
                    "اتصال VPN و Google موفق است — ${elapsed}ms"
                )
            }

            errors.add(
                "${URL(endpoint).host}: HTTP $responseCode"
            )

        } catch (e: Exception) {
            errors.add(
                "${URL(endpoint).host}: ${e.javaClass.simpleName}"
            )
        } finally {
            connection?.disconnect()
        }
    }

    VpnConnectionTestResult(
        false,
        "تونل فعال است، اما آزمایش اینترنت از داخل VPN ناموفق بود. " +
            errors.joinToString(" | ")
    )
}
