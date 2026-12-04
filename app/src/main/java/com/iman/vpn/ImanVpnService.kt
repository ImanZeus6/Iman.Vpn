package com.iman.vpn

import android.content.Intent
import android.net.VpnService
import android.os.IBinder
import android.util.Log
import io.nekohasekai.libbox.Libbox
import io.nekohasekai.libbox.SetupOptions
import java.io.File

class ImanVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.iman.vpn.START"
        const val ACTION_STOP = "com.iman.vpn.STOP"
        private const val TAG = "ImanVpnService"
    }

    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                try {
                    setupLibbox()
                    Log.i(TAG, "libbox setup completed")
                } catch (e: Exception) {
                    Log.e(TAG, "libbox setup failed", e)
                    stopSelf()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun setupLibbox() {
        val workingDirectory: File =
            getExternalFilesDir(null) ?: filesDir

        filesDir.mkdirs()
        cacheDir.mkdirs()
        workingDirectory.mkdirs()

        val options = SetupOptions().apply {
            basePath = filesDir.absolutePath
            workingPath = workingDirectory.absolutePath
            tempPath = cacheDir.absolutePath
            fixAndroidStack = false
            logMaxLines = 1000
            debug = false
            crashReportSource = "IMAN VPN"
            appVersion = BuildConfig.VERSION_CODE.toString()
            appMarketingVersion = BuildConfig.VERSION_NAME
        }

        Libbox.setup(options)
    }

    override fun onDestroy() {
        Log.i(TAG, "VPN service destroyed")
        super.onDestroy()
    }
}
