package com.silverback.carman.dialogfragment;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogMainPermguideBinding;


public class PermGuideDialogFragment extends DialogFragment {
    private Context context;
    public PermGuideDialogFragment(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedIsntanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = getLayoutInflater();
        DialogMainPermguideBinding binding = DialogMainPermguideBinding.inflate(inflater);

        return builder.create();
    }


}