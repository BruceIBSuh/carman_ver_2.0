package com.silverback.carman.utils;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.View;

import androidx.fragment.app.DialogFragment;

import java.util.List;

/**
 * Class responsible for changing the view from full screen to non-full screen and vice versa.
 *
 * @author Pierfrancesco Soffritti
 */
public class YouTubeFullScreenHelper {

    private final Context context;
    private final List<View> viewList;

    public YouTubeFullScreenHelper(Context context, List<View> viewList) {
        this.context = context;
        this.viewList = viewList;
    }

    public void enterFullscreen() {
        Log.d("YouTubeFullScreenHelper", "enterFullScreen");
//        View decorView = ((Activity)context).getWindow().getDecorView();
//        hideSystemUi(decorView);

        for (View view : viewList) {
            view.setVisibility(View.GONE);
            view.invalidate();
        }
    }

    public void exitFullscreen() {
//        View decorView = ((Activity)context).getWindow().getDecorView();
//        showSystemUi(decorView);

        for (View view : viewList) {
            view.setVisibility(View.VISIBLE);
            view.invalidate();
        }
    }

//    private void hideSystemUi(View mDecorView) {
//        mDecorView.setSystemUiVisibility(
//                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
//                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
//                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
//                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
//                        | View.SYSTEM_UI_FLAG_FULLSCREEN
//                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
//    }
//
//    private void showSystemUi(View mDecorView) {
//        mDecorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
//    }
}