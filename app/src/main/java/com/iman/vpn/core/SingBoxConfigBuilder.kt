
package com.iman.vpn.core

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder

object SingBoxConfigBuilder {

    fun build(profile: ProxyProfile): String {

        // Keep the profile name separate from the connection URI.
        val cleanUri = profile.uri.substringBefore('#').trim()
        val uri = URI(cleanUri)

        val scheme = uri.scheme?.lowercase()
            ?: error("Invalid profile scheme")

        require(scheme == "vless" || scheme == "trojan") {
            "فعلاً فقط VLESS و Trojan پشتیبانی می‌شوند."
        }

        val host = uri.host ?: error("آدرس سرور نامعتبر است")
        val port = uri.port.takeIf { it in 1..65535 }
            ?: error("پورت سرور نامعتبر است")

        val query = parseQuery(uri.rawQuery)

        val outbound = JSONObject().apply {
            put("type", scheme)
            put("tag", "proxy")
            put("server", host)
            put("server_port", port)

            if (scheme == "vless") {
                put(
                    "uuid",
                    uri.userInfo ?: error("UUID موجود نیست")
                )

                put("tls", buildTls(query))
                put("packet_encoding", "xudp")

                query["flow"]?.takeIf { it.isNotBlank() }
                    ?.let { put("flow", it) }

            } else {
                put(
                    "password",
                    uri.userInfo ?: error("Password موجود نیست")
                )

                put("tls", buildTls(query))
            }

            putTransport(this, query)
        }

        val config = JSONObject().apply {

            put("log", JSONObject().apply {
                put("level", "warn")
                put("timestamp", true)
            })

            put("dns", JSONObject().apply {
                put("servers", JSONArray().put(
                    JSONObject().apply {
                        put("type", "udp")
                        put("tag", "dns")
                        put("server", "1.1.1.1")
                    }
                ))
                put("final", "dns")
            })

            put("inbounds", JSONArray().put(
                JSONObject().apply {
                    put("type", "tun")
                    put("tag", "tun-in")
                    put("interface_name", "iman0")

                    put("address", JSONArray().apply {
                        put("172.19.0.1/30")
                        put("fdfe:dcba:9876::1/126")
                    })

                    put("mtu", 1400)
                    put("auto_route", true)
                    put("strict_route", true)
                    put("stack", "system")
                }
            ))

            put("outbounds", JSONArray().apply {
                put(outbound)

                put(JSONObject().apply {
                    put("type", "direct")
                    put("tag", "direct")
                })
            })

            put("route", JSONObject().apply {
                put("auto_detect_interface", true)
                put("final", "proxy")
            })
        }

        return config.toString(2)
    }

    private fun buildTls(
        query: Map<String, String>
    ): JSONObject {

        val security = query["security"]?.lowercase()
        val enabled = security == "tls" || security == "reality"

        return JSONObject().apply {

            put("enabled", enabled)

            if (!enabled) return@apply

            query["sni"]?.takeIf { it.isNotBlank() }
                ?.let { put("server_name", it) }

            put("insecure", query["allowInsecure"] == "1")

            // Reality requires uTLS.
            // Use Chrome as the default when fp is missing.
            if (security == "reality") {

                val fingerprint = query["fp"]
                    ?.takeIf { it.isNotBlank() }
                    ?: "chrome"

                put("utls", JSONObject().apply {
                    put("enabled", true)
                    put("fingerprint", fingerprint)
                })

                put("reality", JSONObject().apply {
                    put("enabled", true)

                    put(
                        "public_key",
                        query["pbk"]?.takeIf { it.isNotBlank() }
                            ?: error("Reality public key missing")
                    )

                    query["sid"]?.takeIf { it.isNotBlank() }
                        ?.let { put("short_id", it) }
                })

            } else {

                query["fp"]?.takeIf { it.isNotBlank() }
                    ?.let { fingerprint ->
                        put("utls", JSONObject().apply {
                            put("enabled", true)
                            put("fingerprint", fingerprint)
                        })
                    }
            }
        }
    }

    private fun putTransport(
        outbound: JSONObject,
        query: Map<String, String>
    ) {

        val transport = query["type"]?.lowercase()
            ?.trim()

        when (transport) {

            null, "", "tcp" -> Unit

            "ws" -> {
                outbound.put("transport", JSONObject().apply {
                    put("type", "ws")

                    query["path"]?.let {
                        put("path", it)
                    }

                    query["host"]?.let { host ->
                        put(
                            "headers",
                            JSONObject().put("Host", host)
                        )
                    }
                })
            }

            "grpc" -> {
                outbound.put("transport", JSONObject().apply {
                    put("type", "grpc")

                    query["servicename"]?.let {
                        put("service_name", it)
                    }
                })
            }

            "http", "h2" -> {
                outbound.put("transport", JSONObject().apply {
                    put("type", "http")

                    query["path"]?.let {
                        put("path", it)
                    }

                    query["host"]?.takeIf { it.isNotBlank() }
                        ?.let { hosts ->
                            put(
                                "host",
                                JSONArray(
                                    hosts.split(",")
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() }
                                )
                            )
                        }
                })
            }

            "httpupgrade" -> {
                outbound.put("transport", JSONObject().apply {
                    put("type", "httpupgrade")

                    query["path"]?.let {
                        put("path", it)
                    }

                    query["host"]?.let {
                        put("host", it)
                    }
                })
            }

            "quic" -> {
                outbound.put("transport", JSONObject().apply {
                    put("type", "quic")
                })
            }

            else -> {
                error(
                    "Transport '$transport' هنوز در این نسخه پشتیبانی نمی‌شود."
                )
            }
        }
    }

    private fun parseQuery(
        rawQuery: String?
    ): Map<String, String> {

        if (rawQuery.isNullOrBlank()) {
            return emptyMap()
        }

        return rawQuery.split("&")
            .mapNotNull { item ->

                val parts = item.split("=", limit = 2)

                val key = decode(parts[0])
                    .lowercase()

                val value = decode(
                    parts.getOrElse(1) { "" }
                )

                key to value
            }
            .toMap()
    }

    private fun decode(value: String): String =
        URLDecoder.decode(value, "UTF-8")
}
