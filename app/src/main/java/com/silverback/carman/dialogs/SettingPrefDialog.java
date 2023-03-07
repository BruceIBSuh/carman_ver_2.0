package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.InputType;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingCarnameBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.NumberTextWatcher;

import java.text.DecimalFormat;

public class SettingPrefDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingPrefDialog.class);

    private DialogSettingCarnameBinding binding;
    private NumberTextWatcher numberTextWatcher;
    private final String title;
    private final String summary;
    private final int inputType;


    public SettingPrefDialog(String title, String summary, int inputType) {
        this.title = title;
        this.summary = summary;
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

        binding = DialogSettingCarnameBinding.inflate(getLayoutInflater());
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog alertDialog = builder.setView(binding.getRoot())
                //.setTitle(carName)
                //.setPositiveButton(getString(R.string.dialog_btn_confirm), (dlg, which) -> updatePreference())
                //.setNegativeButton(getString(R.string.dialog_btn_cancel), (dlg, which) -> dismiss())
                .create();

        binding.tvTitle.setText(title);
        binding.etPrefValue.setText(summary);

        if(inputType == InputType.TYPE_CLASS_NUMBER) {
            log.i("number decimal: %s", summary);
            binding.etPrefValue.setInputType(InputType.TYPE_CLASS_NUMBER);
            binding.etPrefValue.setSelection(binding.etPrefValue.length());
            binding.etPrefValue.setOnClickListener(v -> binding.etPrefValue.setText(""));
            binding.etPrefValue.addTextChangedListener(new NumberTextWatcher(binding.etPrefValue));

        }

        binding.etPrefValue.setOnClickListener(view -> binding.etPrefValue.getText().clear());
        binding.btnConfirm.setOnClickListener(btn -> updatePreference());
        alertDialog.show();

        return alertDialog;
    }

    private void updatePreference() {
        Bundle result = new Bundle();
        result.putString("value", binding.etPrefValue.getText().toString().trim());
        getParentFragmentManager().setFragmentResult("preference", result);
        dismiss();
    }
}
