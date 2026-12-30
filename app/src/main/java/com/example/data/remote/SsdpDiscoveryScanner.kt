package com.example.data.remote

import android.content.Context
import android.net.wifi.WifiManager
import com.example.data.model.DiscoveredTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Discovers real Sony Bravia TVs on Wi-Fi via SSDP (ScalarWebAPI / IRCC),
 * fetches the UPnP device description XML to extract the real model name,
 * friendly name, and Bravia IP Control API port (default 80).
 */
class SsdpDiscoveryScanner(private val context: Context) {

    private val xmlClient = OkHttpClient.Builder()
        .connectTimeout(1200, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .build()

    suspend fun scanForSonyTvs(timeoutMs: Int = 3500): List<DiscoveredTv> =
        withContext(Dispatchers.IO) {
            DebugLogStore.info("SSDP", "Starting Sony Bravia multicast scan", "timeout=${timeoutMs}ms")
            val candidates = linkedMapOf<String, Triple<String, String, String>>() // ip -> (location, server, usn)
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = wifiManager?.createMulticastLock("deck_remote_ssdp")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }

            try {
                // Only query Sony-specific control services so non-Sony DMR/Roku devices aren't mixed in.
                val searchTargets = listOf(
                    "urn:schemas-sony-com:service:ScalarWebAPI:1",
                    "urn:schemas-sony-com:service:IRCC:1"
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
                            val location = extractHeader(text, "LOCATION").orEmpty()
                            val serverHeader = extractHeader(text, "SERVER").orEmpty()
                            val stHeader = extractHeader(text, "ST").orEmpty()
                            val usnHeader = extractHeader(text, "USN").orEmpty()
                            val hostIp = location.takeIf { it.isNotBlank() }
                                ?.let { runCatching { URI(it).host }.getOrNull() }
                                ?: response.address.hostAddress.orEmpty()

                            val isSonyService = stHeader.contains("schemas-sony-com", true) ||
                                text.contains("ScalarWebAPI", true) ||
                                text.contains("schemas-sony-com", true)

                            if (hostIp.isNotBlank() && isSonyService) {
                                // Prefer ScalarWebAPI LOCATION if multiple responses arrive for same IP
                                val existing = candidates[hostIp]
                                if (existing == null || stHeader.contains("ScalarWebAPI", true)) {
                                    candidates[hostIp] = Triple(location, serverHeader, usnHeader)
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

            // Enrich every candidate by reading its UPnP description XML for true name, model, and API port.
            val results = mutableListOf<DiscoveredTv>()
            for ((ip, triple) in candidates) {
                val (location, server, usn) = triple
                val usnUdn = usn.substringBefore("::").trim()
                val info = fetchDeviceDescription(ip, location, server, usnUdn)
                if (info != null) {
                    results.add(info)
                    DebugLogStore.info(
                        "SSDP",
                        "Found ${info.friendlyName}",
                        "ip=${info.ipAddress} apiPort=${info.port} model=${info.modelName} udn=${info.udn.take(18)}"
                    )
                } else {
                    DebugLogStore.warn("SSDP", "Ignored non-Bravia device", "ip=$ip server=$server")
                }
            }

            DebugLogStore.info("SSDP", "Scan finished", "found=${results.size}")
            results
        }

    private fun fetchDeviceDescription(
        ip: String,
        locationUrl: String,
        serverHeader: String,
        usnFallback: String
    ): DiscoveredTv? {
        if (locationUrl.isBlank()) {
            return DiscoveredTv(
                ipAddress = ip,
                friendlyName = "Sony BRAVIA ($ip)",
                modelName = "Sony Bravia TV",
                port = 80,
                udn = usnFallback
            )
        }
        return runCatching {
            val req = Request.Builder().url(locationUrl).get().build()
            xmlClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val xml = res.body?.string().orEmpty()
                val friendlyName = extractXmlTag(xml, "friendlyName").orEmpty()
                val modelName = extractXmlTag(xml, "modelName").orEmpty()
                val manufacturer = extractXmlTag(xml, "manufacturer").orEmpty()
                val udn = extractXmlTag(xml, "UDN").orEmpty().ifBlank { usnFallback }
                val baseUrlTag = extractXmlTag(xml, "av:X_ScalarWebAPI_BaseURL")
                    ?: extractXmlTag(xml, "X_ScalarWebAPI_BaseURL")

                val hasSonyApi = baseUrlTag != null ||
                    xml.contains("ScalarWebAPI", ignoreCase = true) ||
                    manufacturer.contains("Sony", ignoreCase = true) ||
                    modelName.contains("BRAVIA", ignoreCase = true) ||
                    modelName.contains("XBR", ignoreCase = true) ||
                    modelName.contains("XR-", ignoreCase = true) ||
                    modelName.contains("KD-", ignoreCase = true) ||
                    modelName.contains("KDL-", ignoreCase = true)

                if (!hasSonyApi) {
                    return@use null
                }

                // Always derive API port from X_ScalarWebAPI_BaseURL when present (usually port 80),
                // NEVER from the UPnP XML LOCATION port (which is often 52323 or 8069).
                val apiPort = baseUrlTag?.let { raw ->
                    runCatching {
                        val uri = URI(raw.trim())
                        if (uri.port > 0) uri.port else 80
                    }.getOrNull()
                } ?: 80

                val displayName = friendlyName.ifBlank {
                    modelName.ifBlank { "Sony BRAVIA ($ip)" }
                }
                DiscoveredTv(
                    ipAddress = ip,
                    friendlyName = displayName,
                    modelName = modelName.ifBlank { serverHeader.ifBlank { "Sony Bravia TV" } }.take(40),
                    port = apiPort,
                    locationUrl = locationUrl,
                    udn = udn
                )
            }
        }.getOrNull() ?: DiscoveredTv(
            ipAddress = ip,
            friendlyName = "Sony BRAVIA ($ip)",
            modelName = "Sony Bravia TV",
            port = 80,
            locationUrl = locationUrl,
            udn = usnFallback
        )
    }

    private fun extractHeader(response: String, headerName: String): String? {
        val target = "${headerName.lowercase()}:"
        return response.lineSequence()
            .firstOrNull { it.trim().lowercase().startsWith(target) }
            ?.substringAfter(':')
            ?.trim()
    }

    private fun extractXmlTag(xml: String, tag: String): String? {
        val regex = Regex("<${Regex.escape(tag)}>([^<]+)</${Regex.escape(tag)}>", RegexOption.IGNORE_CASE)
        return regex.find(xml)?.groupValues?.getOrNull(1)?.trim()
    }
}
