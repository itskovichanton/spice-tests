package com.iiordanov.util;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.iiordanov.bVNC.AbstractConnectionBean;
import com.iiordanov.bVNC.ConnectionBean;
import com.iiordanov.bVNC.Constants;
import com.iiordanov.bVNC.Database;
import com.iiordanov.bVNC.protocol.GettingConnectionSettingsException;
import com.undatech.remoteClientUi.R;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A parsed {@code rbi://open?...} link. Opening one saves the connection it describes and connects.
 * <p>
 * Parameters: type (spice | spice-ssh), server, tls-port and/or port, password, ca (PEM),
 * cert-subject, insecure (1 | 0: whether to skip certificate verification), title; and for spice-ssh: ssh-server, ssh-port, ssh-user, ssh-password.
 */
public class RbiUri {
    private static final String TAG = "RbiUri";

    public static final String SCHEME = "rbi";
    static final String HOST_OPEN = "open";

    static final String TYPE = "type";
    static final String TYPE_SPICE = "spice";
    static final String TYPE_SPICE_SSH = "spice-ssh";
    static final String SERVER = "server";
    static final String PORT = "port";
    static final String TLS_PORT = "tls-port";
    static final String PASSWORD = "password";
    static final String CA = "ca";
    static final String CERT_SUBJECT = "cert-subject";
    static final String INSECURE = "insecure";
    static final String TITLE = "title";
    static final String SSH_SERVER = "ssh-server";
    static final String SSH_PORT = "ssh-port";
    static final String SSH_USER = "ssh-user";
    static final String SSH_PASSWORD = "ssh-password";

    private static final int NO_PORT = -1;
    private static final Pattern PEM_CERTIFICATE = Pattern.compile(
            "-----BEGIN CERTIFICATE-----(.+?)-----END CERTIFICATE-----", Pattern.DOTALL);

    final int connectionType;
    final String server;
    final int port;
    final int tlsPort;
    final String sshServer;
    final int sshPort;
    // Optional values are null when the link does not specify them.
    @Nullable final String password;
    @Nullable final String ca;
    @Nullable final String certSubject;
    @Nullable final Boolean insecure;
    @Nullable final String title;
    @Nullable final String sshUser;
    @Nullable final String sshPassword;

    private RbiUri(Uri uri) throws GettingConnectionSettingsException {
        if (!HOST_OPEN.equals(uri.getHost())) {
            throw new GettingConnectionSettingsException(R.string.error_rbi_uri_unsupported_action);
        }
        connectionType = parseType(required(uri, TYPE));
        server = parseServer(uri, SERVER);
        port = parsePort(uri, PORT, NO_PORT);
        tlsPort = parsePort(uri, TLS_PORT, NO_PORT);
        if (port == NO_PORT && tlsPort == NO_PORT) {
            throw missing(TLS_PORT);
        }
        password = optional(uri, PASSWORD);
        String caParam = optional(uri, CA);
        ca = caParam == null ? null : normalizePem(caParam);
        certSubject = optional(uri, CERT_SUBJECT);
        insecure = parseFlag(uri, INSECURE);
        title = optional(uri, TITLE);

        boolean ssh = connectionType == Constants.CONN_TYPE_SSH;
        sshServer = ssh ? parseServer(uri, SSH_SERVER) : "";
        sshPort = ssh ? parsePort(uri, SSH_PORT, Constants.DEFAULT_SSH_PORT) : Constants.DEFAULT_SSH_PORT;
        sshUser = ssh ? optional(uri, SSH_USER) : null;
        sshPassword = ssh ? optional(uri, SSH_PASSWORD) : null;
    }

    public static boolean isRbiUri(@Nullable Uri uri) {
        return uri != null && uri.isHierarchical() && SCHEME.equals(uri.getScheme());
    }

    @NonNull
    static RbiUri parse(Uri uri) throws GettingConnectionSettingsException {
        return new RbiUri(uri);
    }

    /**
     * Saves the connection described by the link and returns it, ready to connect. Opening a link
     * for an endpoint that is already saved updates that entry instead of adding another one, and
     * leaves alone any setting the link does not mention.
     */
    public static ConnectionBean saveConnection(Uri uri, Context context) throws GettingConnectionSettingsException {
        RbiUri link = parse(uri);
        ConnectionBean connection = link.findSaved(context);
        Log.i(TAG, connection == null ? "Saving new connection" : "Updating saved connection");
        if (connection == null) {
            connection = ConnectionBean.newConnectionFromDefaultTemplate(context);
            connection.setNickname(link.server);
        }
        link.applyTo(connection);
        if (link.ca != null) {
            connection.setCaCertPath(writeCaFile(context, link.ca));
        }
        connection.saveAndWriteRecent(false, context);
        return connection;
    }

    void applyTo(ConnectionBean connection) {
        connection.setConnectionType(connectionType);
        connection.setAddress(server);
        connection.setPort(port);
        connection.setTlsPort(tlsPort);
        connection.setSshServer(sshServer);
        connection.setSshPort(sshPort);
        if (password != null) {
            connection.setPassword(password);
            connection.setKeepPassword(true);
        }
        if (ca != null) connection.setCaCert(ca);
        if (certSubject != null) connection.setCertSubject(certSubject);
        if (insecure != null) connection.setTlsInsecure(insecure);
        if (title != null) connection.setNickname(title);
        if (sshUser != null) connection.setSshUser(sshUser);
        if (sshPassword != null) {
            connection.setSshPassword(sshPassword);
            connection.setKeepSshPassword(true);
        }
    }

    /**
     * Finds the saved connection to the same endpoint. The SSH user is not part of the identity,
     * because the user may be prompted for it, which changes the saved entry.
     */
    @Nullable
    private ConnectionBean findSaved(Context context) {
        String selection = AbstractConnectionBean.GEN_FIELD_CONNECTIONTYPE + " = ? AND "
                + AbstractConnectionBean.GEN_FIELD_ADDRESS + " = ? AND "
                + AbstractConnectionBean.GEN_FIELD_PORT + " = ? AND "
                + AbstractConnectionBean.GEN_FIELD_TLSPORT + " = ? AND "
                + "NOT (" + AbstractConnectionBean.INVISIBLE_SELECTION + ")";
        String[] args = {String.valueOf(connectionType), server, String.valueOf(port), String.valueOf(tlsPort)};
        if (connectionType == Constants.CONN_TYPE_SSH) {
            selection += " AND " + AbstractConnectionBean.GEN_FIELD_SSHSERVER + " = ? AND "
                    + AbstractConnectionBean.GEN_FIELD_SSHPORT + " = ?";
            args = new String[]{args[0], args[1], args[2], args[3], sshServer, String.valueOf(sshPort)};
        }
        final String where = selection;
        final String[] whereArgs = args;
        return Database.withReadable(context, db -> {
            try (Cursor cursor = db.query(AbstractConnectionBean.GEN_TABLE_NAME, null, where, whereArgs,
                    null, null, AbstractConnectionBean.GEN_FIELD__ID, "1")) {
                if (!cursor.moveToFirst()) return null;
                ConnectionBean connection = new ConnectionBean(context);
                connection.Gen_populate(cursor, connection.Gen_columnIndices(cursor));
                return connection;
            }
        });
    }

    @Nullable
    private static Boolean parseFlag(Uri uri, String name) throws GettingConnectionSettingsException {
        String value = optional(uri, name);
        if (value == null) return null;
        switch (value.toLowerCase(Locale.US)) {
            case "1":
            case "true":
                return true;
            case "0":
            case "false":
                return false;
            default:
                throw invalid(name);
        }
    }

    /** libspice reads the CA from a file. The name depends on the content, so entries never clash. */
    private static String writeCaFile(Context context, String ca) throws GettingConnectionSettingsException {
        byte[] data = ca.getBytes(StandardCharsets.US_ASCII);
        try {
            StringBuilder name = new StringBuilder("ca");
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) {
                name.append(String.format(Locale.US, "%02x", b));
            }
            File file = new File(context.getFilesDir(), name + ".pem");
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(data);
            }
            return file.getPath();
        } catch (IOException | GeneralSecurityException e) {
            Log.e(TAG, "Could not write CA file: " + Log.getStackTraceString(e));
            throw invalid(CA);
        }
    }

    /**
     * Rebuilds standard PEM from the certificates in the parameter. Accepts line breaks that were
     * dropped, turned into spaces, or written as a literal "\n" the way .vv files do.
     */
    static String normalizePem(String value) throws GettingConnectionSettingsException {
        Matcher matcher = PEM_CERTIFICATE.matcher(value.replace("\\r", "").replace("\\n", "\n"));
        StringBuilder pem = new StringBuilder();
        while (matcher.find()) {
            String body = matcher.group(1).replaceAll("\\s", "");
            pem.append("-----BEGIN CERTIFICATE-----\n");
            for (int i = 0; i < body.length(); i += 64) {
                pem.append(body, i, Math.min(i + 64, body.length())).append('\n');
            }
            pem.append("-----END CERTIFICATE-----\n");
        }
        try {
            if (CertificateFactory.getInstance("X.509").generateCertificates(new ByteArrayInputStream(
                    pem.toString().getBytes(StandardCharsets.US_ASCII))).isEmpty()) {
                throw invalid(CA);
            }
        } catch (GeneralSecurityException e) {
            Log.e(TAG, "Could not parse CA: " + e);
            throw invalid(CA);
        }
        return pem.toString();
    }

    private static int parseType(String type) throws GettingConnectionSettingsException {
        switch (type) {
            case TYPE_SPICE:
                return Constants.CONN_TYPE_PLAIN;
            case TYPE_SPICE_SSH:
                return Constants.CONN_TYPE_SSH;
            default:
                throw invalid(TYPE);
        }
    }

    private static String parseServer(Uri uri, String name) throws GettingConnectionSettingsException {
        String value = required(uri, name).trim();
        // A single colon means host:port, but ports have parameters of their own.
        if (value.isEmpty() || (value.contains(":") && !NetworkUtils.INSTANCE.isValidIpv6Address(value))) {
            throw invalid(name);
        }
        return value;
    }

    private static int parsePort(Uri uri, String name, int defaultPort) throws GettingConnectionSettingsException {
        String value = optional(uri, name);
        if (value == null) return defaultPort;
        try {
            int port = Integer.parseInt(value);
            if (!UriIntentParser.isInvalidPort(port)) return port;
        } catch (NumberFormatException e) {
            Log.e(TAG, "Not a number: " + name);
        }
        throw invalid(name);
    }

    private static String required(Uri uri, String name) throws GettingConnectionSettingsException {
        String value = optional(uri, name);
        if (value == null) throw missing(name);
        return value;
    }

    @Nullable
    private static String optional(Uri uri, String name) {
        String value = uri.getQueryParameter(name);
        return value == null || value.isEmpty() ? null : value;
    }

    private static GettingConnectionSettingsException missing(String name) {
        return new GettingConnectionSettingsException(R.string.error_rbi_uri_missing_parameter, name);
    }

    private static GettingConnectionSettingsException invalid(String name) {
        return new GettingConnectionSettingsException(R.string.error_rbi_uri_invalid_parameter, name);
    }
}
