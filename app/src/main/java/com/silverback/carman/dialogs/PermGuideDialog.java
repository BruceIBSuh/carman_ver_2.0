package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.databinding.DialogFullScreenBinding;

public class PermGuideDialog extends DialogFragment {

    private DialogFullScreenBinding binding;
    private final String title;
    private final String content;

    public PermGuideDialog(String title, String content) {
        this.title = title;
        this.content = content;
        setCancelable(false);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        binding = DialogFullScreenBinding.inflate(inflater, null, false);

        binding.tvTitle.setText(title);
        binding.tvContent.setText(content);
        binding.btnConfirm.setOnClickListener(btn -> {
            Bundle result = new Bundle();
            result.putBoolean("confirm", true);
            getParentFragmentManager().setFragmentResult("permission", result);
            this.dismiss();
        });

        builder.setView(binding.getRoot()).create();
        return builder.create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
