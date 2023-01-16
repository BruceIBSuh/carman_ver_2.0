package com.silverback.carman.dialogfragments;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.databinding.DialogFullScreenBinding;

public class FullSizeDialogUtil extends DialogFragment {
    //public static final int DIALOG_CLOSE = 0;
    private static FullSizeDialogUtil dialogUtil;
    private String title;
    private String content;

    public static FullSizeDialogUtil getInstance(String title, String content) {
        if(dialogUtil == null) dialogUtil = new FullSizeDialogUtil();

        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("content", content);
        dialogUtil.setArguments(args);

        return dialogUtil;
    }

    public FullSizeDialogUtil() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.title = requireArguments().getString("title");
        this.content = requireArguments().getString("content");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        DialogFullScreenBinding binding = DialogFullScreenBinding.inflate(inflater, container, false);
        binding.tvTitle.setText(title);
        binding.tvContent.setText(content);

        binding.imgbtnCloseDialog.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putInt("resultKey", 0);
            getParentFragmentManager().setFragmentResult("reqDialog", result);
            this.dismiss();
        });

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        /*
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
         */
    }

    public void setTitleContent(String title, String content) {
        this.title = title;
        this.content = content;

    }

}
