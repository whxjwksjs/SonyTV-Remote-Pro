package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object WakeOnLanSender {

    /**
     * Validates a MAC address formatted like AA:BB:CC:DD:EE:FF or AA-BB-CC-DD-EE-FF.
     */
    fun isValidMac(mac: String): Boolean {
        val cleaned = mac.trim().replace("-", ":").replace(".", ":")
        val regex = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")
        return regex.matches(cleaned)
    }

    /**
     * Broadcasts a Wake-on-LAN magic packet over UDP port 9 (and 7) to wake a Sony Bravia TV from deep standby.
     */
    suspend fun sendMagicPacket(
        macAddress: String,
        targetIp: String = "255.255.255.255"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = macAddress.trim().replace("-", ":").replace(".", ":")
            require(isValidMac(cleaned)) { "Invalid MAC address format (use AA:BB:CC:DD:EE:FF)" }

            val macBytes = cleaned.split(":").map { it.toInt(16).toByte() }.toByteArray()
            val packetBytes = ByteArray(6 + 16 * macBytes.size)
            for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
            for (i in 6 until packetBytes.size step macBytes.size) {
                System.arraycopy(macBytes, 0, packetBytes, i, macBytes.size)
            }

            // Broadcast to both global broadcast and derived /24 subnet broadcast
            val destinations = linkedSetOf("255.255.255.255")
            val octets = targetIp.split(".")
            if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
                destinations.add("${octets[0]}.${octets[1]}.${octets[2]}.255")
            }

            DatagramSocket().use { socket ->
                socket.broadcast = true
                for (dest in destinations) {
                    val address = InetAddress.getByName(dest)
                    for (port in listOf(9, 7)) {
                        val packet = DatagramPacket(packetBytes, packetBytes.size, address, port)
                        socket.send(packet)
                    }
                }
            }
            DebugLogStore.info("WOL", "Magic packet sent", "targets=${destinations.joinToString()} ports=9,7")
        }.onFailure { err ->
            DebugLogStore.error("WOL", "Magic packet failed", err.message ?: "unknown error")
        }
    }
}
