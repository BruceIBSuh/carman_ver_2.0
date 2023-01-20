package com.silverback.carman.dialogfragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.databinding.DialogBottomNotipermBinding;

public class PermBottomSheetDialog extends BottomSheetDialogFragment {
    private StorageReference storageRef;
    private String rationale;
    public PermBottomSheetDialog(String rationale) {
        this.rationale = rationale;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        storageRef = FirebaseStorage.getInstance().getReference();
        DialogBottomNotipermBinding binding = DialogBottomNotipermBinding.inflate(inflater);

        binding.tvMsgConsent.setText(rationale);
        Bundle result = new Bundle();

        binding.btnConsent.setOnClickListener(view -> {
            result.putBoolean("isGranted", true);
            getParentFragmentManager().setFragmentResult("permission", result);
            dismiss();
        });

        binding.btnDissent.setOnClickListener(view -> {
            result.putBoolean("isGranted", false);
            getParentFragmentManager().setFragmentResult("permission", result);
            dismiss();
        });

        return binding.getRoot();
    }


}
