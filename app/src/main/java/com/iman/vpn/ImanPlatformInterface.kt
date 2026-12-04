
package com.iman.vpn

import android.net.VpnService
import android.os.ParcelFileDescriptor
import io.nekohasekai.libbox.*

class ImanPlatformInterface(
    private val vpnService: VpnService
) : PlatformInterface {

    var tunDescriptor: ParcelFileDescriptor? = null

    override fun usePlatformAutoDetectInterfaceControl(): Boolean = true

    override fun autoDetectInterfaceControl(fd: Int) {
        vpnService.protect(fd)
    }

    override fun openTun(options: TunOptions): Int {
        val builder = vpnService.Builder()
            .setSession("IMAN VPN")
            .setMtu(options.mtu)

        val ipv4 = options.inet4Address
        val ipv6 = options.inet6Address

        var hasIPv4 = false
        var hasIPv6 = false

        while (ipv4.hasNext()) {
            val address = ipv4.next()
            builder.addAddress(address.address(), address.prefix())
            hasIPv4 = true
        }

        while (ipv6.hasNext()) {
            val address = ipv6.next()
            builder.addAddress(address.address(), address.prefix())
            hasIPv6 = true
        }

        if (options.autoRoute) {
            if (options.dnsMode.value != Libbox.DNSModeDisabled) {
                val dns = options.dnsServerAddress
                while (dns.hasNext()) {
                    builder.addDnsServer(dns.next())
                }
            }

            if (hasIPv4) {
                builder.addRoute("0.0.0.0", 0)
            }

            if (hasIPv6) {
                builder.addRoute("::", 0)
            }
        }

        val include = options.includePackage
        while (include.hasNext()) {
            builder.addAllowedApplication(include.next())
        }

        val exclude = options.excludePackage
        while (exclude.hasNext()) {
            builder.addDisallowedApplication(exclude.next())
        }

        val descriptor = builder.establish()
            ?: error("Android VPN permission is missing")

        tunDescriptor?.close()
        tunDescriptor = descriptor

        return descriptor.fd
    }

    override fun findConnectionOwner(
        ipProtocol: Int,
        sourceAddress: String,
        sourcePort: Int,
        destinationAddress: String,
        destinationPort: Int
    ): ConnectionOwner {
        return Libbox.findConnectionOwner(
            ipProtocol,
            sourceAddress,
            sourcePort,
            destinationAddress,
            destinationPort
        )
    }

    override fun startDefaultInterfaceMonitor(
        listener: InterfaceUpdateListener
    ) {}

    override fun closeDefaultInterfaceMonitor(
        listener: InterfaceUpdateListener
    ) {}

    override fun getInterfaces(): NetworkInterfaceIterator {
        return object : NetworkInterfaceIterator {
            override fun hasNext(): Boolean = false
            override fun next(): io.nekohasekai.libbox.NetworkInterface {
                throw NoSuchElementException()
            }
        }
    }

    override fun underNetworkExtension(): Boolean = false

    override fun includeAllNetworks(): Boolean = false

    override fun clearDNSCache() {}

    override fun readWIFIState(): WIFIState? = null

    override fun localDNSTransport(): LocalDNSTransport? = null

    override fun startNeighborMonitor(listener: NeighborUpdateListener?) {}

    override fun closeNeighborMonitor(listener: NeighborUpdateListener?) {}

    override fun usePlatformShell(): Boolean = false

    override fun checkPlatformShell() {
        error("Platform shell is not supported")
    }

    override fun openShellSession(
        user: PlatformUser?,
        command: String?,
        environ: StringIterator?,
        term: String?,
        rows: Int,
        cols: Int
    ): ShellSession {
        error("Platform shell is not supported")
    }

    override fun readSystemSSHHostKey(): String {
        error("SSH is not supported")
    }

    override fun lookupSFTPServer(): String {
        error("SFTP is not supported")
    }

    override fun tailscaleHostname(): String = "iman-android"

    override fun usePlatformBridge(): Boolean = false

    override fun createBridge(options: BridgeOptions?): BridgeSession {
        error("Bridge is not supported")
    }

    override fun usePlatformAutoRedirect(): Boolean = false

    override fun createAutoRedirect(
        options: ByteArray?,
        handler: AutoRedirectHandler?
    ): AutoRedirectSession {
        error("Auto redirect is not supported")
    }

    override fun lookupUser(username: String?): PlatformUser {
        return PlatformUser().apply {
            this.username = username ?: "android"
            uid = 0
            gid = 0
            homeDir = vpnService.filesDir.absolutePath
        }
    }

    override fun registerMyInterface(name: String?) {}
}
