package com.silverback.carman.fragments;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogIntroMileageBinding;

public class MileageDialogFragment extends DialogFragment {


    public MileageDialogFragment(){
        setCancelable(false);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        // Inflate and set the layout for the dialog. Pass null as the parent view because its
        // going in the dialog layout
        builder.setView(inflater.inflate(R.layout.dialog_intro_mileage, null))
                .setTitle("Initial Mileage Input")
                .setPositiveButton("OK", (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putBoolean("bundleKey", true);
                    getParentFragmentManager().setFragmentResult("mileage", result);
                })
                .setNegativeButton("cancel", (dialog, which) -> this.requireDialog().cancel());

        return builder.create();

    }




}