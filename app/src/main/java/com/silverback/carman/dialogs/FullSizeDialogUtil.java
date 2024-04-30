package com.silverback.carman.dialogs;


import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.os.Build;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.BlendModeColorFilterCompat;
import androidx.core.graphics.BlendModeCompat;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogFullScreenBinding;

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
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = DialogFullScreenBinding.inflate(inflater, container, false);
        binding.tvTitle.setText(title);

        if(isHTML) {
            binding.progbarFooter.setVisibility(View.VISIBLE);

            ColorFilter colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                    ContextCompat.getColor(requireContext(), android.R.color.holo_blue_dark),
                    BlendModeCompat.SRC_ATOP);
            binding.progbarFooter.getIndeterminateDrawable().setColorFilter(colorFilter);

            binding.webviewContent.setBackgroundColor(Color.argb(1, 0, 0 ,0));
            binding.webviewContent.loadData(content, "text/html;charset=utf-8", "UTF-8");
            binding.webviewContent.setWebViewClient(new WebViewClient() {
                public void onPageFinished(WebView view, String url) {
                    binding.webviewContent.setVisibility(View.VISIBLE);
                    binding.tvContent.setVisibility(View.GONE);
                    binding.progbarFooter.setVisibility(View.GONE);
                }
            });

            binding.webviewContent.getSettings().setJavaScriptEnabled(true);
            binding.webviewContent.setWebChromeClient(new CustomWebChromeClient(requireContext()));

        } else {
            binding.webviewContent.setVisibility(View.GONE);
            binding.tvContent.setVisibility(View.VISIBLE);
            binding.tvContent.setText(content);
            binding.tvContent.setMovementMethod(ScrollingMovementMethod.getInstance());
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

    private static class CustomWebChromeClient extends WebChromeClient {
        final String email = "carman.manager@gmail.com";
        Context context;
        AlertDialog dialog;
        ClipboardManager clipboardManager;

        CustomWebChromeClient(Context context) {
            this.context = context;
            this.clipboardManager = (ClipboardManager)context.getSystemService(Context.CLIPBOARD_SERVICE);
        }

        @Override
        public boolean onJsAlert(WebView view, String url, String message, final android.webkit.JsResult result) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("", email));
            if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                if(dialog == null) {
                    dialog = new AlertDialog.Builder(context)
                            .setMessage(String.format(context.getString(R.string.main_footer_copy_email), email))
                            .setPositiveButton(android.R.string.ok, (dialogInterface, i) -> {
                                clipboardManager.setPrimaryClip(ClipData.newPlainText("", email));
                                result.confirm();
                                dialog.dismiss();
                                dialog = null;
                            })
                            .setCancelable(false)
                            .create();
                    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                }
                dialog.show();

            } else result.confirm();

            return true;
        }
    }
}
