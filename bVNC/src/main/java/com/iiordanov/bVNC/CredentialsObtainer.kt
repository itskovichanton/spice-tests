package com.iiordanov.bVNC

import android.content.Context
import android.os.Handler
import android.util.Log
import com.iiordanov.bVNC.dialogs.GetTextFragment
import com.undatech.opaque.Connection
import com.undatech.opaque.RemoteClientLibConstants

class CredentialsObtainer(
    val connection: Connection,
    val handler: Handler,
    val context: Context,
) : GetTextFragment.OnFragmentDismissedListener {
    private val tag: String = "CredentialsObtainer"

    override fun onTextObtained(dialogId: String?, obtainedString: Array<String?>, dialogCancelled: Boolean, save: Boolean) {
        if (dialogCancelled) {
            handler.sendEmptyMessage(RemoteClientLibConstants.DISCONNECT_NO_MESSAGE)
            return
        }
        when (dialogId) {
            GetTextFragment.DIALOG_ID_GET_SPICE_PASSWORD -> {
                Log.i(tag, "Text obtained from DIALOG_ID_GET_SPICE_PASSWORD.")
                connection.password = obtainedString[0]
                connection.keepPassword = save
                connection.save(context)
                handler.sendEmptyMessage(RemoteClientLibConstants.REINIT_SESSION)
            }

            else -> Log.e(tag, "Unknown dialog type.")
        }
    }
}