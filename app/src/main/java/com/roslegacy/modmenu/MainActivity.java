package com.roslegacy.modmenu;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.graphics.Color;
import android.widget.Toast;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(8,11,16));
        getWindow().setNavigationBarColor(Color.rgb(8,11,16));

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new GameBridge(), "Android");
        webView.setWebViewClient(new WebViewClient());
        webView.setBackgroundColor(Color.rgb(8,11,16));

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    public class GameBridge {
        @JavascriptInterface
        public void launchGame() {
            runOnUiThread(() -> {
                Intent intent = getPackageManager()
                    .getLaunchIntentForPackage("com.roslegacy.prod");

                if (intent != null) {
                    startActivity(intent);
                } else {
                    Toast.makeText(
                        MainActivity.this,
                        "ROS Legacy is not installed",
                        Toast.LENGTH_LONG
                    ).show();
                }
            });
        }
    }
}
