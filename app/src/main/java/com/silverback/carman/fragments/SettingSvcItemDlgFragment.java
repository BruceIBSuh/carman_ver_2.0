package com.silverback.carman.fragments;


import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingServiceBinding;
import com.silverback.carman.utils.Constants;

public class SettingSvcItemDlgFragment extends DialogFragment {

    private DialogSettingServiceBinding binding;
    private SharedPreferences mSettings;

    public SettingSvcItemDlgFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        assert mSettings != null;
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogSettingServiceBinding.inflate(requireActivity().getLayoutInflater());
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

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        String confirm = getString(R.string.dialog_btn_confirm);
        String cancel = getString(R.string.dialog_btn_cancel);
        builder.setView(binding.getRoot()).setPositiveButton(confirm, (dialog, which) -> {
            Bundle result = new Bundle();
            result.putString("name", binding.etItemName.getText().toString());
            result.putInt("mileage", Integer.parseInt(binding.etMileage.getText().toString()));
            result.putInt("month", Integer.parseInt(binding.etMonth.getText().toString()));
            getParentFragmentManager().setFragmentResult("serviceItem", result);

        }).setNegativeButton(cancel, (dialog, which) -> dismiss());

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
