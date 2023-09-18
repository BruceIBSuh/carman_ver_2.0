package com.silverback.carman.utils;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.widget.FrameLayout;

import com.silverback.carman.BoardActivity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class CustomWebChromeClient extends WebChromeClient {

    private static final LoggingHelper log = LoggingHelperFactory.create(CustomWebChromeClient.class);

    private WebChromeClient.CustomViewCallback callback;
    private FrameLayout.LayoutParams params;
    private Activity activity;
    private ViewGroup content;
    private ViewGroup parent;
    private View customView;
    private int originalOrientation;

    public CustomWebChromeClient(ViewGroup parent, ViewGroup content) {
        params= new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        this.activity = ((Activity)parent.getContext());
        this.parent = parent;
        this.content = content;
    }

    @Override
    public void onHideCustomView() {
        if(customView == null) return;
        parent.removeView(customView);
        parent.setVisibility(View.GONE);
        content.setVisibility(View.VISIBLE);
        customView = null;
    }

    @Override
    public void onShowCustomView(View view, WebChromeClient.CustomViewCallback callback) {
        log.i("onShowCustomView: %s", view);
        if(customView != null) {
            onHideCustomView();
            return;
        }

        view.setLayoutParams(params);
        customView = view;
        originalOrientation = activity.getRequestedOrientation();
        this.callback = callback;

        parent.addView(customView, params);
        parent.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);

        log.i("screen orientation: %s", originalOrientation);

        activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        activity.getWindow().getDecorView().setSystemUiVisibility(View.VISIBLE);
    }

    public String getHTMLData(String id) {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "  <body>\n" +
                "    <div id=\"player\"></div>\n" +
                "\n" +
                "    <script>\n" +
                "      var tag = document.createElement('script');\n" +
                "\n" +
                "      tag.src = \"https://www.youtube.com/iframe_api\";\n" +
                "      var firstScriptTag = document.getElementsByTagName('script')[0];\n" +
                "      firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);\n" +
                "\n" +
                "      var player;\n" +
                "      function onYouTubeIframeAPIReady() {\n" +
                "        player = new YT.Player('player', {\n" +
                "          height: '250',\n" +
                "          width: '380',\n" +
                "          videoId:'" + id + "',\n" +
                "          playerVars: {\n" +
                "            'playsinline': 1\n" +
                "          },\n" +
                "          events: {\n" +
                "            'onReady': onPlayerReady,\n" +
                "            'onStateChange': onPlayerStateChange\n" +
                "          }\n" +
                "        });\n" +
                "      }\n" +
                "\n" +
                "      function onPlayerReady(event) {\n" +
                "        event.target.playVideo();\n" +
                "      }\n" +
                "\n" +
                "      var done = false;\n" +
                "      function onPlayerStateChange(event) {\n" +
                "        if (event.data == YT.PlayerState.PLAYING && !done) {\n" +
                "          setTimeout(stopVideo, 20000);\n" +
                "          done = true;\n" +
                "        }\n" +
                "      }\n" +
                "      function stopVideo() {\n" +
                "        player.stopVideo();\n" +
                "      }\n" +
                "    </script>\n" +
                "  </body>\n" +
                "</html>";
    }
}
