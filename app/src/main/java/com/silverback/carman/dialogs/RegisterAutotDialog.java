package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;

public class RegisterAutotDialog extends DialogFragment {

    private boolean longclick;
    private String title;
    private String message;
    private int reference;
    private int MAX_REGIT_AUTO;

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        longclick = requireArguments().getBoolean("longclick");
        title = requireArguments().getString("title");
        message = requireArguments().getString("message");
        reference = requireArguments().getInt("reference");
        MAX_REGIT_AUTO = (int) FirebaseRemoteConfig.getInstance().getLong("max_regit_auto");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setIcon(R.drawable.ic_error)
                .setTitle(title)
                .setMessage(message);

        if(reference > 0 && reference <= MAX_REGIT_AUTO) {
            Bundle result = new Bundle();
            builder.setPositiveButton(getString(R.string.btn_confirm), (dialog, which) -> {
                if(longclick) getParentFragmentManager().setFragmentResult("delete", result);
                else getParentFragmentManager().setFragmentResult("add", result);
            });
        }

        builder.setNegativeButton(getString(R.string.btn_cancel), (dialog, which) -> dismiss());

        return builder.create();
    }
}
