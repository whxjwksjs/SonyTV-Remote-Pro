package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.SavedTvEntity
import com.example.data.model.DiagnosticFixType
import com.example.data.model.DiagnosticStatus
import com.example.data.model.DiagnosticStepResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

/**
 * Multi-step real auto-troubleshoot diagnostic pipeline for Sony Bravia Wi-Fi connectivity.
 */
class ConnectionTroubleshooter(
    private val context: Context,
    private val apiClient: BraviaApiClient
) {

    suspend fun runDiagnostics(
        tv: SavedTvEntity?,
        onProgress: (List<DiagnosticStepResult>) -> Unit
    ): List<DiagnosticStepResult> {
        DebugLogStore.info("DIAG", "Starting auto-troubleshoot", "tv=${tv?.name ?: "none"} ip=${tv?.ipAddress ?: "-"}")
        val steps = mutableListOf(
            DiagnosticStepResult("wifi", "Wi-Fi & Local Subnet"),
            DiagnosticStepResult("reach", "TV TCP Reachability"),
            DiagnosticStepResult("api", "Sony Bravia IP Control API"),
            DiagnosticStepResult("auth", "Pre-Shared Key (PSK) Auth"),
            DiagnosticStepResult("power", "TV Power & Standby State")
        )
        onProgress(steps.toList())

        // Step 1: Wi-Fi connection check
        steps[0] = steps[0].copy(status = DiagnosticStatus.RUNNING, detail = "Inspecting active network transport…")
        onProgress(steps.toList())
        val wifiCheck = checkWifiAndIp()
        steps[0] = wifiCheck
        onProgress(steps.toList())
        DebugLogStore.info("DIAG", "${wifiCheck.title}: ${wifiCheck.status}", wifiCheck.detail)
        if (wifiCheck.status == DiagnosticStatus.FAIL) {
            return steps.toList()
        }

        if (tv == null) {
            steps[1] = steps[1].copy(
                status = DiagnosticStatus.WARN,
                detail = "No Sony TV is selected yet.",
                recommendation = "Scan Wi-Fi or add a TV manually in the TVs tab.",
                fixActionLabel = "Scan Wi-Fi",
                fixActionType = DiagnosticFixType.RESCAN_SUBNET
            )
            onProgress(steps.toList())
            DebugLogStore.warn("DIAG", "Skipped TV checks", "no active TV selected")
            return steps.toList()
        }

        // Step 2: TCP reachability probe
        steps[1] = steps[1].copy(status = DiagnosticStatus.RUNNING, detail = "Probing ${tv.ipAddress}:${tv.port}…")
        onProgress(steps.toList())
        val tcpLatency = probeTcp(tv.ipAddress, tv.port)
        if (tcpLatency == null) {
            steps[1] = steps[1].copy(
                status = DiagnosticStatus.FAIL,
                detail = "Port ${tv.port} on ${tv.ipAddress} did not respond.",
                recommendation = "The TV may be in deep standby, powered off at the wall, or assigned a new IP by your router (DHCP).",
                fixActionLabel = if (tv.macAddress.isNotBlank()) "Wake TV (WoL)" else "Rescan Wi-Fi",
                fixActionType = if (tv.macAddress.isNotBlank()) DiagnosticFixType.SEND_WOL else DiagnosticFixType.RESCAN_SUBNET
            )
            steps[2] = steps[2].copy(status = DiagnosticStatus.PENDING, detail = "Skipped (TV unreachable)")
            steps[3] = steps[3].copy(status = DiagnosticStatus.PENDING, detail = "Skipped")
            steps[4] = steps[4].copy(status = DiagnosticStatus.PENDING, detail = "Skipped")
            onProgress(steps.toList())
            DebugLogStore.error("DIAG", "TCP reachability FAIL", "${tv.ipAddress}:${tv.port} timed out")
            return steps.toList()
        } else {
            val status = if (tcpLatency < 250) DiagnosticStatus.PASS else DiagnosticStatus.WARN
            steps[1] = steps[1].copy(
                status = status,
                detail = "Connected to ${tv.ipAddress}:${tv.port} in ${tcpLatency} ms",
                recommendation = if (status == DiagnosticStatus.WARN) "High Wi-Fi latency detected. Move closer to the router or switch TV to Ethernet." else ""
            )
            onProgress(steps.toList())
            DebugLogStore.info("DIAG", "TCP reachability ${status.name}", "${tcpLatency}ms")
        }

        // Step 3: Sony Bravia API Endpoint Check
        steps[2] = steps[2].copy(status = DiagnosticStatus.RUNNING, detail = "Querying /sony/system…")
        onProgress(steps.toList())
        val powerRes = apiClient.getPowerStatus(tv)
        when (powerRes) {
            is BraviaResult.Success -> {
                steps[2] = steps[2].copy(
                    status = DiagnosticStatus.PASS,
                    detail = "Bravia JSON-RPC endpoint responded in ${powerRes.latencyMs} ms"
                )
                steps[3] = steps[3].copy(
                    status = DiagnosticStatus.PASS,
                    detail = if (tv.psk.isNotBlank()) "Pre-Shared Key accepted." else "TV allowed unauthenticated access."
                )
                val isOn = powerRes.data
                steps[4] = if (isOn) {
                    steps[4].copy(
                        status = DiagnosticStatus.PASS,
                        detail = "TV is active and ready for remote commands."
                    )
                } else {
                    steps[4].copy(
                        status = DiagnosticStatus.WARN,
                        detail = "TV is currently in Standby mode.",
                        recommendation = "Use Power On or Wake-on-LAN to wake the display before launching apps.",
                        fixActionLabel = if (tv.macAddress.isNotBlank()) "Send Wake Packet" else null,
                        fixActionType = if (tv.macAddress.isNotBlank()) DiagnosticFixType.SEND_WOL else null
                    )
                }
            }
            is BraviaResult.AuthError -> {
                steps[2] = steps[2].copy(
                    status = DiagnosticStatus.PASS,
                    detail = "Sony Bravia API detected on port ${tv.port}."
                )
                steps[3] = steps[3].copy(
                    status = DiagnosticStatus.FAIL,
                    detail = powerRes.message,
                    recommendation = "On your Sony TV go to: Settings → Network & Internet → Home Network → IP Control → Authentication → Normal and Pre-Shared Key. Then enter the exact same PSK here.",
                    fixActionLabel = "Update PSK",
                    fixActionType = DiagnosticFixType.EDIT_PSK
                )
                steps[4] = steps[4].copy(status = DiagnosticStatus.PENDING, detail = "Blocked by PSK auth error")
            }
            is BraviaResult.ApiError -> {
                steps[2] = steps[2].copy(
                    status = DiagnosticStatus.WARN,
                    detail = "API returned error ${powerRes.code}: ${powerRes.message}",
                    recommendation = "Ensure Remote Start & IP Control are enabled in Sony TV Home Network settings."
                )
                steps[3] = steps[3].copy(status = DiagnosticStatus.WARN, detail = "Unable to verify PSK.")
            }
            is BraviaResult.NetworkError -> {
                steps[2] = steps[2].copy(
                    status = DiagnosticStatus.FAIL,
                    detail = powerRes.message,
                    recommendation = "Confirm this IP belongs to a Sony Bravia TV with IP Control enabled.",
                    fixActionLabel = "Rescan Wi-Fi",
                    fixActionType = DiagnosticFixType.RESCAN_SUBNET
                )
            }
        }
        onProgress(steps.toList())
        DebugLogStore.info("DIAG", "Auto-troubleshoot finished", steps.joinToString { "${it.id}=${it.status.name}" })
        return steps.toList()
    }

    private fun checkWifiAndIp(): DiagnosticStepResult {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(network)
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val localIp = findLocalIpv4()

        return when {
            !hasWifi && !hasEthernet -> DiagnosticStepResult(
                id = "wifi",
                title = "Wi-Fi & Local Subnet",
                status = DiagnosticStatus.FAIL,
                detail = "Phone is not connected to Wi-Fi.",
                recommendation = "Connect to the same Wi-Fi network as your Sony TV (mobile data cannot reach local LAN IPs).",
                fixActionLabel = "Open Wi-Fi Settings",
                fixActionType = DiagnosticFixType.OPEN_WIFI_SETTINGS
            )
            localIp == null -> DiagnosticStepResult(
                id = "wifi",
                title = "Wi-Fi & Local Subnet",
                status = DiagnosticStatus.WARN,
                detail = "Connected to Wi-Fi, could not read IPv4 address.",
                recommendation = "Verify router DHCP lease and try again."
            )
            else -> DiagnosticStepResult(
                id = "wifi",
                title = "Wi-Fi & Local Subnet",
                status = DiagnosticStatus.PASS,
                detail = "Active local IP: $localIp"
            )
        }
    }

    private suspend fun probeTcp(host: String, port: Int, timeoutMs: Int = 2000): Long? =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
                }
                System.currentTimeMillis() - start
            }.getOrNull()
        }

    private fun findLocalIpv4(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }
}
