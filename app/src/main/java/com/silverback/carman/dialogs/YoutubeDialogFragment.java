package com.silverback.carman.dialogs;

import android.app.Activity;
import android.app.Dialog;
import android.content.pm.ActivityInfo;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowMetrics;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogYoutubeFullscreenBinding;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;

public class YoutubeDialogFragment extends  DialogFragment {

    private String videoId;
    private DialogYoutubeFullscreenBinding binding;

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

    //@SuppressWarnings({"setJavaScriptEnabled", "deprecation"})
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup parent, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.dialog_youtube_fullscreen, parent, false);
        YouTubePlayerView ytView = (YouTubePlayerView)view.findViewById(R.id.youtube_player_view);

        getLifecycle().addObserver(ytView);
        ytView.setEnableAutomaticInitialization(false);

        YouTubePlayerListener ytListener = new AbstractYouTubePlayerListener() {
            @Override
            public void onReady(@NonNull YouTubePlayer youTubePlayer) {
                super.onReady(youTubePlayer);
                youTubePlayer.loadVideo(videoId, 0);
                //youTubePlayer.toggleFullscreen();
            }
        };

        ytView.addFullscreenListener(new FullscreenListener() {
            @Override
            public void onEnterFullscreen(@NonNull View view, @NonNull Function0<Unit> function0) {

            }

            @Override
            public void onExitFullscreen() {

            }
        });

        ytView.initialize(ytListener, true);



//        WebView webview = youtubeView.findViewById(R.id.webview);
//        FrameLayout frameLayout = youtubeView.findViewById(R.id.frameLayout);
//        YoutubeWebChromeClient webChromeClient = new YoutubeWebChromeClient(webview, frameLayout);
//
//        webview.setBackgroundColor(0);
//        webview.getSettings().setJavaScriptEnabled(true);
//        webview.getSettings().setMediaPlaybackRequiresUserGesture(false);
//        webview.setWebViewClient(new WebViewClient(){
//            @Override
//            public void onPageFinished(WebView webview, String url) {
//                webview.setWebChromeClient(webChromeClient);
//            }
//        });

        DisplayMetrics metrics = requireContext().getResources().getDisplayMetrics();
        int width;
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics windowMetrics = requireActivity().getWindowManager().getCurrentWindowMetrics();
            Insets insets = windowMetrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars());

            int pxWidth = windowMetrics.getBounds().width() - insets.left - insets.right;
            float density = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ?
                    windowMetrics.getDensity() : metrics.density;
            width = (int)(pxWidth / density);
        } else width = (int) (metrics.widthPixels / metrics.density);

        int height = (width * 9) / 16 ;

//        String htmlData = getHTMLData(videoId, width, height);
//        webview.loadData(htmlData, "text/html", "utf-8");

        return view;
    }


    @SuppressWarnings("deprecation")
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireActivity(), android.R.style.Theme_Material_NoActionBar_Fullscreen){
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
