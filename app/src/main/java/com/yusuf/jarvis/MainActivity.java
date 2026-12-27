package com.yusuf.jarvis;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int REQ_AUDIO = 101;
    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
                }
            }

            webView = new WebView(this);
            setContentView(webView);

            WebSettings s = webView.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }

            webView.addJavascriptInterface(new JarvisBridge(), "AndroidJarvis");

            webView.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onPermissionRequest(final PermissionRequest request) {
                    runOnUiThread(() -> request.grant(request.getResources()));
                }
            });

            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                    String html = "<html><body style='background:#111;color:#eee;padding:24px'>"
                            + "<h3>Jarvis Hazir</h3>"
                            + "<p>Sunucu: " + failingUrl + "</p>"
                            + "<p>Hata: " + description + "</p>"
                            + "</body></html>";
                    view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
                }
            });

            webView.loadUrl("http://127.0.0.1:8765");
        } catch (Throwable e) {
            TextView tv = new TextView(this);
            tv.setText(Log.getStackTraceString(e));
            tv.setTextIsSelectable(true);
            tv.setPadding(32, 32, 32, 32);
            setContentView(tv);
        }
    }

    public class JarvisBridge {
        @JavascriptInterface
        public void sendVoice(final String message) {
            new Thread(() -> {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL("http://127.0.0.1:8765/api/chat");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(30000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                    String body = "{\"message\":\"" + escapeJson(message) + "\"}";
                    byte[] out = body.getBytes(StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(out.length);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(out);
                    }

                    int code = conn.getResponseCode();
                    InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                    StringBuilder sb = new StringBuilder();
                    if (is != null) {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                    }

                    final String raw = sb.toString();
                    runOnUiThread(() -> {
                        String js = "if (window.__jarvisNativeReply) { window.__jarvisNativeReply("
                                + jsString(message) + ", " + jsString(raw) + "); }";
                        webView.evaluateJavascript(js, null);
                    });
                } catch (Throwable e) {
                    final String err = e.getMessage() != null ? e.getMessage() : e.toString();
                    runOnUiThread(() -> {
                        String js = "if (window.__jarvisNativeError) { window.__jarvisNativeError("
                                + jsString(err) + "); }";
                        webView.evaluateJavascript(js, null);
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }).start();
        }

        private String escapeJson(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
        }

        private String jsString(String s) {
            return "\"" + escapeJson(s) + "\"";
        }
    }
}
