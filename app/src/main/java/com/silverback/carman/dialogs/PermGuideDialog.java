package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.databinding.DialogFullScreenBinding;
import com.silverback.carman.databinding.DialogPermGuideBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class PermGuideDialog extends DialogFragment {

    private DialogPermGuideBinding binding;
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
        binding = DialogPermGuideBinding.inflate(inflater, null, false);

        binding.tvPermTitle.setText(title);
        binding.tvGuideContent.setText(content);
        binding.btnExit.setOnClickListener(btn -> {
            Bundle result = new Bundle();
            result.putBoolean("confirm", true);
            getParentFragmentManager().setFragmentResult("permission", result);
            this.dismiss();
        });

        builder.setView(binding.getRoot()).create();
        return builder.create();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
