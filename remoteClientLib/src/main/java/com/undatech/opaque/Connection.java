/**
 * Copyright (C) 2020- Iordan Iordanov
 * <p>
 * This is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General License for more details.
 * <p>
 * You should have received a copy of the GNU General License
 * along with this software; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307,
 * USA.
 */
package com.undatech.opaque;

import android.content.ContentValues;
import android.content.Context;
import android.widget.ImageView.ScaleType;

import androidx.annotation.NonNull;

public interface Connection {
    @NonNull
    String getLabel();

    String getId();

    String getRuntimeId();

    void setRuntimeId(String id);

    String getNickname();

    void setNickname(String nickname);

    int getConnectionType();

    void setConnectionType(int connectionType);

    String getConnectionConfigFile();

    void setConnectionConfigFile(String connectionConfigFile);

    String getInputMode();

    void setInputMode(String inputMode);

    int getExtraKeysToggleType();

    void setExtraKeysToggleType(int extraKeysToggleType);

    String getUserName();

    void setUserName(String user);

    String getPassword();

    void setPassword(String password);

    boolean getKeepPassword();

    void setKeepPassword(boolean keepPassword);

    boolean isRequestingNewDisplayResolution();

    boolean isAudioPlaybackEnabled();

    boolean isUsbEnabled();

    void setUsbEnabled(boolean usbEnabled);

    String getLayoutMap();

    void setLayoutMap(String layoutMap);

    void saveAndWriteRecent(boolean saveEmpty, Context c);

    void save(Context context);

    void load(Context context);

    String getAddress();

    void setAddress(String address);

    int getPort();

    void setPort(int port);

    int getTlsPort();

    void setTlsPort(int port);

    ScaleType getScaleMode();

    void setScaleMode(ScaleType value);

    int getRdpResType();

    void setRdpResType(int rdpResType);

    void setFollowMouse(boolean followMouse);

    boolean getFollowPan();

    void setFollowPan(boolean followPan);

    long getLastMetaKeyId();

    void setLastMetaKeyId(long lastMetaKeyId);

    boolean getUseDpadAsArrows();

    void setUseDpadAsArrows(boolean useDpadAsArrows);

    boolean getRotateDpad();

    void setRotateDpad(boolean rotateDpad);

    String getIdHash();

    void setIdHash(String idHash);

    int getIdHashAlgorithm();

    void setIdHashAlgorithm(int idHashAlgorithm);

    void populateFromContentValues(ContentValues values);

    boolean isReadyForConnection();

    void setReadyForConnection(boolean readyToBeSaved);

    boolean isReadyToBeSaved();

    void setReadyToBeSaved(boolean readyToBeSaved);

    void determineIfReadyForConnection(int secType);

    String getCaCert();

    void setCaCert(String caCert);

    String getCaCertPath();

    void setCaCertPath(String caCertPath);

    String getCertSubject();

    /** Whether to accept any certificate from the server. Not supported by all connection types. */
    default boolean getTlsInsecure() {
        return false;
    }

    void setCertSubject(String certSubject);

    int getRdpWidth();

    void setRdpWidth(int rdpWidth);

    int getRdpHeight();

    void setRdpHeight(int rdpHeight);

    boolean getEnableSound();

    void setEnableSound(boolean enableSound);

    boolean getViewOnly();

    void setViewOnly(boolean viewOnly);

    long getForceFull();

    void setForceFull(long forceFull);

    int getUseLocalCursor();

    void setUseLocalCursor(int useLocalCursor);

    String getSshServer();

    void setSshServer(String sshServer);

    int getSshPort();

    void setSshPort(int sshPort);

    String getSshUser();

    void setSshUser(String sshUser);

    String getSshPassword();

    void setSshPassword(String sshPassword);

    boolean getKeepSshPassword();

    void setKeepSshPassword(boolean keepSshPassword);

    String getSshPubKey();

    void setSshPubKey(String sshPubKey);

    String getSshPrivKey();

    void setSshPrivKey(String sshPrivKey);

    String getSshPassPhrase();

    void setSshPassPhrase(String sshPassPhrase);

    boolean getUseSshPubKey();

    void setUseSshPubKey(boolean useSshPubKey);

    String getSshHostKey();

    void setSshHostKey(String sshHostKey);

    long getMetaListId();

    void setMetaListId(long metaListId);

    String getScreenshotFilename();

    void setScreenshotFilename(String screenShotFilename);

    boolean getInvisible();

    void setInvisible(boolean invisible);

    boolean getUseLastPositionToolbar();

    void setUseLastPositionToolbar(boolean useLastPositionToolbar);

    int getUseLastPositionToolbarX();

    void setUseLastPositionToolbarX(int useLastPositionToolbarX);

    int getUseLastPositionToolbarY();

    void setUseLastPositionToolbarY(int useLastPositionToolbarY);

    boolean getUseLastPositionToolbarMoved();

    void setUseLastPositionToolbarMoved(boolean useLastPositionToolbarMoved);

    boolean getPreferSendingUnicode();

    void setPreferSendingUnicode(boolean preferSendingUnicode);

    String getExternalId();

    void setExternalId(String gen_externalId);

    boolean getRequiresVpn();

    void setRequiresVpn(boolean gen_requiresVpn);

    String getVpnUriScheme();

    void setVpnUriScheme(String gen_vpnUriScheme);

}
