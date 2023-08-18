package com.silverback.carman.dialogs;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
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

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = DialogFullScreenBinding.inflate(inflater, container, false);
        binding.tvTitle.setText(title);
        if(isHTML) {
            binding.layoutTextview.setVisibility(View.GONE);
            binding.layoutWebview.setVisibility(View.VISIBLE);
            binding.webviewContent.loadUrl(content);
            binding.btnWebview.setOnClickListener(v -> closeFullSizeDialog());
        } else {
            binding.layoutWebview.setVisibility(View.GONE);
            binding.layoutTextview.setVisibility(View.VISIBLE);
            binding.tvContent.setText(content);
            binding.btnTextview.setOnClickListener(v -> closeFullSizeDialog());
        }

        binding.imgviewClose.setOnClickListener(v -> closeFullSizeDialog());
        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void closeFullSizeDialog() {
        Bundle result = new Bundle();
        result.putBoolean("confirm", true);
        getParentFragmentManager().setFragmentResult("fullSizeDialog", result);
        this.dismiss();
    }
}
