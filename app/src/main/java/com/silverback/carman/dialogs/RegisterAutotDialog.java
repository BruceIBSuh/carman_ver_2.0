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
import com.silverback.carman.utils.Constants;

public class RegisterAutotDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(RegisterAutotDialog.class);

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

        // reference in onItemLongClicked indicates the item position, whereas that in onItemClicked
        // indicates the number of items as well as the item position. The fist item is not allowed
        // to delete when it is long clicked and the second condition is alwaays satisfied because
        // of the pre-condition. A new item is allowed to add unless the number of item exceeds the
        // the given max value and the first condition is always satisfied.
        // With the conditions satisfied, the positive button is shown and the result is send back
        // according to the long click boolean value.
        if(reference > 0 && reference <= Constants.MAX_REGIT_AUTO) {
            Bundle result = new Bundle();
            builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
                if(longclick) getParentFragmentManager().setFragmentResult("delete", result);
                else getParentFragmentManager().setFragmentResult("add", result);
            });
        }

        // The cancel button is always displayed, no matter the conditions are met.
        builder.setNegativeButton(android.R.string.no, (dialog, which) -> dismiss());

        return builder.create();
    }
}
