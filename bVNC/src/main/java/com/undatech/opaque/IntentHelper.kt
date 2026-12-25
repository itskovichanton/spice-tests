package com.undatech.opaque

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.iiordanov.bVNC.ConnectionBean
import com.iiordanov.bVNC.Constants
import com.iiordanov.bVNC.Utils
import com.undatech.opaque.util.ConnectionLoader
import com.undatech.opaque.util.GeneralUtils

class IntentHelper {

    fun getIntent(
        connectionLoader: ConnectionLoader, runtimeId: String, appContext: Context, packageContext: Context
    ): Intent {
        var intent = getIntentForRemoteCanvasActivity(packageContext)
        val conn = connectionLoader.connectionsById[runtimeId] as ConnectionBean
        if (conn.requiresVpn) {
            intent = getUriIntentForVpnClient(conn)
        } else {
            intent.putExtra(Utils.getConnectionString(appContext), conn.Gen_getValues())
        }
        return intent
    }

    private fun getIntentForRemoteCanvasActivity(packageContext: Context) =
        Intent(packageContext, GeneralUtils.getClassByName(Constants.remoteCanvasActivityClassPath))

    private fun getUriIntentForVpnClient(conn: ConnectionBean): Intent {
        return Intent(
            Intent.ACTION_VIEW
        ).setData(
            getUri(conn)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    private fun getUri(conn: ConnectionBean): Uri? = Uri.parse(
        String.format(
            "%s://%s:%s/tunnel?tunnelAction=start&remotePort=%s&tunneledProtocol=SPICE&externalId=%s",
            conn.vpnUriScheme,
            conn.address,
            conn.port,
            conn.port,
            conn.externalId
        )
    )

}
