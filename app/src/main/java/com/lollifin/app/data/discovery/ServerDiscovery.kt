package com.lollifin.app.data.discovery

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

@Serializable
data class DiscoveredServer(
    @SerialName("Address") val address: String,
    @SerialName("Id") val id: String? = null,
    @SerialName("Name") val name: String = "Jellyfin Server",
    @SerialName("EndpointAddress") val endpointAddress: String? = null
)

class ServerDiscovery {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun discoverServersFlow(timeoutMs: Int = 4000): Flow<List<DiscoveredServer>> = channelFlow {
        val servers = mutableMapOf<String, DiscoveredServer>()
        send(emptyList())

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            socket.broadcast = true
            socket.soTimeout = 500

            val query = "who is JellyfinServer?".toByteArray(Charsets.UTF_8)
            val broadcastAddr = InetAddress.getByName("255.255.255.255")
            val sendPacket = DatagramPacket(query, query.size, broadcastAddr, 7359)
            socket.send(sendPacket)

            val buffer = ByteArray(2048)
            val receivePacket = DatagramPacket(buffer, buffer.size)

            val startTime = System.currentTimeMillis()
            while (isActive && (System.currentTimeMillis() - startTime < timeoutMs)) {
                try {
                    socket.receive(receivePacket)
                    val text = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                    val server = json.decodeFromString<DiscoveredServer>(text)
                    val resolvedAddress = if (server.address.isNotBlank()) {
                        server.address
                    } else {
                        "http://${receivePacket.address.hostAddress}:8096"
                    }
                    val finalServer = server.copy(address = resolvedAddress)
                    servers[finalServer.address] = finalServer
                    send(servers.values.toList())
                } catch (_: SocketTimeoutException) {
                    // Continuar hasta agotar timeoutMs
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }

        send(servers.values.toList())
    }.flowOn(Dispatchers.IO)
}
