package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import com.silverback.carman.R;
import com.silverback.carman.utils.Constants;

public class RegisterAutotDialog extends DialogFragment {

    private boolean longclick;
    private String title;
    private String message;
    private int reference;

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        longclick = requireArguments().getBoolean("longclick");
        title = requireArguments().getString("title");
        message = requireArguments().getString("message");
        reference = requireArguments().getInt("reference");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setIcon(R.drawable.ic_error)
                .setTitle(title)
                .setMessage(message);

        if(reference > 0 && reference <= Constants.MAX_REGIT_AUTO) {
            Bundle result = new Bundle();
            builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
                if(longclick) getParentFragmentManager().setFragmentResult("delete", result);
                else getParentFragmentManager().setFragmentResult("add", result);
            });
        }

        builder.setNegativeButton(android.R.string.no, (dialog, which) -> dismiss());

        return builder.create();
    }
}
