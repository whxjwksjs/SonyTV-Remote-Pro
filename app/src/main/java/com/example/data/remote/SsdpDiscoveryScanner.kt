package com.example.data.remote

import android.content.Context
import android.net.wifi.WifiManager
import com.example.data.model.DiscoveredTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI

/**
 * Discovers Sony Bravia TVs on the local Wi-Fi network using SSDP (UPnP M-SEARCH multicast).
 */
class SsdpDiscoveryScanner(private val context: Context) {

    suspend fun scanForSonyTvs(timeoutMs: Int = 3500): List<DiscoveredTv> =
        withContext(Dispatchers.IO) {
            DebugLogStore.info("SSDP", "Starting Wi-Fi multicast scan", "timeout=${timeoutMs}ms")
            val discovered = linkedMapOf<String, DiscoveredTv>()
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = wifiManager?.createMulticastLock("deck_remote_ssdp")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }

            try {
                val searchTargets = listOf(
                    "urn:schemas-sony-com:service:ScalarWebAPI:1",
                    "urn:schemas-sony-com:service:IRCC:1",
                    "urn:schemas-upnp-org:device:MediaRenderer:1"
                )
                val group = InetAddress.getByName("239.255.255.250")

                DatagramSocket().use { socket ->
                    socket.soTimeout = 700
                    for (st in searchTargets) {
                        val msg = buildString {
                            append("M-SEARCH * HTTP/1.1\r\n")
                            append("HOST: 239.255.255.250:1900\r\n")
                            append("MAN: \"ssdp:discover\"\r\n")
                            append("MX: 2\r\n")
                            append("ST: $st\r\n\r\n")
                        }
                        val bytes = msg.toByteArray(Charsets.UTF_8)
                        val packet = DatagramPacket(bytes, bytes.size, group, 1900)
                        runCatching { socket.send(packet) }
                    }

                    val buffer = ByteArray(4096)
                    val deadline = System.currentTimeMillis() + timeoutMs
                    while (System.currentTimeMillis() < deadline) {
                        try {
                            val response = DatagramPacket(buffer, buffer.size)
                            socket.receive(response)
                            val text = String(response.data, 0, response.length, Charsets.UTF_8)
                            val lower = text.lowercase()
                            val looksSony = lower.contains("sony") ||
                                lower.contains("bravia") ||
                                lower.contains("scalarwebapi") ||
                                lower.contains("ircc")
                            if (looksSony) {
                                val location = extractHeader(text, "LOCATION")
                                val hostIp = location?.let { runCatching { URI(it).host }.getOrNull() }
                                    ?: response.address.hostAddress.orEmpty()
                                val port = location?.let {
                                    runCatching { URI(it).port }.getOrNull()?.takeIf { p -> p > 0 }
                                } ?: 80
                                val serverHeader = extractHeader(text, "SERVER").orEmpty()
                                if (hostIp.isNotBlank() && !discovered.containsKey(hostIp)) {
                                    val friendly = when {
                                        serverHeader.contains("BRAVIA", true) -> "Sony BRAVIA ($hostIp)"
                                        else -> "Sony TV ($hostIp)"
                                    }
                                    discovered[hostIp] = DiscoveredTv(
                                        ipAddress = hostIp,
                                        friendlyName = friendly,
                                        modelName = serverHeader.ifBlank { "Sony Bravia TV" }.take(40),
                                        port = port,
                                        locationUrl = location.orEmpty()
                                    )
                                    DebugLogStore.info("SSDP", "Discovered $friendly", "port=$port")
                                }
                            }
                        } catch (_: SocketTimeoutException) {
                            // Continue loop until deadline
                        } catch (e: Exception) {
                            DebugLogStore.error("SSDP", "Socket receive error", e.message ?: e.javaClass.simpleName)
                            break
                        }
                    }
                }
            } finally {
                runCatching { multicastLock?.release() }
            }

            DebugLogStore.info("SSDP", "Scan finished", "found=${discovered.size}")
            discovered.values.toList()
        }

    private fun extractHeader(response: String, headerName: String): String? {
        val target = "${headerName.lowercase()}:"
        return response.lineSequence()
            .firstOrNull { it.trim().lowercase().startsWith(target) }
            ?.substringAfter(':')
            ?.trim()
    }
}
