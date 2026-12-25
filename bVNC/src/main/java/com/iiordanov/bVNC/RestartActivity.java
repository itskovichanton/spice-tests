package com.iiordanov.bVNC;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;

/**
 * Opens a link in a fresh app process. The native SPICE client keeps global state, and what is left
 * of one session can break the next one in the same process. This activity runs in a process of its
 * own, so it can end the main process and then start it again with the link.
 */
public class RestartActivity extends Activity {
    private static final String EXTRA_PID = "pid";

    static void openInNewProcess(Activity activity, Intent link) {
        activity.startActivity(new Intent(activity, RestartActivity.class)
                .setData(link.getData())
                .putExtra(EXTRA_PID, Process.myPid())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Process.killProcess(getIntent().getIntExtra(EXTRA_PID, Process.myPid()));
        startActivity(new Intent(Intent.ACTION_VIEW, getIntent().getData(), this, RemoteCanvasActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
