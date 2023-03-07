package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class SettingListDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingListDialog.class);

    private CharSequence title;
    private CharSequence summary;

    public SettingListDialog(CharSequence title, CharSequence summary) {
        this.title = title;
        this.summary = summary;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());

        String[] fuelTypes = getResources().getStringArray(R.array.spinner_fuel_name);
        builder.setTitle(title).setItems(fuelTypes, (dialogInterface, index) -> {
            log.i("Item index:%s", index);
            Bundle bundle = new Bundle();
            bundle.putString("value", fuelTypes[index]);
            getParentFragmentManager().setFragmentResult("preference", bundle);
            dismiss();
        });

        return builder.create();

    }
}
