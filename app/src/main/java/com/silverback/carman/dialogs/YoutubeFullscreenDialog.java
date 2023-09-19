package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogYoutubeFullscreenBinding;
import com.silverback.carman.utils.CustomWebChromeClient;

import java.util.Objects;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link YoutubeFullscreenDialog#newInstance} factory method to
 * create an instance of this fragment.
 */
public class YoutubeFullscreenDialog extends DialogFragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private CustomWebChromeClient webChromeClient;
    private DialogYoutubeFullscreenBinding binding;
    private WebView webView;

    // TODO: Rename and change types of parameters
    private String vid;
    private String mParam2;

    public YoutubeFullscreenDialog() {
        // Required empty public constructor
    }

    public static YoutubeFullscreenDialog newInstance(String vid) {
        YoutubeFullscreenDialog fragment = new YoutubeFullscreenDialog();
        Bundle args = new Bundle();
        //args.putInt("webViewId", webView.getId());
        args.putString("vid", vid);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            vid = getArguments().getString("vid");
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null) {
            int width = ViewGroup.LayoutParams.MATCH_PARENT;
            int height = ViewGroup.LayoutParams.MATCH_PARENT;
            Objects.requireNonNull(dialog.getWindow()).setLayout(width, height);

        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = DialogYoutubeFullscreenBinding.inflate(inflater, container, false);
        webView = binding.webView;

        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(webChromeClient);

        String htmlData = CustomWebChromeClient.getHTMLData(vid);
        webView.loadData(htmlData, "text/html", "utf-8");

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireContext(), android.R.style.Theme_Material_NoActionBar_Fullscreen);
    }

}