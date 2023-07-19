package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;

import com.silverback.carman.R;

public class SettingListDialog extends DialogFragment {

    private final CharSequence title;

    public SettingListDialog(@NonNull Preference preference) {
        this.title = preference.getTitle();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());

        String[] fuelNames = getResources().getStringArray(R.array.spinner_fuel_name);
        String[] fuelCodes = getResources().getStringArray(R.array.spinner_fuel_code);

        builder.setTitle(title).setItems(fuelNames, (dialogInterface, index) -> {
            Bundle bundle = new Bundle();
            bundle.putString("fuelName", fuelNames[index]);
            bundle.putString("fuelCode", fuelCodes[index]);
            getParentFragmentManager().setFragmentResult("preference", bundle);
            dismiss();
        });

        return builder.create();

    }
}
