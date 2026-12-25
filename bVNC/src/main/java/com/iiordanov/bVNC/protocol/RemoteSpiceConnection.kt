package com.iiordanov.bVNC.protocol

import android.content.Context
import android.util.Log
import com.iiordanov.bVNC.App
import com.iiordanov.bVNC.Utils
import com.iiordanov.bVNC.input.RemoteSpiceKeyboard
import com.iiordanov.bVNC.input.RemoteSpicePointer
import com.undatech.opaque.Connection
import com.undatech.opaque.MessageDialogs
import com.undatech.opaque.RemoteClientLibConstants
import com.undatech.opaque.SpiceCommunicator
import com.undatech.opaque.Viewable
import com.undatech.remoteClientUi.R
import java.io.File

class RemoteSpiceConnection(
    context: Context,
    connection: Connection?,
    canvas: Viewable,
    hideKeyboardAndExtraKeys: Runnable,
) : RemoteConnection(context, connection, canvas, hideKeyboardAndExtraKeys) {
    private val tag: String = "RemoteSpiceConnection"
    private var spiceComm: SpiceCommunicator? = null
    private var tlsProxy: TlsProxy? = null

    private fun startConnectionDirectlyOrFromFile() {
        val connectionConfigFile = connection.connectionConfigFile
        if (connectionConfigFile == null) {
            startConnection()
        } else {
            checkConfigFileAndStart(connectionConfigFile)
        }
    }

    private fun checkConfigFileAndStart(connectionConfigFile: String) {
        Log.d(tag, "Initializing session from vv file: $connectionConfigFile")
        val f = File(connectionConfigFile)
        if (!f.exists()) {
            // Quit with an error if the file does not exist.
            MessageDialogs.displayMessageAndFinish(context, R.string.vv_file_not_found, R.string.error_dialog_title)
        }
        startFromVvFile(connectionConfigFile)
    }

    private fun startFromVvFile(configFileName: String?) {
        val cThread: Thread = object : Thread() {
            override fun run() {
                try {
                    spiceComm?.startSessionFromVvFile(configFileName, connection.isAudioPlaybackEnabled)
                } catch (e: Throwable) {
                    handleUncaughtException(e, R.string.error_spice_unable_to_connect)
                }
            }
        }
        cThread.start()
    }

    private fun startConnection() {
        // Get the address and port (based on whether an SSH tunnel is being established or not).
        val address = address
        // To prevent an SSH tunnel being created when port or TLS port is not set, we only
        // getPort when port/tlsPort are positive.
        var port = connection.port
        if (port > 0) {
            port = getRemoteProtocolPort(port)
        }
        var tlsPort = connection.tlsPort
        if (tlsPort > 0) {
            tlsPort = getRemoteProtocolPort(tlsPort)
        }
        var host = address
        // libspice always verifies the certificate, and rejects any when the subject is empty.
        if (tlsPort > 0 && (connection.tlsInsecure || connection.certSubject.isNullOrBlank())) {
            // The proxy does TLS, so libspice connects to it without. A plain port, if any, is not
            // used, so that the session is always encrypted.
            tlsProxy?.close()
            val verification = if (connection.tlsInsecure) null else
                TlsProxy.Verification(connection.address, connection.caCertPath?.ifBlank { null })
            val proxy = TlsProxy(address, tlsPort, verification) {
                handler.sendEmptyMessage(RemoteClientLibConstants.SPICE_TLS_ERROR)
            }
            tlsProxy = proxy
            host = "127.0.0.1"
            port = proxy.localPort
            tlsPort = -1
        }
        spiceComm?.connectSpice(
            host, port.toString(), tlsPort.toString(), connection.password,
            connection.caCertPath, null,  // TODO: Can send connection.getCaCert() here instead
            connection.certSubject, connection.enableSound
        )
    }

    override fun initializeConnection() {
        super.initializeConnection()
        checkNetworkConnectivity()
        spiceComm = SpiceCommunicator(
            context, handler, canvas,
            connection.isRequestingNewDisplayResolution || connection.rdpResType == RemoteClientLibConstants.RDP_GEOM_SELECT_CUSTOM,
            !Utils.isFree(context) && connection.isUsbEnabled, App.debugLog, isRemoteToLocalClipboardIntegrationEnabled
        )
        rfbConn = spiceComm
        pointer =
            RemoteSpicePointer(spiceComm, context, this, canvas, handler, !connection.useDpadAsArrows, App.debugLog)
        try {
            keyboard = RemoteSpiceKeyboard(
                context.resources, spiceComm, canvas, this,
                handler, connection.layoutMap, App.debugLog
            )
        } catch (e: Throwable) {
            handleUncaughtException(e, R.string.error_spice_unable_to_connect)
        }
        initializeClipboardMonitor()
        connectionThread = object : Thread() {
            override fun run() {
                try {
                    startConnectionDirectlyOrFromFile()
                } catch (e: Throwable) {
                    handleUncaughtException(e, R.string.error_spice_unable_to_connect)
                }
            }
        }
        connectionThread.start()
    }

    /**
     * If necessary, initializes an SSH tunnel and returns local forwarded port, or
     * if SSH tunneling is not needed, returns the given port.
     */
    @Throws(java.lang.Exception::class)
    fun getRemoteProtocolPort(port: Int): Int {
        val result =
            if (sshTunneled) {
                constructSshConnectionIfNeeded()
                sshConnection.createLocalPortForward(port)
            } else {
                port
            }
        return result
    }

    override fun closeConnection() {
        super.closeConnection()
        tlsProxy?.close()
        tlsProxy = null
    }

    override fun getSshTunnelTargetAddress(): String {
        return connection.address
    }

    @Throws(java.lang.Exception::class)
    override fun correctAfterRotation() {
        if (connection.rdpResType == RemoteClientLibConstants.RDP_GEOM_SELECT_AUTO) {
            spiceComm?.requestResolution(canvas.width, canvas.height)
        }
    }
}