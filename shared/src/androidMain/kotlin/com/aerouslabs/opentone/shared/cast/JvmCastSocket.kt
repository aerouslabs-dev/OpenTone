package com.aerouslabs.opentone.shared.cast

import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/**
 * JVM/Android socket implementation for CastV2 (TLS self-signed LAN receivers) and FCast (plain TCP).
 */
class JvmCastSocketOpener : CastSocketOpener {
    private val castSslFactory by lazy {
        // Chromecast LAN devices present device-local self-signed TLS certs on TCP/8009.
        val trustLocalCast = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustLocalCast), SecureRandom())
        }.socketFactory
    }

    override fun open(
        host: String,
        port: Int,
        tls: Boolean,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): CastSocket {
        val raw = Socket()
        raw.connect(InetSocketAddress(host, port), connectTimeoutMs)
        raw.soTimeout = readTimeoutMs
        val active: Socket = if (tls) {
            (castSslFactory.createSocket(raw, host, port, true) as SSLSocket).apply {
                soTimeout = readTimeoutMs
                startHandshake()
            }
        } else {
            raw
        }
        return JvmCastSocket(active)
    }

    private class JvmCastSocket(private val socket: Socket) : CastSocket {
        private val input: InputStream = socket.getInputStream()
        private val output: OutputStream = socket.getOutputStream()

        override fun read(count: Int): ByteArray {
            if (count <= 0) return ByteArray(0)
            val buffer = ByteArray(count)
            val read = input.read(buffer)
            return when {
                read <= 0 -> ByteArray(0)
                read == count -> buffer
                else -> buffer.copyOf(read)
            }
        }

        override fun write(bytes: ByteArray) {
            output.write(bytes)
            output.flush()
        }

        override fun close() {
            runCatching { socket.close() }
        }
    }
}
