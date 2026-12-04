
package com.iman.vpn.core

import io.nekohasekai.libbox.Libbox

object SingBoxConfigValidator {

    /**
     * Validates a sing-box JSON configuration
     * using the native libbox engine.
     *
     * Returns null when the configuration is valid.
     * Returns an error message when validation fails.
     */
    fun validate(config: String): String? {
        if (config.isBlank()) {
            return "کانفیگ خالی است."
        }

        return try {
            Libbox.checkConfig(config)
            null
        } catch (error: Exception) {
            error.message
                ?: "موتور sing-box کانفیگ را نپذیرفت."
        }
    }
}
