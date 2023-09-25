package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;



public class YoutubeDialogFragment extends DialogFragment {

    private WebView webView;
    public YoutubeDialogFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup parent, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.dialog_youtube_fullscreen, parent, false);
        FrameLayout frameLayout = view.findViewById(R.id.frameLayout_youtube);

        return view;

    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireActivity(), android.R.style.Theme_Material_NoActionBar_Fullscreen) {
            @Override
            public void onBackPressed() {
                dismiss();
            }
        };

    }


}
