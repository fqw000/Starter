package com.wangqifei.eu.org.starter;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Prefs {
    private static final String NAME = "starter_prefs";
    private static final String KEY_REAL_LAUNCHER = "real_launcher";
    private static final String KEY_AUTO_APPS = "auto_apps";
    private static final String KEY_CONFIGURED = "configured";
    private static final String KEY_NEED_AUTO_START = "need_auto_start";
    private static final String KEY_WAKE_CONFIGS = "wake_configs";

    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public boolean isConfigured() {
        return sp.getBoolean(KEY_CONFIGURED, false);
    }

    public void setConfigured(boolean v) {
        sp.edit().putBoolean(KEY_CONFIGURED, v).apply();
    }

    public String getRealLauncher() {
        return sp.getString(KEY_REAL_LAUNCHER, null);
    }

    public void setRealLauncher(String component) {
        sp.edit().putString(KEY_REAL_LAUNCHER, component).apply();
    }

    public List<String> getAutoApps() {
        String raw = sp.getString(KEY_AUTO_APPS, "com.softmedia.receiver");
        if (TextUtils.isEmpty(raw)) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(",")));
    }

    public void setAutoApps(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < packages.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(packages.get(i));
        }
        sp.edit().putString(KEY_AUTO_APPS, sb.toString()).apply();
    }

    public void addAutoApp(String pkg) {
        List<String> list = getAutoApps();
        if (!list.contains(pkg)) {
            list.add(pkg);
            setAutoApps(list);
        }
    }

    public void removeAutoApp(String pkg) {
        List<String> list = getAutoApps();
        list.remove(pkg);
        setAutoApps(list);
    }

    public boolean needAutoStart() {
        return sp.getBoolean(KEY_NEED_AUTO_START, false);
    }

    public void setNeedAutoStart(boolean v) {
        sp.edit().putBoolean(KEY_NEED_AUTO_START, v).apply();
    }

    /**
     * 每个自启动应用的“唤醒广播”配置：action|组件。
     * 组件可为 pkg/.Class 或 pkg/Class，action 必须为非系统保护广播，
     * 否则第三方身份发送会被 ActivityManagerService 抛 SecurityException。
     */
    public static class WakeConfig {
        public final String action;
        public final String component;

        public WakeConfig(String action, String component) {
            this.action = action;
            this.component = component;
        }

        public boolean isValid() {
            return !TextUtils.isEmpty(action) && !TextUtils.isEmpty(component);
        }
    }

    private String wakeKey(String pkg) {
        return KEY_WAKE_CONFIGS + "_" + pkg;
    }

    /** 返回已保存的唤醒广播；fakeatv 提供真机实测可用的默认值。 */
    public WakeConfig getWakeConfig(String pkg) {
        if (TextUtils.isEmpty(pkg)) return null;
        String raw = sp.getString(wakeKey(pkg), null);
        if (!TextUtils.isEmpty(raw)) {
            String[] parts = raw.split("\\|", 2);
            if (parts.length == 2) return new WakeConfig(parts[0], parts[1]);
        }
        // 内置默认：fakeatv 新版 BootReceiver 监听该非保护广播（已真机验证）
        if ("com.corvofeng.fakeatv".equals(pkg)) {
            return new WakeConfig("com.dangbei.action.WAKEUP",
                    "com.corvofeng.fakeatv/.BootReceiver");
        }
        return null;
    }

    public void setWakeConfig(String pkg, String action, String component) {
        if (TextUtils.isEmpty(pkg)) return;
        if (TextUtils.isEmpty(action) && TextUtils.isEmpty(component)) {
            sp.edit().remove(wakeKey(pkg)).apply();
        } else {
            sp.edit().putString(wakeKey(pkg),
                    (action == null ? "" : action) + "|" + (component == null ? "" : component)).apply();
        }
    }
}
