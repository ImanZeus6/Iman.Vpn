package com.iman.vpn.core

data class ProxyProfile(
    val id: String,
    val uri: String,
    val name: String,
    val protocol: String,
    val source: String = "Manual",
    val addedAt: Long = System.currentTimeMillis()
) {
    // Never expose credentials in UI, logs, or diagnostics.
    fun safeLabel(): String = name.ifBlank { "$protocol profile" }.take(64)
}

enum class EngineChoice { AUTO, XRAY, SING_BOX }
