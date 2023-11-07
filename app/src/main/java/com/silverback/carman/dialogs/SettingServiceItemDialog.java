package com.silverback.carman.dialogs;


import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingSvcitemBinding;
import com.silverback.carman.utils.Constants;

public class SettingServiceItemDialog extends DialogFragment {

    private AlertDialog dialog;
    private DialogSettingSvcitemBinding binding;
    private SharedPreferences mSettings;

    public SettingServiceItemDialog() {}


    @Override
    public void onStart() {
        super.onStart();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setVisibility(View.GONE);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setVisibility(View.GONE);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        assert mSettings != null;
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogSettingSvcitemBinding.inflate(requireActivity().getLayoutInflater());
        binding.etMileage.setOnFocusChangeListener((v, hasFocus) -> {
            if(!TextUtils.isEmpty(binding.etMileage.getText()) && !hasFocus) {
                String mileage = binding.etMileage.getText().toString().replace(",", "");
                String avgMileage = mSettings.getString(Constants.AVERAGE, "5000").replace(",", "");

                int average = Integer.parseInt(avgMileage);
                int period = Integer.parseInt(mileage);
                int month = (period / average) * 12;
                binding.etMonth.setText(String.valueOf(month));
            }
        });

        binding.btnAdd.setOnClickListener(v -> {
            if(TextUtils.isEmpty(binding.etItemName.getText())) {
                Snackbar.make(binding.getRoot(), "GasStationItem name required", Snackbar.LENGTH_SHORT).show();
                return;
            } else if(TextUtils.isEmpty(binding.etMileage.getText())) {
                binding.etMileage.setText(getString(R.string.value_zero));
                binding.etMonth.setText(getString(R.string.value_zero));
            } else if(TextUtils.isEmpty(binding.etMonth.getText())) {
                binding.etMonth.setText(getString(R.string.value_zero));
            }

            Bundle result = new Bundle();
            result.putString("name", binding.etItemName.getText().toString());
            result.putInt("mileage", Integer.parseInt(binding.etMileage.getText().toString()));
            result.putInt("month", Integer.parseInt(binding.etMonth.getText().toString()));
            getParentFragmentManager().setFragmentResult("serviceItem", result);

            dismiss();
        });

        binding.btnCancel.setOnClickListener(v -> dismiss());

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot());
        /*
        String confirm = getString(R.string.dialog_btn_confirm);
        String cancel = getString(R.string.dialog_btn_cancel);
        builder.setView(binding.getRoot()).setPositiveButton(confirm, (dialog, which) -> {
            if(TextUtils.isEmpty(binding.etItemName.getText())) {
                Snackbar.make(binding.getRoot(), "GasStationItem Name Required", Snackbar.LENGTH_SHORT).show();
                binding.etItemName.requestFocus();
            } else {
                Bundle result = new Bundle();
                result.putString("name", binding.etItemName.getText().toString());

                if(TextUtils.isEmpty(binding.etMileage.getText())) binding.etMileage.setText("0");
                if(TextUtils.isEmpty(binding.etMonth.getText())) binding.etMileage.setText("0");

                result.putInt("mileage", Integer.parseInt(binding.etMileage.getText().toString()));
                result.putInt("month", Integer.parseInt(binding.etMonth.getText().toString()));
                getParentFragmentManager().setFragmentResult("serviceItem", result);
            }
        }).setNegativeButton(cancel, (dialog, which) -> dismiss());
        */
        return dialog = builder.create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
