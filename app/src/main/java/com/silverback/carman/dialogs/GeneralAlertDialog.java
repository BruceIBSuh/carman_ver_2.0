package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;

public class GeneralAlertDialog extends DialogFragment {

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle("Alert")
                .setIcon(R.drawable.ic_error)
                .setMessage(R.string.setting_delete_auto)
                .setPositiveButton(android.R.string.ok, (dialogInterface, i) -> {
                    Bundle result = new Bundle();
                    result.putBoolean("result", true);
                    getParentFragmentManager().setFragmentResult("deleteAuto", result);
                }).setNegativeButton(android.R.string.no, (dialogInterface, i) -> dismiss());

        return builder.create();
    }


}
