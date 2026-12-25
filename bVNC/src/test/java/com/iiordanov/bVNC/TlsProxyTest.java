package com.iiordanov.bVNC;

import static org.junit.Assert.assertEquals;

import com.iiordanov.bVNC.protocol.TlsProxy;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.security.KeyStore;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;

import kotlin.Unit;

/** Which servers the proxy lets a connection through to. The test certificate is for "localhost". */
@RunWith(RobolectricTestRunner.class)
public class TlsProxyTest {
    private static final int REPLY = 42;

    private final AtomicInteger tlsErrors = new AtomicInteger();
    private SSLServerSocket server;

    @Before
    public void startServer() throws Exception {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        try (InputStream in = getClass().getResourceAsStream("/tls/server.p12")) {
            keys.load(in, "test".toCharArray());
        }
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keys, "test".toCharArray());
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(factory.getKeyManagers(), null, null);
        server = (SSLServerSocket) context.getServerSocketFactory()
                .createServerSocket(0, 5, InetAddress.getByName("127.0.0.1"));
        Thread thread = new Thread(() -> {
            while (!server.isClosed()) {
                try (Socket client = server.accept()) {
                    if (client.getInputStream().read() == 1) client.getOutputStream().write(REPLY);
                } catch (IOException e) {
                    // The client rejected the certificate, or the test is over.
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    @After
    public void stopServer() throws IOException {
        server.close();
    }

    /** Sends a byte through the proxy and returns the reply, or -1 if the connection was closed. */
    private int exchange(TlsProxy.Verification verification) throws IOException {
        try (TlsProxy proxy = new TlsProxy("127.0.0.1", server.getLocalPort(), verification, () -> {
            tlsErrors.incrementAndGet();
            return Unit.INSTANCE;
        }); Socket socket = new Socket("127.0.0.1", proxy.getLocalPort())) {
            socket.setSoTimeout(10000);
            try {
                socket.getOutputStream().write(1);
                return socket.getInputStream().read();
            } catch (java.net.SocketException e) {
                return -1;
            }
        }
    }

    private static String ca() throws Exception {
        return new File(TlsProxyTest.class.getResource("/tls/server.pem").toURI()).getPath();
    }

    @Test
    public void connectsWhenAuthorityAndNameMatch() throws Exception {
        assertEquals(REPLY, exchange(new TlsProxy.Verification("localhost", ca())));
        assertEquals(0, tlsErrors.get());
    }

    @Test
    public void rejectsCertificateForAnotherName() throws Exception {
        assertEquals(-1, exchange(new TlsProxy.Verification("other.example", ca())));
        assertEquals(1, tlsErrors.get());
    }

    @Test
    public void rejectsAuthorityTheSystemDoesNotTrust() throws Exception {
        assertEquals(-1, exchange(new TlsProxy.Verification("localhost", null)));
        assertEquals(1, tlsErrors.get());
    }

    @Test
    public void rejectsWhenCaFileHasNoCertificate() throws Exception {
        File empty = File.createTempFile("empty", ".pem");
        Files.write(empty.toPath(), new byte[0]);
        assertEquals(-1, exchange(new TlsProxy.Verification("localhost", empty.getPath())));
        assertEquals(1, tlsErrors.get());
    }

    @Test
    public void acceptsAnyCertificateWithoutVerification() throws Exception {
        assertEquals(REPLY, exchange(null));
        assertEquals(0, tlsErrors.get());
    }
}
