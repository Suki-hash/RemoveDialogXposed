package com.example.removedialog;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class HookEntry implements IXposedHookLoadPackage {

    private static final String MODULE_PKG = "com.example.removedialog";
    private static final String PREFS_NAME = "module_prefs";
    private static final String TAG = "[RemoveShareDialogV3]";

    private static boolean hitInRoot(View v, List<String> keywords) {
        if (v == null) return false;
        if (v instanceof TextView) {
            try {
                CharSequence t = ((TextView) v).getText();
                if (t != null) {
                    String text = t.toString();
                    for (int i = 0; i < keywords.size(); i++) {
                        if (text.contains(keywords.get(i))) {
                            return true;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int n = g.getChildCount();
            for (int i = 0; i < n; i++) {
                try {
                    if (hitInRoot(g.getChildAt(i), keywords)) return true;
                } catch (Throwable ignored) {
                }
            }
        }
        return false;
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null || lpparam.packageName == null) return;
        if (MODULE_PKG.equals(lpparam.packageName)) return;

        XSharedPreferences prefs = new XSharedPreferences(MODULE_PKG, PREFS_NAME);
        prefs.reload();

        boolean enabled = prefs.getBoolean("enabled_" + lpparam.packageName, false);
        String rawKeywords = prefs.getString("keywords_" + lpparam.packageName, "");
        if (!enabled || rawKeywords == null || rawKeywords.trim().isEmpty()) {
            return;
        }

        final List<String> keywords = new ArrayList<>();
        String[] lines = rawKeywords.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                keywords.add(trimmed);
            }
        }
        if (keywords.isEmpty()) return;

        XposedBridge.log(TAG + " [" + lpparam.packageName + "] 脚本开始执行（按窗口根 View 移除模式），关键词数量: " + keywords.size());

        final Handler mainHandler = new Handler(Looper.getMainLooper());
        final int[] failLogged = new int[]{0};
        final int[] hitCount = new int[]{0};

        Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    Class<?> wmg = Class.forName("android.view.WindowManagerGlobal");
                    Method getInstance = wmg.getMethod("getInstance");
                    Object inst = getInstance.invoke(null);

                    Field fViews = wmg.getDeclaredField("mViews");
                    fViews.setAccessible(true);
                    Object viewsObj = fViews.get(inst);
                    if (viewsObj instanceof ArrayList) {
                        ArrayList<?> views = (ArrayList<?>) viewsObj;
                        ArrayList<View> targets = new ArrayList<>();
                        for (int i = 0; i < views.size(); i++) {
                            Object o = views.get(i);
                            if (o instanceof View) {
                                try {
                                    if (hitInRoot((View) o, keywords)) {
                                        targets.add((View) o);
                                    }
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                        if (!targets.isEmpty()) {
                            Method removeView = null;
                            Method[] ms = wmg.getDeclaredMethods();
                            for (Method m : ms) {
                                if (!m.getName().equals("removeView")) continue;
                                Class<?>[] pts = m.getParameterTypes();
                                if (pts.length == 2) {
                                    removeView = m;
                                    break;
                                }
                                if (pts.length == 1 && removeView == null) {
                                    removeView = m;
                                }
                            }
                            if (removeView == null) {
                                if (failLogged[0] < 3) {
                                    XposedBridge.log(TAG + " 未找到 removeView 方法");
                                    failLogged[0]++;
                                }
                            } else {
                                removeView.setAccessible(true);
                                for (int i = 0; i < targets.size(); i++) {
                                    View root = targets.get(i);
                                    try {
                                        if (removeView.getParameterTypes().length == 2) {
                                            removeView.invoke(inst, root, Boolean.TRUE);
                                        } else {
                                            removeView.invoke(inst, root);
                                        }
                                        hitCount[0]++;
                                        XposedBridge.log(TAG + " [" + lpparam.packageName + "] 已移除强制弹窗窗口（第 " + hitCount[0] + " 次）");
                                    } catch (Throwable e) {
                                        if (failLogged[0] < 3) {
                                            XposedBridge.log(TAG + " 移除失败: " + e);
                                            failLogged[0]++;
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable e) {
                    if (failLogged[0] < 3) {
                        XposedBridge.log(TAG + " 轮询异常: " + e);
                        failLogged[0]++;
                    }
                }
                mainHandler.postDelayed(this, 500);
            }
        };

        mainHandler.postDelayed(task, 300);
        XposedBridge.log(TAG + " [" + lpparam.packageName + "] 已启用（500ms 周期轮询）");
    }
}
