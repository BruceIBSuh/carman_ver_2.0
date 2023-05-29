package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;

public class UnregisterAutotDialog extends DialogFragment {

    private String autoName;
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        autoName = requireArguments().getString("autoName");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        String title = String.format("%s : %s", getString(R.string.alert), autoName);
        builder.setTitle(title)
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
