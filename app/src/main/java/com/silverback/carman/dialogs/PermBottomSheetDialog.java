package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogBottomNotipermBinding;

public class PermBottomSheetDialog extends BottomSheetDialogFragment {
    private StorageReference storageRef;
    private final String rationale;
    public PermBottomSheetDialog(String rationale) {
        setCancelable(false);
        this.rationale = rationale;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        storageRef = FirebaseStorage.getInstance().getReference();
        DialogBottomNotipermBinding binding = DialogBottomNotipermBinding.inflate(inflater);

        binding.tvMsgRationale.setText(rationale);
        binding.tvMsgSetting.setText(Html.fromHtml(getString(R.string.msg_bottomsheet_perm)));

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

    @NonNull
    public Dialog onCreateDialog(Bundle savedIsntanceState) {
        setStyle(STYLE_NO_TITLE, R.style.AppBottomSheetDialogTheme);
        return super.onCreateDialog(savedIsntanceState);
    }


}
