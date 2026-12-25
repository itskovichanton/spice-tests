package com.iiordanov.bVNC.protocol

import android.annotation.SuppressLint
import android.os.Build
import android.util.Log
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlin.concurrent.thread

/**
 * Accepts plain connections on a loopback port and forwards each one to the server over TLS. It
 * covers what the prebuilt libspice cannot do: skip the verification of the server's certificate,
 * or verify it without being given the certificate's subject.
 *
 * @param host where to connect, which is the local end of the tunnel when there is one
 * @param verification how to verify the server, or null to accept any certificate
 * @param onTlsError called from a background thread when the server fails the verification
 */
class TlsProxy(
    private val host: String,
    private val port: Int,
    private val verification: Verification?,
    private val onTlsError: () -> Unit,
) : Closeable {
    /**
     * @param serverName the host name or IP address the certificate must be issued for
     * @param caPath PEM file with the only authorities to trust, or null to trust the system's ones
     */
    class Verification(val serverName: String, val caPath: String?)

    private val serverSocket = ServerSocket(0, BACKLOG, InetAddress.getByName("127.0.0.1"))
    private val sockets: MutableSet<Socket> = ConcurrentHashMap.newKeySet()

    @Volatile
    private var closed = false

    val localPort: Int
        get() = serverSocket.localPort

    init {
        if (verification == null) {
            Log.w(TAG, "Server certificate verification is disabled for this connection")
        }
        thread(name = "TlsProxy", isDaemon = true) { acceptConnections() }
    }

    private fun acceptConnections() {
        while (!closed) {
            val client = try {
                serverSocket.accept()
            } catch (e: IOException) {
                if (!closed) Log.e(TAG, "Could not accept a connection", e)
                return
            }
            thread(name = "TlsProxy-up", isDaemon = true) { forward(client) }
        }
    }

    private fun forward(client: Socket) {
        var server: Socket? = null
        try {
            track(client)
            val tcp = Socket()
            server = tcp
            track(tcp)
            tcp.connect(InetSocketAddress(host, port), TIMEOUT_MS)
            tcp.tcpNoDelay = true
            client.tcpNoDelay = true
            val tls = sslContext().socketFactory
                .createSocket(tcp, verification?.serverName ?: host, port, true) as SSLSocket
            server = tls
            track(tls)
            sockets.remove(tcp)
            tls.soTimeout = TIMEOUT_MS
            handshake(tls)
            tls.soTimeout = 0

            thread(name = "TlsProxy-down", isDaemon = true) { copyThenClose(tls, client) }
            copyThenClose(client, tls)
        } catch (e: Exception) {
            if (e !is IOException && e !is GeneralSecurityException) throw e
            if (!closed) {
                Log.e(TAG, "Could not connect to the server over TLS", e)
                // Reported before libspice sees its connection closed, which is a less specific error.
                if (verification != null && (e is SSLException || e is GeneralSecurityException)) onTlsError()
            }
            release(client)
            server?.let { release(it) }
        }
    }

    private fun handshake(tls: SSLSocket) {
        if (verification != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            tls.sslParameters = tls.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
        }
        tls.startHandshake()
        if (verification != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.N &&
            !HttpsURLConnection.getDefaultHostnameVerifier().verify(verification.serverName, tls.session)
        ) {
            throw SSLPeerUnverifiedException("The certificate is not for ${verification.serverName}")
        }
    }

    private fun copyThenClose(from: Socket, to: Socket) {
        try {
            from.getInputStream().copyTo(to.getOutputStream(), BUFFER_SIZE)
        } catch (e: IOException) {
            Log.d(TAG, "Connection ended: ${e.message}")
        } finally {
            release(from)
            release(to)
        }
    }

    private fun track(socket: Socket) {
        sockets.add(socket)
        if (closed) {
            release(socket)
            throw IOException("The proxy is closed")
        }
    }

    private fun release(socket: Socket) {
        sockets.remove(socket)
        try {
            socket.close()
        } catch (e: IOException) {
            Log.d(TAG, "Error closing a socket: ${e.message}")
        }
    }

    /** Closing a TLS socket may write to the network, so this does not run on the calling thread. */
    override fun close() {
        closed = true
        thread(name = "TlsProxy-close", isDaemon = true) {
            serverSocket.close()
            sockets.toList().forEach { release(it) }
        }
    }

    private fun sslContext(): SSLContext {
        val trustManagers = if (verification == null) trustAll() else trusting(verification.caPath)
        return SSLContext.getInstance("TLS").apply { init(null, trustManagers, SecureRandom()) }
    }

    private fun trusting(caPath: String?): Array<TrustManager> {
        val authorities = caPath?.let { path ->
            val certificates = File(path).inputStream().use {
                CertificateFactory.getInstance("X.509").generateCertificates(it)
            }
            if (certificates.isEmpty()) throw CertificateException("No certificate in the CA file")
            KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null, null)
                certificates.forEachIndexed { i, certificate -> setCertificateEntry("ca$i", certificate) }
            }
        }
        return TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(authorities) }.trustManagers
    }

    private fun trustAll(): Array<TrustManager> {
        val trustAll = @SuppressLint("CustomX509TrustManager")
        object : X509TrustManager {
            @SuppressLint("TrustAllX509TrustManager")
            override fun checkClientTrusted(chain: Array<X509Certificate>?, authType: String?) = Unit

            @SuppressLint("TrustAllX509TrustManager")
            override fun checkServerTrusted(chain: Array<X509Certificate>?, authType: String?) = Unit

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return arrayOf(trustAll)
    }

    companion object {
        private const val TAG = "TlsProxy"
        private const val BACKLOG = 16
        private const val TIMEOUT_MS = 15000
        private const val BUFFER_SIZE = 64 * 1024
    }
}
