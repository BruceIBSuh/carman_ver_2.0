package com.silverback.carman.dialogs;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import com.silverback.carman.R;

public class YoutubeDialogFragment extends DialogFragment {

    private String videoId;

    public static YoutubeDialogFragment getInstance(String videoId) {
        YoutubeDialogFragment youtubeDialogFragment = new YoutubeDialogFragment();
        Bundle args = new Bundle();
        args.putString("videoId", videoId);
        youtubeDialogFragment.setArguments(args);
        return youtubeDialogFragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.videoId = requireArguments().getString("videoId");
    }

    @SuppressLint("setJavaScriptEnabled")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup parent, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.dialog_youtube_fullscreen, parent, false);
        WebView webview = view.findViewById(R.id.webview);
        FrameLayout frameLayout = view.findViewById(R.id.frameLayout);
        YoutubeWebChromeClient webChromeClient = new YoutubeWebChromeClient(webview, frameLayout);
        
        webview.setBackgroundColor(0);
        webview.getSettings().setJavaScriptEnabled(true);
        //webview.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        webview.getSettings().setMediaPlaybackRequiresUserGesture(false);
        webview.setWebViewClient(new WebViewClient(){
            @Override
            public void onPageFinished(WebView webview, String url) {
                webview.setWebChromeClient(webChromeClient);
            }
        });

        //webview.setWebChromeClient(webChromeClient);

        DisplayMetrics metrics = new DisplayMetrics();
        requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);
        int width = (int)(metrics.widthPixels / metrics.density);
        int height = (width * 9) / 16 ;

        String htmlData = getHTMLData(videoId, width, height);
        webview.loadData(htmlData, "text/html", "utf-8");

        return view;

    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireActivity(), android.R.style.Theme_Material_NoActionBar_Fullscreen) {
            @Override
            public void onBackPressed() {
                getParentFragmentManager().setFragmentResult("youtube", new Bundle());
                dismiss();
            }
        };
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    private class YoutubeWebChromeClient extends WebChromeClient {
        private final FrameLayout frameLayout;
        private final WebView webview;
        private WebChromeClient.CustomViewCallback customViewCallback;
        private View customView;
        private int originalOrientation;

        public YoutubeWebChromeClient(WebView webview, FrameLayout frameLayout) {
            this.webview = webview;
            this.frameLayout = frameLayout;
        }

        @Override
        public void onHideCustomView() {
            if(customView == null) return;
            frameLayout.removeView(customView);
            customView = null;
            customViewCallback.onCustomViewHidden();
            webview.setVisibility(View.VISIBLE);
            frameLayout.setVisibility(View.GONE);
            requireActivity().setRequestedOrientation(originalOrientation);
        }

        @Override
        public void onShowCustomView(View view, WebChromeClient.CustomViewCallback callback) {
            if(customView != null) {
                onHideCustomView();
                return;
            }

            customView = view;
            originalOrientation = requireActivity().getRequestedOrientation();
            customViewCallback = callback;

            DisplayMetrics metrics = new DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);

            webview.setVisibility(View.GONE);
            frameLayout.setVisibility(View.VISIBLE);
            frameLayout.addView(customView, new FrameLayout.LayoutParams(-1, -1));
            requireActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        }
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
                "            'playsinline': 1, \n" +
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
                "          setTimeout(stopVideo, 1200000);\n" +
                "          done = true;\n" +
                "        }\n" +
                "      }\n" +
                "      function stopVideo() {\n" +
                "        player.stopVideo();" +
                "      }\n" +
                "    </script>\n" +
                "  </body>\n" +
                "</html>";
    }

}
