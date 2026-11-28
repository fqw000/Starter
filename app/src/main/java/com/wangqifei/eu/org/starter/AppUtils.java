package com.wangqifei.eu.org.starter;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class AppUtils {
    private static final String TAG = "Starter";

    public static class AppItem {
        public String packageName;
        public String activityName;
        public String label;
        public boolean isLauncher;
    }

    public static List<AppItem> getInstalledLaunchers(Context context) {
        List<AppItem> result = new ArrayList<>();
        PackageManager pm = context.getPackageManager();

        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        List<ResolveInfo> homes = pm.queryIntentActivities(home, 0);

        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> tvs = pm.queryIntentActivities(leanback, 0);

        List<ResolveInfo> all = new ArrayList<>(homes);
        for (ResolveInfo ri : tvs) {
            boolean exists = false;
            for (ResolveInfo h : homes) {
                if (h.activityInfo.packageName.equals(ri.activityInfo.packageName)
                        && h.activityInfo.name.equals(ri.activityInfo.name)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) all.add(ri);
        }

        String self = context.getPackageName();
        for (ResolveInfo ri : all) {
            if (ri.activityInfo.packageName.equals(self)) continue;
            AppItem item = new AppItem();
            item.packageName = ri.activityInfo.packageName;
            item.activityName = ri.activityInfo.name;
            item.label = ri.loadLabel(pm).toString();
            item.isLauncher = true;
            result.add(item);
        }
        return result;
    }

    public static List<AppItem> getInstalledApps(Context context) {
        List<AppItem> result = new ArrayList<>();
        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        String self = context.getPackageName();

        for (ApplicationInfo ai : apps) {
            if (ai.packageName.equals(self)) continue;
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                    && !ai.packageName.contains("softmedia")
                    && !ai.packageName.contains("receiver")
                    && !ai.packageName.contains("airplay")) {
                continue;
            }
            AppItem item = new AppItem();
            item.packageName = ai.packageName;
            item.activityName = null;
            item.label = ai.loadLabel(pm).toString();
            item.isLauncher = false;
            result.add(item);
        }
        return result;
    }

    public static void launchRealLauncher(Context context, String component) {
        if (TextUtils.isEmpty(component)) return;
        try {
            String[] parts = component.split("/");
            if (parts.length != 2) return;
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.setComponent(new ComponentName(parts[0], parts[1]));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            context.startActivity(intent);
            Log.i(TAG, "forward to launcher: " + component);
        } catch (Exception e) {
            Log.e(TAG, "launch real launcher failed", e);
            try {
                Intent i = context.getPackageManager()
                        .getLaunchIntentForPackage(component.split("/")[0]);
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    context.startActivity(i);
                }
            } catch (Exception ignored) {}
        }
    }

    /**
     * 拉起自启动应用。
     * @param bringUi true=允许启动应用界面（仅开机第一次 HOME 使用）；
     *                false=不启动任何 Activity，只处理已知服务。
     */
    public static void startAutoApps(Context context, List<String> packages) {
        startAutoApps(context, packages, false);
    }

    public static void startAutoApps(Context context, List<String> packages, boolean bringUi) {
        if (packages == null) return;
        PackageManager pm = context.getPackageManager();
        for (String pkg : packages) {
            if (TextUtils.isEmpty(pkg)) continue;
            try {
                // AirReceiver：只启服务，不打开主界面
                if ("com.softmedia.receiver".equals(pkg)) {
                    Intent service = new Intent();
                    service.setClassName(pkg, "com.softmedia.receiver.app.AirReceiverService");
                    context.startService(service);
                    Log.i(TAG, "started service only: " + pkg);
                    if (!bringUi) continue;
                }

                // bringUi=false 时绝不启动 Activity：
                // getLaunchIntentForPackage()+NEW_TASK 会创建一个真实的前台任务，
                // 与真正桌面争抢前台，正是 Home 键回到自启动应用的直接原因。
                if (!bringUi) {
                    Log.i(TAG, "skip activity warm-up (background mode): " + pkg);
                    continue;
                }

                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(launch);
                    Log.i(TAG, "started activity: " + pkg);
                }
            } catch (Exception e) {
                Log.e(TAG, "start failed: " + pkg, e);
            }
        }
    }

    /** 该应用是否存在可被第三方显式启动的 Service */
    public static boolean hasStartableService(Context context, String pkg) {
        return !findStartableServices(context, pkg).isEmpty();
    }

    /**
     * 发现目标应用中可启动的 Service 组件。
     * 只有 exported=true 且不需要额外权限的 Service 才能被 Starter 拉起；
     * AirReceiver 额外保留硬编码组件兜底。
     */
    public static List<ComponentName> findStartableServices(Context context, String pkg) {
        List<ComponentName> result = new ArrayList<>();
        if (TextUtils.isEmpty(pkg)) return result;

        if ("com.softmedia.receiver".equals(pkg)) {
            result.add(new ComponentName(pkg, "com.softmedia.receiver.app.AirReceiverService"));
        }

        try {
            PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(pkg, PackageManager.GET_SERVICES);
            if (pi.services != null) {
                for (ServiceInfo si : pi.services) {
                    if (!si.exported) continue;
                    if (!TextUtils.isEmpty(si.permission)) continue;
                    ComponentName cn = new ComponentName(pkg, si.name);
                    if (!result.contains(cn)) result.add(cn);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "query services failed: " + pkg, e);
        }
        return result;
    }

    /**
     * API 23 可用：返回其他应用正在运行的服务。
     * API 26+ 只允许看到自身服务，届时会返回 false，需要靠定时补拉兜底。
     */
    public static boolean isAnyServiceRunning(Context context, String pkg) {
        if (TextUtils.isEmpty(pkg)) return false;
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return false;
            List<ActivityManager.RunningServiceInfo> list = am.getRunningServices(256);
            if (list == null) return false;
            for (ActivityManager.RunningServiceInfo info : list) {
                if (info.service == null) continue;
                if (pkg.equals(info.service.getPackageName())) return true;
                if (info.processName != null && (info.processName.equals(pkg)
                        || info.processName.startsWith(pkg + ":"))) return true;
            }
        } catch (Exception e) {
            Log.w(TAG, "check services failed: " + pkg, e);
        }
        return false;
    }

    /**
     * 保活核心：服务不在就补 startService，绝不启动 Activity。
     * @return 是否实际发出了 startService
     */
    public static boolean ensureServiceAlive(Context context, String pkg) {
        if (TextUtils.isEmpty(pkg)) return false;
        if (isAnyServiceRunning(context, pkg)) {
            Log.d(TAG, "service already running: " + pkg);
            return false;
        }
        List<ComponentName> services = findStartableServices(context, pkg);
        if (services.isEmpty()) {
            Log.w(TAG, "no startable service for " + pkg + " (cannot keep alive without UI)");
            return false;
        }
        boolean started = false;
        for (ComponentName cn : services) {
            try {
                Intent i = new Intent();
                i.setComponent(cn);
                context.startService(i);
                Log.i(TAG, "keep-alive startService: " + cn.flattenToString());
                started = true;
            } catch (Exception e) {
                Log.w(TAG, "startService failed: " + cn, e);
            }
        }
        return started;
    }

    public static void ensureAutoAppsServicesAlive(Context context, List<String> packages) {
        if (packages == null) return;
        for (String pkg : packages) {
            ensureServiceAlive(context, pkg);
        }
    }

    public static String getAppLabel(Context context, String packageName) {
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(packageName, 0);
            return ai.loadLabel(pm).toString();
        } catch (Exception e) {
            return packageName;
        }
    }
}
