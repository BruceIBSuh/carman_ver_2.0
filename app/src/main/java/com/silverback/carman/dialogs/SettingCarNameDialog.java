package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingCarnameBinding;

public class SettingCarNameDialog extends DialogFragment {

    private DialogSettingCarnameBinding binding;
    private final String carName;

    public SettingCarNameDialog(String carName) {
        this.carName = carName;

    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        binding = DialogSettingCarnameBinding.inflate(getLayoutInflater());
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog alertDialog = builder.setView(binding.getRoot())
                //.setTitle(carName)
                .setPositiveButton(getString(R.string.dialog_btn_confirm), (dlg, which) -> updateCarName())
                .setNegativeButton(getString(R.string.dialog_btn_cancel), (dlg, which) -> dismiss())
                .create();

        binding.etCarName.setText(carName);
        binding.etCarName.requestFocus();
        binding.etCarName.setSelection(carName.length());
        binding.etCarName.setOnClickListener(view -> binding.etCarName.getText().clear());

        alertDialog.show();

        return alertDialog;
    }

    private void updateCarName() {
        Bundle result = new Bundle();
        result.putString("nickname", binding.etCarName.getText().toString().trim());
        getParentFragmentManager().setFragmentResult("carNameDlg", result);

    }
}
