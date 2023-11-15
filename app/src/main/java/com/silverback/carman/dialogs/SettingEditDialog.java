package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.databinding.DialogSettingPreferenceBinding;
import com.silverback.carman.utils.NumberTextWatcher;

public class SettingEditDialog extends DialogFragment {

    private DialogSettingPreferenceBinding binding;
    private final String title;
    private final String summary;
    private final int inputType;


    public SettingEditDialog(String title, String summary, int inputType) {
        this.title = title;
        this.summary = summary.replace("km", "").trim();
        this.inputType = inputType;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        setCancelable(true);

        binding = DialogSettingPreferenceBinding.inflate(getLayoutInflater());
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog alertDialog = builder.setView(binding.getRoot()).create();
        alertDialog.show();

        binding.tvTitle.setText(title);
        binding.etPrefValue.setText(summary);
        binding.etPrefValue.requestFocus();
        binding.etPrefValue.setSelection(summary.length());
        binding.etPrefValue.setOnClickListener(view -> binding.etPrefValue.getText().clear());
        binding.btnConfirm.setOnClickListener(btn -> updatePreference());

        if(inputType == InputType.TYPE_CLASS_NUMBER) {
            binding.etPrefValue.setInputType(InputType.TYPE_CLASS_NUMBER);
            binding.etPrefValue.addTextChangedListener(new NumberTextWatcher(binding.etPrefValue));
        }
        return alertDialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void updatePreference() {
        Bundle result = new Bundle();
        String value;
        if(TextUtils.isEmpty(binding.etPrefValue.getText())) value = summary;
        else value = binding.etPrefValue.getText().toString();

        result.putString("summary", value.trim());
        getParentFragmentManager().setFragmentResult("preference", result);
        dismiss();
    }
}
