package com.iiordanov.bVNC.protocol;

import android.content.res.Resources;

public class GettingConnectionSettingsException extends Exception {
    int errorStringId;
    private final Object[] formatArgs;

    public GettingConnectionSettingsException(int errorStringId, Object... formatArgs) {
        this.errorStringId = errorStringId;
        this.formatArgs = formatArgs;
    }

    public int getErrorStringId() {
        return errorStringId;
    }

    public String getErrorString(Resources resources) {
        return formatArgs.length == 0
                ? resources.getString(errorStringId)
                : resources.getString(errorStringId, formatArgs);
    }
}
