package com.wangqifei.eu.org.starter;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

/**
 * 仅响应 HOME：永远只转发到真正桌面。
 *
 * 自启动与保活不在这里做：Android 5.1+ 的 getRunningAppProcesses() 只返回
 * 调用方自己的进程，用它判断第三方应用存活会恒为 false，进而导致每次 Home
 * 都重新启动自启动应用的 Activity 并盖住桌面。现在统一由 BootReceiver 和
 * KeepAliveReceiver 通过 startService 完成，Home 路径不启动任何第三方界面。
 */
public class MainActivity extends Activity {

    private static final String TAG = "Starter";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleLaunch();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunch();
    }

    private void handleLaunch() {
        Prefs prefs = new Prefs(this);

        Intent in = getIntent();
        if (in != null && in.getCategories() != null
                && in.getCategories().contains(Intent.CATEGORY_LAUNCHER)) {
            startActivity(new Intent(this, SettingsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
            return;
        }

        if (!prefs.isConfigured()) {
            startActivity(new Intent(this, SettingsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
            return;
        }

        // HOME 只做一件事：回到真正桌面。
        // 自启动/保活全部由 BootReceiver + KeepAliveReceiver 以 startService 完成，
        // 这里绝不启动任何第三方 Activity，避免与桌面争抢前台。
        if (prefs.needAutoStart()) {
            prefs.setNeedAutoStart(false);
        }
        Log.i(TAG, "HOME -> real launcher only");

        AppUtils.launchRealLauncher(this, prefs.getRealLauncher());
        finish();
    }
}
