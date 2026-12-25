package com.iiordanov.bVNC.input;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.View;

import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.snackbar.Snackbar;
import com.iiordanov.bVNC.CredentialsObtainer;
import com.iiordanov.bVNC.RemoteCanvas;
import com.iiordanov.bVNC.RemoteCanvasActivity;
import com.iiordanov.bVNC.Utils;
import com.iiordanov.bVNC.dialogs.GetTextFragment;
import com.iiordanov.bVNC.protocol.RemoteConnection;
import com.undatech.opaque.Connection;
import com.undatech.opaque.RemoteClientLibConstants;
import com.undatech.remoteClientUi.R;

import java.util.ArrayList;

public class RemoteCanvasHandler extends Handler {
    private static final String TAG = "RemoteCanvasHandler";
    private final Context context;
    private final RemoteCanvas c;
    RemoteConnection remoteConnection;
    private final Connection connection;
    private FragmentManager fm;
    CredentialsObtainer obtainer;
    Runnable setModes;

    public RemoteCanvasHandler(
            Context context,
            RemoteCanvas c,
            RemoteConnection remoteConnection,
            Connection connection,
            Runnable setModes
    ) {
        super();
        this.context = context;
        this.c = c;
        this.remoteConnection = remoteConnection;
        this.remoteConnection.setHandler(this);
        this.connection = connection;
        this.setModes = setModes;
        Activity activity = Utils.getActivity(context);
        if (activity instanceof FragmentActivity) {
            this.fm = ((FragmentActivity) Utils.getActivity(context)).getSupportFragmentManager();
        }
        obtainer = new CredentialsObtainer(connection, this, context);
    }

    /**
     * Convenience function to create a message with a single key and String value pair in it.
     */
    public static Message getMessageString(int what, String key, String value) {
        Message m = new Message();
        m.what = what;
        Bundle d = new Bundle();
        d.putString(key, value);
        m.setData(d);
        return m;
    }

    /**
     * Convenience function to create a message with a single key and String value pair in it.
     */
    public static Message getMessageStringList(int what, String key, ArrayList<String> value) {
        Message m = new Message();
        m.what = what;
        Bundle d = new Bundle();
        d.putStringArrayList(key, value);
        m.setData(d);
        return m;
    }

    public Connection getConnection() {
        return connection;
    }

    private void showGetTextFragment(
            String tag,
            String dialogId,
            String title,
            GetTextFragment.OnFragmentDismissedListener dismissalListener,
            int dialogType,
            int messageNum,
            int errorNum,
            String t1,
            String t2,
            String t3,
            boolean keep
    ) {
        dismissProgressDialog();
        GetTextFragment frag = GetTextFragment.newInstance(dialogId, title, dismissalListener,
                dialogType, messageNum, errorNum, t1, t2, t3, keep);
        frag.setCancelable(false);
        frag.show(fm, tag);
    }



    /**
     * Function used to initialize an empty SSH HostKey for a new SPICE over SSH connection.
     */
    public void initializeSshHostKey(
            boolean keyChangeDetected,
            String idHash,
            String serverHostKey,
            String hostKeySignature
    ) {
        // If the SSH HostKey is empty, then we need to grab the HostKey from the server and save it.
        Log.d(TAG, "Attempting to initialize SSH HostKey.");

        c.displayOnScreenMessageShortDuration(R.string.info_ssh_initializing_hostkey);
        // Show a dialog with the key signature.
        DialogInterface.OnClickListener signatureNo = (dialog, which) -> {
            // We were told to not continue, so stop the activity
            dismissProgressDialog();
            Utils.justFinish(context);
        };
        DialogInterface.OnClickListener signatureYes = (dialog, which) -> {
            // We were told to go ahead with the connection.
            connection.setIdHash(idHash); // could prompt based on algorithm
            connection.setSshHostKey(serverHostKey);
            connection.save(context);
            synchronized (RemoteCanvasHandler.this) {
                RemoteCanvasHandler.this.notify();
            }
        };

        String warning = keyChangeDetected ?
                context.getString(R.string.error_ssh_hostkey_changed) + "\n" : "\n";
        Utils.showYesNoPrompt(
                context,
                context.getString(R.string.info_continue_connecting) + connection.getSshServer() + "?",
                warning +
                        context.getString(R.string.info_ssh_key_fingerprint) +
                        hostKeySignature +
                        context.getString(R.string.info_ssh_key_fingerprint_identical),
                signatureYes,
                signatureNo
        );
    }

    private void dismissProgressDialog() {
        if (remoteConnection.pd != null && remoteConnection.pd.isShowing()) {
            try {
                remoteConnection.pd.dismiss();
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "dismissProgressDialog - " + Log.getStackTraceString(e));
            }
        }
    }


    @Override
    public void handleMessage(final Message msg) {
        Bundle messageData;
        Log.d(TAG, "Handling message, msg.what: " + msg.what);
        final String messageText = Utils.getStringFromMessage(msg, "message");
        switch (msg.what) {
            case RemoteClientLibConstants.PRO_FEATURE:
                dismissProgressDialog();
                remoteConnection.showFatalMessageAndQuit(context.getString(R.string.pro_feature_mfa));
                break;
            case RemoteClientLibConstants.GET_VERIFICATIONCODE:
                showGetTextFragment(context.getString(R.string.verification_code),
                        GetTextFragment.DIALOG_ID_GET_VERIFICATION_CODE,
                        context.getString(R.string.verification_code),
                        remoteConnection.sshConnection, GetTextFragment.Plaintext,
                        R.string.verification_code_message, R.string.verification_code,
                        null, null, null, false);
                break;
            case RemoteClientLibConstants.GET_SSH_CREDENTIALS:
                showGetTextFragment(context.getString(R.string.enter_ssh_credentials),
                        GetTextFragment.DIALOG_ID_GET_SSH_CREDENTIALS,
                        context.getString(R.string.enter_ssh_credentials),
                        remoteConnection.sshConnection, GetTextFragment.CredentialsWithReadOnlyUser,
                        R.string.enter_ssh_credentials, R.string.enter_ssh_credentials,
                        connection.getSshUser(), connection.getSshPassword(), null,
                        connection.getKeepSshPassword());
                break;
            case RemoteClientLibConstants.GET_SSH_PASSPHRASE:
                showGetTextFragment(context.getString(R.string.ssh_passphrase_hint),
                        GetTextFragment.DIALOG_ID_GET_SSH_PASSPHRASE,
                        context.getString(R.string.enter_passphrase_title),
                        remoteConnection.sshConnection, GetTextFragment.Password,
                        R.string.enter_passphrase, R.string.ssh_passphrase_hint,
                        null, null, null, connection.getKeepSshPassword());
                break;
            case RemoteClientLibConstants.GET_SPICE_PASSWORD:
                remoteConnection.maintainConnection = false;
                showGetTextFragment(context.getString(R.string.enter_spice_password),
                        GetTextFragment.DIALOG_ID_GET_SPICE_PASSWORD,
                        context.getString(R.string.enter_spice_password),
                        obtainer, GetTextFragment.Password,
                        R.string.enter_spice_password, R.string.enter_spice_password,
                        connection.getPassword(), null, null, connection.getKeepPassword());
                break;
            case RemoteClientLibConstants.DIALOG_SSH_CERT:
                Log.d(TAG, "DIALOG_SSH_CERT");
                messageData = (Bundle) msg.obj;
                boolean keyChangeDetected = messageData.getBoolean("keyChangeDetected");
                String idHash = messageData.getString("idHash");
                String serverHostKey = messageData.getString("serverHostKey");
                String hostKeySignature = messageData.getString("hostKeySignature");
                initializeSshHostKey(keyChangeDetected, idHash, serverHostKey, hostKeySignature);
                break;
            case RemoteClientLibConstants.DISCONNECT_WITH_MESSAGE:
                remoteConnection.showFatalMessageAndQuit(messageText);
                break;
            case RemoteClientLibConstants.SPICE_OUT_OF_MEMORY_IF_MAINTAINING_CONNECTION:
                if (remoteConnection.maintainConnection) {
                    dismissProgressDialog();
                    remoteConnection.reportOutOfMemory();
                }
                break;
            case RemoteClientLibConstants.SPICE_TLS_ERROR:
                remoteConnection.showFatalMessageAndQuit(context.getString(R.string.error_ovirt_ssl_handshake_failure));
                break;
            case RemoteClientLibConstants.SERVER_CUT_TEXT:
                Log.i(TAG, "SERVER_CUT_TEXT");
                messageData = (Bundle) msg.obj;
                remoteConnection.setClipboardText(messageData.getString("text"));
                break;
            case RemoteClientLibConstants.REINIT_SESSION:
                Log.i(TAG, "REINIT_SESSION");
                remoteConnection.initializeConnection();
                c.setParameters(remoteConnection.getRfbConn(), connection, this, remoteConnection.getPointer(), setModes);
                break;
            case RemoteClientLibConstants.VV_FILE_ERROR:
                remoteConnection.disconnectAndShowMessage(R.string.vv_file_error, R.string.error_dialog_title);
                break;
            case RemoteClientLibConstants.OVIRT_SSL_HANDSHAKE_FAILURE:
                remoteConnection.disconnectAndShowMessage(R.string.error_ovirt_ssl_handshake_failure, R.string.error_dialog_title);
                break;
            case RemoteClientLibConstants.GRAPHICS_SETTINGS_RECEIVED:
                Log.i(TAG, "GRAPHICS_SETTINGS_RECEIVED");
                dismissProgressDialog();
                synchronized (remoteConnection.getRfbConn()) {
                    remoteConnection.graphicsSettingsReceived = true;
                    remoteConnection.getRfbConn().notifyAll();
                }
                break;
            case RemoteClientLibConstants.GRAPHICS_FIRST_FRAME_RECEIVED:
                Log.i(TAG, "GRAPHICS_FIRST_FRAME_RECEIVED");
                dismissProgressDialog();
                break;
            case RemoteClientLibConstants.SPICE_CONNECT_FAILURE:
                String e = msg.getData().getString("message");
                if (remoteConnection.maintainConnection) {
                    remoteConnection.maintainConnection = false;
                    dismissProgressDialog();
                    // Only if we were intending to stay connected, and the connection failed, show an error message.
                    if (!remoteConnection.graphicsSettingsReceived) {
                        remoteConnection.disconnectAndShowMessage(R.string.error_ovirt_unable_to_connect, R.string.error_dialog_title, e);
                    } else {
                        remoteConnection.disconnectAndShowMessage(R.string.error_connection_interrupted, R.string.error_dialog_title, e);
                    }
                }
                break;
            case RemoteClientLibConstants.DISCONNECT_NO_MESSAGE:
                Log.i(TAG, "DISCONNECT_NO_MESSAGE");
                remoteConnection.closeConnection();
                Utils.justFinish(context);
                break;
            case RemoteClientLibConstants.SHOW_TOAST:
                View view = ((RemoteCanvasActivity) context).getWindow().getDecorView().getRootView();
                this.post(() -> Snackbar.make(view, Utils.getStringResourceByName(context, messageText),
                        Snackbar.LENGTH_LONG).show());
                break;
            case RemoteClientLibConstants.SHOW_KEYBOARD:
                ((RemoteCanvasActivity) context).showKeyboard();
                break;
            case RemoteClientLibConstants.SHOW_KEYBOARD_ICON:
                ((RemoteCanvasActivity) context).showKeyboardIcon();
                break;
            default:
                Log.e(TAG, "Not handling unknown messageId: " + msg.what);
                break;
        }
    }

}
