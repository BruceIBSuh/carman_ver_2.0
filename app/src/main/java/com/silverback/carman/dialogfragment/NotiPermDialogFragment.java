package com.silverback.carman.dialogfragment;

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

public class NotiPermDialogFragment extends BottomSheetDialogFragment {
    private StorageReference storageRef;
    public NotiPermDialogFragment() {}
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        storageRef = FirebaseStorage.getInstance().getReference();
        DialogBottomNotipermBinding binding = DialogBottomNotipermBinding.inflate(inflater);
        Bundle result = new Bundle();

        binding.btnConsent.setOnClickListener(view -> {
            result.putInt("result", 0);
            getParentFragmentManager().setFragmentResult("notiPerm", result);
            dismiss();
        });

        binding.btnDissent.setOnClickListener(view -> {
            result.putInt("result", 0);
            getParentFragmentManager().setFragmentResult("notiPerm", result);
            dismiss();
        });

        return binding.getRoot();
    }




}
