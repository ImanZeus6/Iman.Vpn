
package com.iman.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.util.Log
import io.nekohasekai.libbox.CommandServer
import io.nekohasekai.libbox.CommandServerHandler
import io.nekohasekai.libbox.Libbox
import io.nekohasekai.libbox.Notification as LibboxNotification
import io.nekohasekai.libbox.OverrideOptions
import io.nekohasekai.libbox.SetupOptions
import io.nekohasekai.libbox.SystemProxyStatus
import java.io.File

class ImanVpnService : VpnService(), CommandServerHandler {

    companion object {
        const val ACTION_START = "com.iman.vpn.START"
        const val ACTION_STOP = "com.iman.vpn.STOP"
        const val EXTRA_CONFIG = "com.iman.vpn.CONFIG"

        private const val TAG = "ImanVpnService"
        private const val CHANNEL_ID = "iman_vpn_connection"
        private const val NOTIFICATION_ID = 1001

        @Volatile
        private var libboxInitialized = false
    }

    private var commandServer: CommandServer? = null
    private var platformInterface: ImanPlatformInterface? = null
    private var currentConfig: String? = null

    override fun onBind(intent: Intent?): IBinder? {
        return super.onBind(intent)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_STOP -> {
                stopEngine()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val config = intent.getStringExtra(EXTRA_CONFIG)

                if (config.isNullOrBlank()) {
                    Log.e(TAG, "VPN config is empty")
                    stopSelf()
                    return START_NOT_STICKY
                }

                try {
                    startForegroundNotification()
                    startEngine(config)
                } catch (e: Exception) {
                    Log.e(TAG, "VPN startup failed", e)
                    stopEngine()
                    stopSelf()
                }
            }

            else -> {
                Log.w(TAG, "Unknown service action")
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {
        val manager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "IMAN VPN Connection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "IMAN VPN connection status"
                setShowBadge(false)
            }

            manager.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setContentTitle("IMAN VPN")
            .setContentText("Starting secure connection...")
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @Synchronized
    private fun startEngine(config: String) {

        check(commandServer == null) {
            "VPN engine is already running"
        }

        currentConfig = config

        initializeLibbox()

        val platform = ImanPlatformInterface(this)
        platformInterface = platform

        val server = CommandServer(this, platform)
        commandServer = server

        try {
            server.start()

            server.startOrReloadService(
                config,
                OverrideOptions()
            )

            Log.i(TAG, "sing-box service started")

        } catch (e: Exception) {
            Log.e(TAG, "sing-box failed to start", e)

            runCatching {
                server.closeService()
            }

            runCatching {
                server.close()
            }

            commandServer = null
            platform.tunDescriptor?.close()
            platformInterface = null
            currentConfig = null

            throw e
        }
    }

    private fun initializeLibbox() {
        if (libboxInitialized) return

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
        libboxInitialized = true

        Log.i(TAG, "libbox initialized")
    }

    @Synchronized
    private fun stopEngine() {

        Log.i(TAG, "Stopping VPN engine")

        val server = commandServer
        commandServer = null

        if (server != null) {
            runCatching {
                server.closeService()
            }.onFailure {
                Log.e(TAG, "closeService failed", it)
            }

            runCatching {
                server.close()
            }.onFailure {
                Log.e(TAG, "CommandServer close failed", it)
            }
        }

        platformInterface?.tunDescriptor?.let { descriptor ->
            runCatching {
                descriptor.close()
            }
        }

        platformInterface = null
        currentConfig = null

        stopForeground(STOP_FOREGROUND_REMOVE)

        Log.i(TAG, "VPN engine stopped")
    }

    override fun serviceStop() {
        Log.i(TAG, "sing-box requested service stop")
        stopEngine()
        stopSelf()
    }

    override fun serviceReload() {
        val config = currentConfig

        if (config.isNullOrBlank()) {
            Log.e(TAG, "Cannot reload: config is empty")
            stopSelf()
            return
        }

        try {
            commandServer?.startOrReloadService(
                config,
                OverrideOptions()
            )

            Log.i(TAG, "VPN service reloaded")

        } catch (e: Exception) {
            Log.e(TAG, "VPN reload failed", e)
            stopEngine()
            stopSelf()
        }
    }

    override fun getSystemProxyStatus(): SystemProxyStatus? {
        return null
    }

    override fun setSystemProxyEnabled(isEnabled: Boolean) {
        Log.i(TAG, "System proxy request: $isEnabled")
    }

    override fun triggerNativeCrash() {
        Log.e(TAG, "Native crash trigger requested")
    }

    override fun writeDebugMessage(message: String?) {
        Log.d(TAG, message ?: "sing-box debug message")
    }

    override fun connectSSHAgent(): Int {
        return -1
    }

    override fun onDestroy() {
        stopEngine()
        Log.i(TAG, "VPN service destroyed")
        super.onDestroy()
    }
}
