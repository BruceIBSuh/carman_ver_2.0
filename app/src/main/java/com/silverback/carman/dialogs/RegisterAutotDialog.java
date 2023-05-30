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
    private String autoName;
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
            builder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if(longclick) {
                        result.putBoolean("delete", true);
                        getParentFragmentManager().setFragmentResult("delete", result);

                    } else {
                        getParentFragmentManager().setFragmentResult("add", result);
                    }
                }
            });
        }


        builder.setNegativeButton(android.R.string.no, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                log.i("click negative");
                dismiss();
            }
        });

        /*
        //builder.setTitle(title)
        builder//.setIcon(R.drawable.ic_error)
                //.setMessage(message)
                .setPositiveButton(android.R.string.ok, (dialogInterface, i) -> {
                    Bundle result = new Bundle();
                    result.putBoolean("longclick", longclick);
                    getParentFragmentManager().setFragmentResult("deleteAuto", result);
                })//.setNegativeButton(android.R.string.no, (dialogInterface, i) -> dismiss());
        */
        return builder.create();
    }
}
