package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class SettingListDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingListDialog.class);

    private final CharSequence title;
    private final CharSequence summary;

    public SettingListDialog(@NonNull Preference preference) {
        this.title = preference.getTitle();
        this.summary = preference.getSummary();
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
            log.i("Item index:%s", index);
            Bundle bundle = new Bundle();
            bundle.putString("fuelName", fuelNames[index]);
            bundle.putString("fuelCode", fuelCodes[index]);
            getParentFragmentManager().setFragmentResult("preference", bundle);
            dismiss();
        });

        return builder.create();

    }
}
