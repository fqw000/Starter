package com.wangqifei.eu.org.starter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "Starter";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : "null";
        Log.i(TAG, "boot broadcast: " + action);

        Prefs prefs = new Prefs(context);
        if (!prefs.isConfigured()) return;

        // 开机立即拉一次服务，并安排周期性检测。
        // 关键：只 startService，不启动任何 Activity，因此不会盖住真正桌面。
        prefs.setNeedAutoStart(true);
        AppUtils.ensureAutoAppsServicesAlive(context, prefs.getAutoApps());
        KeepAliveReceiver.schedule(context);
        Log.i(TAG, "boot: services started, keep-alive scheduled");
    }
}
