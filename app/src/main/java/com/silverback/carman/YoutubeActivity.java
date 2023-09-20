package com.silverback.carman;

import androidx.appcompat.app.AppCompatActivity;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import com.silverback.carman.databinding.ActivityYoutubeBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.CustomWebChromeClient;

public class YoutubeActivity extends AppCompatActivity {

    private WebView webView;

    @SuppressLint("setJavaScriptenabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_youtube);

        String vid = getIntent().getStringExtra("vid");
        CustomWebChromeClient webChromeClient = new CustomWebChromeClient(YoutubeActivity.this);
        webView = findViewById(R.id.webview);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(webChromeClient);

        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        int width = (int)(metrics.widthPixels / metrics.density);
        int height = (int)((width * 9) / 16);

        String htmlData = CustomWebChromeClient.getHTMLData(vid, width, height);
        webView.loadData(htmlData, "text/html", "utf-8");
    }

    @Override
    public void onBackPressed() {
        if(webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}