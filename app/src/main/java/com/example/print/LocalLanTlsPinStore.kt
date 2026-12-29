package com.example.print

import android.content.Context
import com.example.util.AppLogger
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Provides TLS 1.2/1.3 encrypted sockets for local-LAN printers (IPPS) and scanners (eSCL AirScan)
 * using Trust-On-First-Use (TOFU) SHA-256 certificate pinning for private LAN devices while
 * enforcing standard system CA trust for any non-LAN host.
 */
object LocalLanTlsPinStore {

    private const val TAG = "LocalLanTlsPinStore"
    private const val PREFS_NAME = "pageweaver_lan_tls_pins"
    private const val KEY_PREFIX = "sha256_"

    fun isPrivateLocalNetworkAddress(host: String): Boolean {
        val clean = host.trim().lowercase()
        if (clean.endsWith(".local") || clean.startsWith("192.168.") || clean.startsWith("10.")) {
            return true
        }
        return try {
            val addr = InetAddress.getByName(clean)
            addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isLoopbackAddress
        } catch (_: Throwable) {
            false
        }
    }

    fun sha256Hex(cert: X509Certificate): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        return digest.joinToString(":") { b -> "%02X".format(b.toInt() and 0xFF) }
    }

    fun getPinnedFingerprint(context: Context, host: String): String? {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PREFIX + host.trim().lowercase(), null)
        }.onFailure { com.example.util.AppLogger.d("LocalLanTlsPinStore", "Operation failed", it) }.getOrNull()
    }

    fun savePinnedFingerprint(context: Context, host: String, fingerprint: String) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PREFIX + host.trim().lowercase(), fingerprint)
                .apply()
        }.onFailure { com.example.util.AppLogger.d("LocalLanTlsPinStore", "Operation failed", it) }
    }

    fun clearPinnedFingerprint(context: Context, host: String) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_PREFIX + host.trim().lowercase())
                .apply()
        }.onFailure { com.example.util.AppLogger.d("LocalLanTlsPinStore", "Operation failed", it) }
    }

    /**
     * Opens a TLS-encrypted [SSLSocket] to [host]:[port] enforcing modern TLS protocols (TLS 1.3 / 1.2)
     * and TOFU SHA-256 certificate pinning on private LAN printers/scanners.
     */
    fun createSecureSocket(
        context: Context,
        host: String,
        port: Int,
        connectTimeoutMs: Int = 8000,
        readTimeoutMs: Int = 60000
    ): SSLSocket {
        val appCtx = context.applicationContext
        val cleanHost = host.trim()
        val isLocal = isPrivateLocalNetworkAddress(cleanHost)

        val socketFactory = if (isLocal) {
            val tofuManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                    val leaf = chain?.firstOrNull()
                        ?: throw CertificateException("Printer presented no TLS certificate")
                    val fingerprint = sha256Hex(leaf)
                    val pinned = getPinnedFingerprint(appCtx, cleanHost)
                    if (pinned == null) {
                        savePinnedFingerprint(appCtx, cleanHost, fingerprint)
                        AppLogger.i(TAG, "Pinned local device TLS cert for $cleanHost ($fingerprint)")
                    } else if (!pinned.equals(fingerprint, ignoreCase = true)) {
                        // Allow benign printer self-signed cert renewal only if explicitly cleared;
                        // reject unexpected certificate swaps to protect LAN print/scan privacy.
                        throw CertificateException(
                            "TLS certificate changed for $cleanHost. Re-add or reset trust in Printers if firmware was updated."
                        )
                    }
                }

                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            SSLContext.getInstance("TLS").apply {
                init(null, arrayOf<TrustManager>(tofuManager), SecureRandom())
            }.socketFactory
        } else {
            SSLContext.getDefault().socketFactory
        }

        val raw = Socket()
        raw.connect(InetSocketAddress(cleanHost, port), connectTimeoutMs)
        raw.soTimeout = readTimeoutMs
        val sslSocket = socketFactory.createSocket(raw, cleanHost, port, true) as SSLSocket
        sslSocket.soTimeout = readTimeoutMs

        // Prefer TLS 1.3 and TLS 1.2 only (reject obsolete SSLv3 / TLS 1.0)
        val modernProtocols = sslSocket.supportedProtocols.filter {
            it == "TLSv1.3" || it == "TLSv1.2"
        }
        if (modernProtocols.isNotEmpty()) {
            sslSocket.enabledProtocols = modernProtocols.toTypedArray()
        }
        sslSocket.startHandshake()
        return sslSocket
    }
}
