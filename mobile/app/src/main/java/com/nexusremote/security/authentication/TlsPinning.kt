package com.nexusremote.security.authentication

import android.annotation.SuppressLint
import com.nexusremote.core.utils.Sha256Utils
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * Enforces SHA-256 certificate pinning against the desktop agent's self-signed TLS certificate.
 * Rejects any connection whose leaf certificate SHA-256 digest does not match [expectedFingerprintSha256].
 */
@SuppressLint("CustomX509TrustManager")
class PinnedFingerprintTrustManager(
    private val expectedFingerprintSha256: String,
) : X509TrustManager {

    private val normalizedExpected = Sha256Utils.normalizeFingerprint(expectedFingerprintSha256)

    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        throw CertificateException("Client authentication is not handled by server TrustManager.")
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        if (chain.isNullOrEmpty()) {
            throw CertificateException("Empty server certificate chain.")
        }
        if (normalizedExpected.length != 64) {
            throw CertificateException("Missing or invalid expected SHA-256 TLS fingerprint.")
        }
        val leaf = chain[0]
        val actualNormalized = Sha256Utils.normalizeFingerprint(Sha256Utils.sha256Hex(leaf.encoded))
        if (!constantTimeEquals(normalizedExpected, actualNormalized)) {
            throw CertificateException(
                "TLS certificate fingerprint mismatch! Expected $normalizedExpected but host presented $actualNormalized."
            )
        }
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}

/**
 * Used solely during initial un-pinned TOFU discovery (`GET /api/v1/discovery/info`)
 * to extract the server certificate SHA-256 fingerprint so the user can visually verify it
 * against the Windows desktop agent screen before pairing or storing.
 */
@SuppressLint("CustomX509TrustManager")
class FingerprintCapturingTrustManager : X509TrustManager {
    @Volatile
    var capturedSha256ColonHex: String? = null
        private set

    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val leaf = chain?.firstOrNull() ?: throw CertificateException("No certificate presented by host.")
        capturedSha256ColonHex = Sha256Utils.sha256ColonHex(leaf.encoded)
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

object TlsPinningFactory {
    fun createPinnedSsl(expectedFingerprint: String): Pair<SSLSocketFactory, X509TrustManager> {
        val trustManager = PinnedFingerprintTrustManager(expectedFingerprint)
        val sslContext = SSLContext.getInstance("TLSv1.3").apply {
            init(null, arrayOf(trustManager), null)
        }
        return sslContext.socketFactory to trustManager
    }

    fun createDiscoveryCaptureSsl(): Pair<SSLSocketFactory, FingerprintCapturingTrustManager> {
        val trustManager = FingerprintCapturingTrustManager()
        val sslContext = SSLContext.getInstance("TLSv1.3").apply {
            init(null, arrayOf(trustManager), null)
        }
        return sslContext.socketFactory to trustManager
    }

    /**
     * Hostname verification for pinned LAN IPs where the desktop certificate's SAN
     * matches its local IP/hostname at cert generation time; trust already hinges on
     * exact leaf SHA-256 pinning in [PinnedFingerprintTrustManager].
     */
    fun createFingerprintHostnameVerifier(expectedHost: String): HostnameVerifier {
        return HostnameVerifier { hostname, _ ->
            hostname.equals(expectedHost, ignoreCase = true) || hostname.equals("10.0.2.2")
        }
    }
}
