package com.yongye.sword;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 原生悬浮控制台：一个可拖动的圆形按钮，点击展开面板。
 * 面板目前只有基础信息和重载按钮，外挂功能模块会按需接入。
 */
public class FloatingPanel extends FrameLayout {

    private final WebView webView;
    private final TextView handle;
    private final LinearLayout panelView;
    private final TextView logView;

    private final int touchSlop;
    private float downRawX;
    private float downRawY;
    private float startX;
    private float startY;
    private boolean dragging;

    public FloatingPanel(Context context, WebView webView) {
        super(context);
        this.webView = webView;
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        // ---------- 面板 ----------
        panelView = new LinearLayout(context);
        panelView.setOrientation(LinearLayout.VERTICAL);
        panelView.setPadding(dp(18), dp(16), dp(18), dp(16));
        panelView.setBackground(roundRect(0xF21A1D24, 0xFF3A3F4B, 1, 16));
        panelView.setVisibility(View.GONE);
        panelView.setElevation(dp(12));

        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(context);
        title.setText("外挂控制台");
        title.setTextColor(0xFFE8D9A0);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(context);
        close.setText("×");
        close.setTextColor(0xFFB0B6C0);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        close.setPadding(dp(10), 0, dp(4), dp(6));
        close.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                closePanel();
            }
        });
        titleRow.addView(close);
        panelView.addView(titleRow);

        TextView status = new TextView(context);
        status.setText("资源：离线内置   反作弊：原生拦截中");
        status.setTextColor(0xFF8C93A0);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        status.setPadding(0, dp(6), 0, dp(10));
        panelView.addView(status);

        ScrollView scroll = new ScrollView(context);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView placeholder = new TextView(context);
        placeholder.setText("外挂功能模块待接入。\n给出需要的功能清单后，会在这里生成对应开关。");
        placeholder.setTextColor(0xFFB0B6C0);
        placeholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        placeholder.setLineSpacing(dp(4), 1f);
        content.addView(placeholder);

        scroll.addView(content);
        panelView.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(190)));

        Button reload = new Button(context);
        reload.setText("重载游戏");
        reload.setAllCaps(false);
        reload.setTextColor(0xFFE8D9A0);
        reload.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        reload.setBackground(roundRect(0xFF2A2F38, 0xFF4A505C, 1, 10));
        reload.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (FloatingPanel.this.webView != null) {
                    FloatingPanel.this.webView.reload();
                }
            }
        });
        LinearLayout.LayoutParams reloadParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        reloadParams.topMargin = dp(10);
        panelView.addView(reload, reloadParams);

        logView = new TextView(context);
        logView.setTextColor(0xFF7C828E);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        logView.setPadding(0, dp(8), 0, 0);
        logView.setText("就绪");
        panelView.addView(logView);

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                dp(300), FrameLayout.LayoutParams.WRAP_CONTENT);
        panelParams.gravity = Gravity.CENTER;
        addView(panelView, panelParams);

        // ---------- 悬浮按钮 ----------
        handle = new TextView(context);
        handle.setText("剑");
        handle.setTextColor(0xFFE8D9A0);
        handle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        handle.setGravity(Gravity.CENTER);
        handle.setBackground(roundRect(0xE61B1B1B, 0xFFC8A45C, 1, 26));
        handle.setElevation(dp(10));
        addView(handle, new FrameLayout.LayoutParams(dp(52), dp(52)));

        handle.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (!dragging && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                            dragging = true;
                        }
                        if (dragging) {
                            float nx = clamp(startX + dx, 0, getWidth() - v.getWidth());
                            float ny = clamp(startY + dy, 0, getHeight() - v.getHeight());
                            v.setX(nx);
                            v.setY(ny);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (!dragging) {
                            togglePanel();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });

        post(new Runnable() {
            @Override
            public void run() {
                if (getWidth() == 0) {
                    post(this);
                    return;
                }
                handle.setX(getWidth() - handle.getWidth() - dp(12));
                handle.setY(dp(96));
            }
        });
    }

    public boolean isPanelOpen() {
        return panelView.getVisibility() == View.VISIBLE;
    }

    public void closePanel() {
        panelView.setVisibility(View.GONE);
    }

    private void togglePanel() {
        if (panelView.getVisibility() == View.VISIBLE) {
            panelView.setVisibility(View.GONE);
        } else {
            panelView.setVisibility(View.VISIBLE);
        }
    }

    public void appendLog(final String message) {
        post(new Runnable() {
            @Override
            public void run() {
                String old = logView.getText().toString();
                if (old.length() > 400) {
                    old = old.substring(old.length() - 400);
                }
                logView.setText(old + "\n" + message);
            }
        });
    }

    private static float clamp(float value, float min, float max) {
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private GradientDrawable roundRect(int fill, int stroke, int strokeWidthDp, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (strokeWidthDp > 0) {
            d.setStroke(dp(strokeWidthDp), stroke);
        }
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
