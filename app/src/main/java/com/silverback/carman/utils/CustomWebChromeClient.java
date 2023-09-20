package com.silverback.carman.utils;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.widget.FrameLayout;

import androidx.fragment.app.DialogFragment;

import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class CustomWebChromeClient extends WebChromeClient {

    private final Activity activity;
    private final FrameLayout frameLayout;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private View customView;
    private int originalOrientation;

    public CustomWebChromeClient(Activity activity) {
        this.activity = activity;
        this.frameLayout = activity.findViewById(R.id.frameLayout);
    }

    @Override
    public void onHideCustomView() {

        if(customView == null) return;
        frameLayout.removeView(customView);
        customView = null;
        customViewCallback.onCustomViewHidden();

        activity.setRequestedOrientation(originalOrientation);
        activity.getWindow().getDecorView().setSystemUiVisibility(View.GONE);
    }

    @Override
    public void onShowCustomView(View view, WebChromeClient.CustomViewCallback callback) {
        if(customView != null) {
            onHideCustomView();
            return;
        }

        customView = view;
        originalOrientation = activity.getRequestedOrientation();
        customViewCallback = callback;

        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(metrics);

        frameLayout.addView(customView, new FrameLayout.LayoutParams(-1, -1));
        frameLayout.setVisibility(View.VISIBLE);
        activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        activity.getWindow().getDecorView().setSystemUiVisibility(View.VISIBLE);
    }



    public static String getHTMLData(String id, int width, int height) {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "  <head><meta name=\"viewport\" content=\"target-densityDpi=device-dpi\"/></head>\n" +
                "  <body style=\"margin:0;padding:0\">\n" +
                "    <div id=\"player\"></div>\n" +
                "    <script>\n" +
                "      var tag = document.createElement('script');\n" +
                "      tag.src = \"https://www.youtube.com/iframe_api\";\n" +
                "      var firstScriptTag = document.getElementsByTagName('script')[0];\n" +
                "      firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);\n" +
                "      var player;\n" +
                "      function onYouTubeIframeAPIReady() {\n" +
                "        player = new YT.Player('player', {\n" +
                "          height:'" + height + "',\n" +
                "          width: '" + width + "',\n" +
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
                "      function onPlayerReady(event) {\n" +
                "        event.target.playVideo();\n" +
                "      }\n" +
                "      var done = false;\n" +
                "      function onPlayerStateChange(event) {\n" +
                "        if (event.data == YT.PlayerState.PLAYING && !done) {\n" +
                "          setTimeout(stopVideo, 20000);\n" +
                "          done = true;\n" +
                "        }\n" +
                "      }\n" +
                "      function stopVideo() {\n" +
                "        player.stopVideo();\n" +
                "      }\n" + "" +
                "    </script>\n" +
                "  </body>\n" +
                "</html>";
    }
}
