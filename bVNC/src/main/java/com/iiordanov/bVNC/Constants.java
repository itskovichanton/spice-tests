/**
 * Copyright (C) 2012 Iordan Iordanov
 * Copyright (C) 2010 Michael A. MacDonald
 * <p>
 * This is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 * <p>
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this software; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307,
 * USA.
 */

package com.iiordanov.bVNC;

import androidx.annotation.ChecksSdkIntAtLeast;

/**
 * Keys for intent values
 */
@SuppressWarnings("EnhancedSwitchMigration")
public class Constants {

    public static final String defaultPackageName = "com.iiordanov.defaultbVNC";

    @ChecksSdkIntAtLeast()
    public static final int SDK_INT = android.os.Build.VERSION.SDK_INT;

    public static final int CONN_TYPE_PLAIN = 0;
    public static final int CONN_TYPE_SSH = 1;


    public static final int DEFAULT_SSH_PORT = 22;
    // H_THRESH needs to be < than TOP_MARGIN to avoid pan following pointer unnecessarily.
    public static final int H_THRESH = 50;
    public static final int W_THRESH = 50;
    public static final int TOP_MARGIN = 110;
    public static final int BOTTOM_MARGIN = 300;
    public static final int DEFAULT_RDP_GATEWAY_PORT = 443;
    public static final int DEFAULT_RDP_COLOR_MODE = 16;
    public static final int DEFAULT_RDP_SECURITY_AUTO_NEGOTIATE = 0;

    public static final boolean ENABLE_GLYPH_CACHE_DEFAULT = false;
    public static final boolean INVISIBLE_DEFAULT = false;
    // URI Parameters
    public static final String PARAM_CONN_NAME = "ConnectionName";
    public static final String PARAM_SPICE_USER = "SpiceUsername";
    public static final String PARAM_SPICE_PWD = "SpicePassword";
    public static final String PARAM_SECTYPE = "SecurityType";
    public static final String PARAM_SSH_HOST = "SshHost";
    public static final String PARAM_SSH_PORT = "SshPort";
    public static final String PARAM_SSH_USER = "SshUsername";
    public static final String PARAM_SSH_PWD = "SshPassword";
    public static final String PARAM_ID_HASH_ALG = "IdHashAlgorithm";
    public static final String PARAM_ID_HASH = "IdHash";
    public static final String PARAM_SAVE_CONN = "SaveConnection";
    public static final String PARAM_TLS_PORT = "TlsPort";
    public static final String PARAM_CACERT_PATH = "CaCertPath";
    public static final String PARAM_CERT_SUBJECT = "CertSubject";
    public static final String PARAM_VIEW_ONLY = "ViewOnly";
    public static final String PARAM_SCALE_MODE = "ScaleMode";
    public static final String PARAM_EXTRAKEYS_TOGGLE = "ExtraKeysToggle";
    public static final String PARAM_KEYBOARD_LAYOUT = "KeyboardLayout";
    public static final String PARAM_EXTERNAL_ID = "ExternalId";
    public static final String PARAM_REQUIRES_VPN = "RequiresVpn";
    public static final String PARAM_VPN_URI_SCHEME = "VpnUriScheme";
    public static final int SECTYPE_NONE = 1;
    public static final int SECTYPE_VNC = 2;
    public static final int SECTYPE_INTEGRATED_SSH = 24;
    public static final int ID_HASH_MD5 = 1;
    public static final int ID_HASH_SHA1 = 2;
    public static final int ID_HASH_SHA256 = 4;
    public static final int EXTRA_KEYS_OFF = 0;
    public static final int EXTRA_KEYS_ON = 1;
    public static final int ACTIVITY_GEN_KEY = 1;
    public static final String DEFAULT_LAYOUT_MAP = "English (US)";
    public static final String generalSettingsTag = "generalSettings";
    public static final String masterPasswordEnabledTag = "masterPasswordEnabled";
    public static final String keepScreenOnTag = "keepScreenOn";
    public static final String disableImmersiveTag = "disableImmersive";
    public static final String forceLandscapeTag = "forceLandscape";
    public static final String leftHandedModeTag = "leftHandedModeTag";
    public static final String defaultInputMethodTag = "defaultInputMethod";
    public static final String defaultScalingTag = "defaultScaling";
    public static final String permissionsRequested = "permissionsRequested";
    public static final String positionToolbarLastUsed = "positionToolbarLastUsed";
    public static final String preferSendingUnicode = "preferSendingUnicode";
    public static final boolean preferSendingUnicodeDefaultValue = true;
    public static final String doNotShowDesktopThumbnails = "doNotShowDesktopThumbnails";
    public static final String showOnlyConnectionNicknames = "showOnlyConnectionNicknames";
    public static final String softwareKeyboardType = "softwareKeyboardType";
    public static final String scrollSpeed = "scrollSpeed";
    public static final String touchpadSensitivity = "touchpadSensitivity";
    public static final String localToRemoteClipboardIntegration = "localToRemoteClipboardIntegration";
    public static final String remoteToLocalClipboardIntegration = "remoteToLocalClipboardIntegration";
    public static final String EXTRA_KEYS_TOUR_SHOWN = "extraKeysTourShown";
    public static final int REMOTE_SOUND_DISABLED = 2;
    public static final int REMOTE_SOUND_ON_DEVICE = 0;
    public static final int SHORT_VIBRATION = 1;
    public static final int CURSOR_AUTO = 0;
    public static final int CURSOR_FORCE_LOCAL = 1;
    public static final int CURSOR_FORCE_DISABLE = 2;
    public static final int DEFAULT_DESKTOP_SCALE_PERCENTAGE = 100;
    public static final int DEFAULT_PROTOCOL_PORT = 5900;
    public static final int DEFAULT_SCROLL_SPEED = 6;
    public static final int DEFAULT_TOUCHPAD_SENSITIVITY = 4;

    public static final String DEFAULT_VPN_URI_SCHEME = "vpn";

    public static final String remoteCanvasActivityClassPath = "com.iiordanov.bVNC.RemoteCanvasActivity";

    public static final String PREF_SORT_ORDER = "sortOrder";
    // Legacy per-connection toolbar-position keys (per-_id prefs file), migrated to DB columns.
    public static final String PREF_USE_LAST_POSITION_TOOLBAR = "useLastPositionToolbar";
    public static final String PREF_USE_LAST_POSITION_TOOLBAR_X = "useLastPositionToolbarX";
    public static final String PREF_USE_LAST_POSITION_TOOLBAR_Y = "useLastPositionToolbarY";
    public static final String PREF_USE_LAST_POSITION_TOOLBAR_MOVED = "useLastPositionToolbarMoved";

    public static final String PREFILL_ADDRESS   = "prefillAddress";
    public static final String PREFILL_PORT      = "prefillPort";
    public static final String PREFILL_NICKNAME  = "prefillNickname";
    public static final String CONNECTION_TO_EDIT_INTENT_KEY = "connID";

    // Port ranges scanned during local network discovery. Edit these to add or remove ports.
    public static final int[] PORT_SCAN_SPICE;
    public static int NUM_SPICE_PORTS = 10;

    static {
        PORT_SCAN_SPICE = new int[NUM_SPICE_PORTS+1];
        for (int i = 0; i <= NUM_SPICE_PORTS; i++) PORT_SCAN_SPICE[i] = 5900 + i;
    }

}
