package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.webkit.WebViewCompat;

import com.silverback.carman.databinding.DialogFullScreenBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class FullSizeDialogUtil extends DialogFragment {

    private static FullSizeDialogUtil dialogUtil;
    private DialogFullScreenBinding binding;
    private String title;
    private String content;
    private boolean isHTML;

    public static FullSizeDialogUtil getInstance(String title, String content, boolean isHtml) {

        if(dialogUtil == null) dialogUtil = new FullSizeDialogUtil();

        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("content", content);
        args.putBoolean("isHtml", isHtml);
        dialogUtil.setArguments(args);

        return dialogUtil;
    }

    public FullSizeDialogUtil() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.isHTML = requireArguments().getBoolean("isHtml");
        this.title = requireArguments().getString("title");
        this.content = requireArguments().getString("content");

        PackageInfo webViewPackageInfo = WebViewCompat.getCurrentWebViewPackage(getContext());
        Log.d("MY_APP_TAG", "WebView version: " + webViewPackageInfo.versionName);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = DialogFullScreenBinding.inflate(inflater, container, false);
        binding.tvTitle.setText(title);

        if(isHTML) {
            binding.webviewContent.setBackgroundColor(Color.argb(1, 0, 0 ,0));
            binding.webviewContent.getSettings().setJavaScriptEnabled(true);
            //String encodedHtml = Base64.encodeToString(content.getBytes(), Base64.NO_PADDING);
            binding.webviewContent.loadData(content, "text/html", null);
            //binding.webviewContent.loadUrl("http://m.naver.com");
            binding.webviewContent.setWebViewClient(new WebViewClient() {
                public void onPageFinished(WebView view, String url) {
                    binding.webviewContent.setVisibility(View.VISIBLE);
                    binding.tvContent.setVisibility(View.GONE);
                }
            });

            //binding.viewswitcher.setDisplayedChild(1);

        } else {
            binding.webviewContent.setVisibility(View.GONE);
            binding.tvContent.setVisibility(View.VISIBLE);
            binding.tvContent.setText(content);
            binding.tvContent.setMovementMethod(ScrollingMovementMethod.getInstance());
            //binding.viewswitcher.setDisplayedChild(0);
        }

        binding.imgviewClose.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putBoolean("confirm", true);
            getParentFragmentManager().setFragmentResult("fullSizeDialog", result);
            binding.tvContent.setVisibility(View.GONE);
            binding.webviewContent.setVisibility(View.GONE);
            this.dismiss();
        });

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireContext(), android.R.style.Theme_Material_NoActionBar_Fullscreen);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
