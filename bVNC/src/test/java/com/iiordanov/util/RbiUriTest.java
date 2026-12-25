package com.iiordanov.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.net.Uri;

import com.iiordanov.bVNC.ConnectionBean;
import com.iiordanov.bVNC.Constants;
import com.iiordanov.bVNC.protocol.GettingConnectionSettingsException;
import com.undatech.remoteClientUi.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/** Parsing of rbi://open links and applying them to a connection. */
@RunWith(RobolectricTestRunner.class)
public class RbiUriTest {

    private static final String CA =
            "-----BEGIN CERTIFICATE-----\n" +
            "MIIBYjCCAQigAwIBAgIUWCISToO2DC6WGEbsBlKhSymsQ9swCgYIKoZIzj0EAwIw\n" +
            "FjEUMBIGA1UEAwwLcmJpIHRlc3QgQ0EwIBcNMjYxMjI0MTEzOTQyWhgPMjEyNjEx\n" +
            "MzAxMTM5NDJaMBYxFDASBgNVBAMMC3JiaSB0ZXN0IENBMFkwEwYHKoZIzj0CAQYI\n" +
            "KoZIzj0DAQcDQgAENsi6IZw2mgrxln8irC1y/Ra/B/pg3zQ9AGwfBuVOAZIx/c7Q\n" +
            "3oEb1XoVDjl6sqgshNtZHxJSRUWGEjpEhgdPgqMyMDAwHQYDVR0OBBYEFHoOPZkv\n" +
            "H4sEJjyfYkbk3x5sZajJMA8GA1UdEwEB/wQFMAMBAf8wCgYIKoZIzj0EAwIDSAAw\n" +
            "RQIhAOinUK8BK8jYhNr3sBfOu7Hd8w7LQYuOvTRxWfu/xBZpAiAtPjN2GC7Tg5xw\n" +
            "X6PMBSkj3x549EYrreqYonimpT+VLA==\n" +
            "-----END CERTIFICATE-----\n";

    private static Uri link(String... namesAndValues) {
        Uri.Builder builder = new Uri.Builder().scheme("rbi").authority("open");
        for (int i = 0; i < namesAndValues.length; i += 2) {
            builder.appendQueryParameter(namesAndValues[i], namesAndValues[i + 1]);
        }
        return Uri.parse(builder.build().toString());
    }

    private static void assertRejected(int messageId, Uri uri) {
        GettingConnectionSettingsException e =
                assertThrows(GettingConnectionSettingsException.class, () -> RbiUri.parse(uri));
        assertEquals(messageId, e.getErrorStringId());
    }

    private static ConnectionBean newConnection() {
        return new ConnectionBean(RuntimeEnvironment.getApplication());
    }

    @Test
    public void spiceLinkFillsTheConnection() throws Exception {
        ConnectionBean connection = newConnection();
        RbiUri.parse(link("type", "spice", "server", "vm.example", "tls-port", "5901",
                "password", "p+a&s=s %", "ca", CA, "cert-subject", "O=Org,CN=vm",
                "title", "Моя машина")).applyTo(connection);

        assertEquals(Constants.CONN_TYPE_PLAIN, connection.getConnectionType());
        assertEquals("vm.example", connection.getAddress());
        assertEquals(-1, connection.getPort());
        assertEquals(5901, connection.getTlsPort());
        assertEquals("p+a&s=s %", connection.getPassword());
        assertTrue(connection.getKeepPassword());
        assertEquals(CA, connection.getCaCert());
        assertEquals("O=Org,CN=vm", connection.getCertSubject());
        assertEquals("Моя машина", connection.getNickname());
    }

    @Test
    public void sshLinkFillsTheTunnelAndKeepsItsPassword() throws Exception {
        ConnectionBean connection = newConnection();
        RbiUri.parse(link("type", "spice-ssh", "server", "127.0.0.1", "port", "5900",
                "ssh-server", "gw.example", "ssh-user", "me", "ssh-password", "secret")).applyTo(connection);

        assertEquals(Constants.CONN_TYPE_SSH, connection.getConnectionType());
        assertEquals("gw.example", connection.getSshServer());
        assertEquals(Constants.DEFAULT_SSH_PORT, connection.getSshPort());
        assertEquals("me", connection.getSshUser());
        assertEquals("secret", connection.getSshPassword());
        assertTrue(connection.getKeepSshPassword());
    }

    @Test
    public void parametersMissingFromTheLinkKeepTheirSavedValues() throws Exception {
        ConnectionBean connection = newConnection();
        connection.setPassword("saved");
        connection.setCaCert(CA);
        connection.setNickname("My name");
        connection.setEnableSound(true);
        RbiUri.parse(link("type", "spice", "server", "vm", "tls-port", "5901")).applyTo(connection);

        assertEquals("saved", connection.getPassword());
        assertEquals(CA, connection.getCaCert());
        assertEquals("My name", connection.getNickname());
        assertTrue(connection.getEnableSound());
    }

    @Test
    public void insecureFlagChangesOnlyWhenTheLinkMentionsIt() throws Exception {
        ConnectionBean connection = newConnection();
        assertFalse(connection.getTlsInsecure());
        RbiUri.parse(link("type", "spice", "server", "vm", "tls-port", "1", "insecure", "1")).applyTo(connection);
        assertTrue(connection.getTlsInsecure());
        RbiUri.parse(link("type", "spice", "server", "vm", "tls-port", "1")).applyTo(connection);
        assertTrue(connection.getTlsInsecure());
        RbiUri.parse(link("type", "spice", "server", "vm", "tls-port", "1", "insecure", "false")).applyTo(connection);
        assertFalse(connection.getTlsInsecure());
        assertRejected(R.string.error_rbi_uri_invalid_parameter,
                link("type", "spice", "server", "vm", "tls-port", "1", "insecure", "maybe"));
    }

    @Test
    public void caIsNormalizedWhateverHappenedToItsLineBreaks() throws Exception {
        String body = CA.trim();
        assertEquals(CA, RbiUri.normalizePem(body.replace("\n", "\r\n")));
        assertEquals(CA, RbiUri.normalizePem(body.replace("\n", "\\n")));
        assertEquals(CA, RbiUri.normalizePem(body.replace("\n", " ")));
        assertEquals(CA, RbiUri.normalizePem(body.replace("\n", "")));
        assertEquals(CA + CA, RbiUri.normalizePem(CA + CA));
    }

    @Test
    public void badLinksAreRejected() {
        int missing = R.string.error_rbi_uri_missing_parameter;
        int invalid = R.string.error_rbi_uri_invalid_parameter;
        assertRejected(R.string.error_rbi_uri_unsupported_action, Uri.parse("rbi://close?type=spice"));
        assertRejected(missing, link("server", "vm", "tls-port", "5901"));
        assertRejected(missing, link("type", "spice", "tls-port", "5901"));
        assertRejected(missing, link("type", "spice", "server", "vm"));
        assertRejected(missing, link("type", "spice-ssh", "server", "vm", "tls-port", "5901"));
        assertRejected(invalid, link("type", "vnc", "server", "vm", "tls-port", "5901"));
        assertRejected(invalid, link("type", "spice", "server", "vm:5900", "tls-port", "5901"));
        assertRejected(invalid, link("type", "spice", "server", "vm", "tls-port", "70000"));
        assertRejected(invalid, link("type", "spice", "server", "vm", "tls-port", "abc"));
        assertRejected(invalid, link("type", "spice", "server", "vm", "tls-port", "5901", "ca", "junk"));
    }

    @Test
    public void onlyRbiUrisAreRecognized() throws Exception {
        assertTrue(RbiUri.isRbiUri(Uri.parse("rbi://open?type=spice")));
        assertFalse(RbiUri.isRbiUri(Uri.parse("spice://host:5900")));
        assertFalse(RbiUri.isRbiUri(null));
        assertNull(RbiUri.parse(link("type", "spice", "server", "vm", "port", "5900")).ca);
    }
}
