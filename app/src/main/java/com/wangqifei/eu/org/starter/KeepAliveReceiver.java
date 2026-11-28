package com.wangqifei.eu.org.starter;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

/**
 * 保活触发器。
 *
 * Android 6.0（API 23）上 getRunningServices() 仍可看到第三方应用的服务，
 * 因此这里用“系统事件 + 周期闹钟”触发检测，发现服务不在就 startService 补拉。
 * 全程不启动 Activity，不会把自启动应用的窗口推到桌面前面。
 */
public class KeepAliveReceiver extends BroadcastReceiver {

    private static final String TAG = "Starter";
    public static final String ACTION_KEEP_ALIVE =
            "com.wangqifei.eu.org.starter.KEEP_ALIVE";
    public static final long CHECK_INTERVAL_MS = 5000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        if (!prefs.isConfigured()) return;
        String action = intent != null ? intent.getAction() : "null";
        Log.i(TAG, "keep-alive trigger: " + action);
        AppUtils.ensureAutoAppsServicesAlive(context, prefs.getAutoApps());
    }

    /** 开机后安排周期检测；闹钟随进程死亡仍然存在，直到关机或被用户强行停止 */
    public static void schedule(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                1001,
                new Intent(context, KeepAliveReceiver.class).setAction(ACTION_KEEP_ALIVE),
                PendingIntent.FLAG_UPDATE_CURRENT);
        am.setRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + CHECK_INTERVAL_MS,
                CHECK_INTERVAL_MS,
                pi);
        Log.i(TAG, "keep-alive alarm scheduled: " + CHECK_INTERVAL_MS + "ms");
    }

    public static void cancel(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                1001,
                new Intent(context, KeepAliveReceiver.class).setAction(ACTION_KEEP_ALIVE),
                PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
    }
}
