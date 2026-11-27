package com.yongye.sword;

import android.webkit.JavascriptInterface;
import android.widget.Toast;

/**
 * 注入到网页中的 JS 桥接对象（window.AndroidBridge）。
 * 当前仅提供日志 / 提示 / 版本信息，后续外挂功能会通过这里与原生面板联动。
 */
public class CheatBridge {

    private final MainActivity activity;

    CheatBridge(MainActivity activity) {
        this.activity = activity;
    }

    @JavascriptInterface
    public void log(String message) {
        FloatingPanel panel = activity.panel();
        if (panel != null) {
            panel.appendLog(message);
        }
    }

    @JavascriptInterface
    public void toast(final String message) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @JavascriptInterface
    public String platform() {
        return "android-webview";
    }

    @JavascriptInterface
    public String appVersion() {
        return "1.0.0";
    }
}
