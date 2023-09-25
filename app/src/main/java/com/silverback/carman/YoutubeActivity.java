package com.silverback.carman;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.activity.result.ActivityResultCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.CustomWebChromeClient;

public class YoutubeActivity extends AppCompatActivity {

    private static final LoggingHelper log = LoggingHelperFactory.create(YoutubeActivity.class);

    private WebView webView;

    @SuppressLint("setJavaScriptenabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_youtube);

        String vid = getIntent().getStringExtra("vid");
        CustomWebChromeClient webChromeClient = new CustomWebChromeClient(YoutubeActivity.this);
        webView = findViewById(R.id.webview);
        webView.setBackgroundColor(0);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(webChromeClient);

        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        int width = (int)(metrics.widthPixels / metrics.density);
        int height = (width * 9) / 16 ;

        String htmlData = CustomWebChromeClient.getHTMLData(vid, width, height);
        webView.loadData(htmlData, "text/html", "utf-8");
    }

    @Override
    public void onBackPressed() {
        log.i("onBackPressed");
        Intent resultIntent = new Intent();
        resultIntent.putExtra("youtube", true);
        setResult(RESULT_OK, resultIntent);

        if(webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}