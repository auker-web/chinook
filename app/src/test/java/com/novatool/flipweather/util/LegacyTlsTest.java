package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

public class LegacyTlsTest {
    private static final String RES = "src/test/resources/legacytls/";

    private static X509Certificate load(String name) throws Exception {
        try (InputStream in = new FileInputStream(new File(RES + name))) {
            return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
    }

    private static X509Certificate[] chain(String prefix, int n) throws Exception {
        X509Certificate[] c = new X509Certificate[n];
        for (int i = 0; i < n; i++) c[i] = load(prefix + "_" + (i + 1) + ".crt");
        return c;
    }

    private static String sha256(X509Certificate c) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(c.getEncoded())) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    /** Trust manager holding only the bundled roots, standing in for a store without them. */
    private static X509TrustManager bundledOnly() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        ks.setCertificateEntry("x1", LegacyTls.parse(LegacyTls.ISRG_ROOT_X1));
        ks.setCertificateEntry("harica", LegacyTls.parse(LegacyTls.HARICA_ROOT_2015));
        TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        f.init(ks);
        for (TrustManager tm : f.getTrustManagers()) if (tm instanceof X509TrustManager) return (X509TrustManager) tm;
        throw new IllegalStateException();
    }

    /** Trust manager with no roots at all: rejects every chain. */
    private static X509TrustManager empty() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        f.init(ks);
        for (TrustManager tm : f.getTrustManagers()) if (tm instanceof X509TrustManager) return (X509TrustManager) tm;
        throw new IllegalStateException();
    }

    @Test public void redirectsResolveAndStayOnHttps() {
        assertTrue(LegacyTls.isRedirect(301));
        assertTrue(LegacyTls.isRedirect(302));
        assertFalse(LegacyTls.isRedirect(200));
        assertFalse(LegacyTls.isRedirect(404));
        assertEquals("https://b.example/y", LegacyTls.redirectTarget("https://a.example/x", "https://b.example/y"));
        assertEquals("https://a.example/dir/z", LegacyTls.redirectTarget("https://a.example/dir/x", "z"));
        assertEquals(null, LegacyTls.redirectTarget("https://a.example/x", "http://b.example/y"));
        assertEquals(null, LegacyTls.redirectTarget("https://a.example/x", null));
    }

    @Test public void onlyAndroid6And7NeedsExtraRoots() {
        assertTrue(LegacyTls.needed(23));
        assertTrue(LegacyTls.needed(24));
        assertFalse(LegacyTls.needed(25));
        assertFalse(LegacyTls.needed(29));
    }

    @Test public void bundledRootsAreTheOfficialOnes() throws Exception {
        X509Certificate x1 = LegacyTls.parse(LegacyTls.ISRG_ROOT_X1);
        assertEquals("96BCEC06264976F37460779ACF28C5A7CFE8A3C0AAE11A8FFCEE05C0BDDF08C6", sha256(x1));
        assertEquals(x1.getSubjectX500Principal(), x1.getIssuerX500Principal());
        X509Certificate h = LegacyTls.parse(LegacyTls.HARICA_ROOT_2015);
        assertEquals("A040929A02CE53B4ACF4F2FFC6981CE4496F755E6D45FE0B2A692BCD52523F36", sha256(h));
        assertEquals(h.getSubjectX500Principal(), h.getIssuerX500Principal());
    }

    @Test public void letsEncryptChainAcceptedThroughBundledRoot() throws Exception {
        // weather.gov chains to ISRG Root X1, which stock Android 6 does not have.
        new LegacyTls.CombinedTrustManager(empty(), bundledOnly())
                .checkServerTrusted(chain("nws", 3), "RSA");
    }

    @Test public void metNorwayChainAcceptedThroughBundledRoot() throws Exception {
        new LegacyTls.CombinedTrustManager(empty(), bundledOnly())
                .checkServerTrusted(chain("metno", 3), "RSA");
    }

    @Test public void chainTrustedBySystemStillAccepted() throws Exception {
        // The system trust manager accepts it, so the bundled one is never needed.
        new LegacyTls.CombinedTrustManager(bundledOnly(), empty())
                .checkServerTrusted(chain("nws", 3), "RSA");
        // github.com (ECDSA) chains to a Sectigo root cross-signed by USERTrust ECC.
        LegacyTls.combinedTrustManager().checkServerTrusted(chain("github", 3), "ECDHE_ECDSA");
    }

    @Test public void unknownRootIsRejected() throws Exception {
        try {
            new LegacyTls.CombinedTrustManager(empty(), bundledOnly())
                    .checkServerTrusted(new X509Certificate[] {load("selfsigned.crt")}, "RSA");
            fail("self-signed certificate must be rejected");
        } catch (CertificateException expected) {
        }
        try {
            // A Let's Encrypt chain without its root cannot be trusted by an empty store.
            new LegacyTls.CombinedTrustManager(empty(), empty())
                    .checkServerTrusted(chain("nws", 3), "RSA");
            fail("chain to an unknown root must be rejected");
        } catch (CertificateException expected) {
        }
    }
}
