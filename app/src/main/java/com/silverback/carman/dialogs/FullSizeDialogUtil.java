package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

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

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = DialogFullScreenBinding.inflate(inflater, container, false);
        binding.tvTitle.setText(title);

        if(isHTML) {
            binding.webviewContent.loadUrl(content);
            binding.viewswitcher.setDisplayedChild(1);

//            binding.webviewContent.setWebViewClient(new WebViewClient(){
//                public void onPageFinished(WebView webView, String url){
//                    binding.viewswitcher.setDisplayedChild(1);
//                }
//            });

        } else {
            binding.tvContent.setText(content);
            binding.tvContent.setMovementMethod(ScrollingMovementMethod.getInstance());
            binding.viewswitcher.setDisplayedChild(0);
        }

        binding.imgviewClose.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putBoolean("confirm", true);
            getParentFragmentManager().setFragmentResult("fullSizeDialog", result);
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
