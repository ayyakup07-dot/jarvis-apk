package com.Yusuf.Jarvis;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            WebView webView = new WebView(this);
            setContentView(webView);

            WebSettings s = webView.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);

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
}
