package com.lollifin.app.data.network

import android.content.Context
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.File
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Cliente de red centralizado HTTP/2 con pool de conexiones compartido, alta concurrencia
 * por host y DNS optimizado (IPv4 prioritario + caché temporal) para acelerar tanto
 * servidores locales como remotos (p. ej. Tailscale *.ts.net).
 */
object AppNetworkClient {

    private const val DNS_CACHE_TTL_MS = 60_000L

    private data class CachedDnsEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long
    )

    private val dnsCache = ConcurrentHashMap<String, CachedDnsEntry>()

    val fastDns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val now = System.currentTimeMillis()
            val cached = dnsCache[hostname]
            if (cached != null && now < cached.expiresAtMs && cached.addresses.isNotEmpty()) {
                return cached.addresses
            }
            val resolved = Dns.SYSTEM.lookup(hostname)
            // Priorizar IPv4 evitando bloqueos de Happy-Eyeballs IPv6 en redes LAN/TV/Tailscale,
            // conservando IPv6 como respaldo automático si un host solo tiene AAAA.
            val prioritized = resolved.sortedBy { addr -> if (addr is Inet4Address) 0 else 1 }
            if (prioritized.isNotEmpty()) {
                dnsCache[hostname] = CachedDnsEntry(prioritized, now + DNS_CACHE_TTL_MS)
            }
            return prioritized
        }
    }

    private val sharedConnectionPool = ConnectionPool(16, 5, TimeUnit.MINUTES)

    private val sharedDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 24
    }

    @Volatile
    private var appCacheDir: File? = null

    fun init(context: Context) {
        if (appCacheDir == null) {
            appCacheDir = context.applicationContext.cacheDir
        }
    }

    val apiOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .dispatcher(sharedDispatcher)
            .dns(fastDns)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val imageOkHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 24
                }
            )
            .dns(fastDns)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)

        appCacheDir?.let { dir ->
            builder.cache(Cache(File(dir, "http_image_cache"), 24L * 1024L * 1024L))
        }
        builder.build()
    }

    val streamOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .dns(fastDns)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }
}
