package com.yongye.sword;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * 负责两件事：
 * 1) 把 https://game.local 下的请求映射到 APK 内置的 assets/www 资源，实现完全离线。
 * 2) 在原生层拦截游戏内置的存档上传 / 下载接口，返回无害的本地响应，
 *    避免存档数据外流以及被服务器判定异常，同时不会触发游戏的"连接失败刷新"逻辑。
 */
public class GameWebViewClient extends WebViewClient {

    private static final String ASSET_ROOT = "www";

    private final MainActivity activity;

    GameWebViewClient(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        Uri uri = request.getUrl();
        // 只允许内置游戏域名，其余跳转一律留在应用内处理。
        return uri == null || !MainActivity.GAME_HOST.equalsIgnoreCase(uri.getHost());
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        Uri uri = request.getUrl();
        if (uri == null || uri.getHost() == null) {
            return empty();
        }

        String host = uri.getHost().toLowerCase();
        String path = uri.getPath() == null ? "/" : uri.getPath();

        if (MainActivity.GAME_HOST.equals(host)) {
            return serveAsset(path);
        }

        // 游戏自带的存档服务域名：原生层直接拦截。
        if (host.contains("51324snhdk.asia")) {
            if (path.contains("autoupload")) {
                return json("{}");
            }
            if (path.contains("ybjdownload1")) {
                return json("{\"download\":\"error\"}");
            }
            return json("{\"upload\":true}");
        }

        // 其它任何外部资源都不放行，保证离线与隐私。
        return empty();
    }

    private WebResourceResponse serveAsset(String path) {
        if ("/".equals(path) || path.isEmpty()) {
            path = "/index.html";
        }
        String assetPath = ASSET_ROOT + path;
        try {
            InputStream in = activity.getAssets().open(assetPath);
            return new WebResourceResponse(mimeOf(path), "utf-8", in);
        } catch (IOException e) {
            return notFound();
        }
    }

    private static String mimeOf(String path) {
        String p = path.toLowerCase();
        if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html";
        if (p.endsWith(".js") || p.endsWith(".mjs")) return "application/javascript";
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".json")) return "application/json";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".ico")) return "image/x-icon";
        if (p.endsWith(".woff2")) return "font/woff2";
        if (p.endsWith(".woff")) return "font/woff";
        if (p.endsWith(".ttf")) return "font/ttf";
        return "application/octet-stream";
    }

    private static WebResourceResponse json(String body) {
        return new WebResourceResponse("application/json", "utf-8",
                new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }

    private static WebResourceResponse empty() {
        return new WebResourceResponse("text/plain", "utf-8",
                new ByteArrayInputStream(new byte[0]));
    }

    private static WebResourceResponse notFound() {
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                null, new ByteArrayInputStream(new byte[0]));
    }
}
