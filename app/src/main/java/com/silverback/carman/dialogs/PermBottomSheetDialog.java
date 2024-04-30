package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.Spanned;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogBottomNotipermBinding;

public class PermBottomSheetDialog extends BottomSheetDialogFragment {

    private DialogBottomNotipermBinding binding;
    private final String rationale;

    public PermBottomSheetDialog(String rationale) {
        setCancelable(false);
        this.rationale = rationale;
    }


    //@SuppressWarnings("deprecation")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = DialogBottomNotipermBinding.inflate(inflater);
        binding.tvMsgRationale.setText(rationale);

        final String msg = getString(R.string.msg_bottomsheet_perm);
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Spanned spanned = HtmlCompat.fromHtml(msg, HtmlCompat.FROM_HTML_MODE_LEGACY);
            binding.tvMsgSetting.setText(spanned);
        } else binding.tvMsgSetting.setText(Html.fromHtml(msg));

        //binding.tvMsgSetting.setText(Html.fromHtml(getString(R.string.msg_bottomsheet_perm)));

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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


}
