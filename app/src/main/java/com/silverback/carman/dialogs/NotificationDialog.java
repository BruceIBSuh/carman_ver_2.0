package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.databinding.DialogNotificationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class NotificationDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(NotificationDialog.class);

    private DialogNotificationBinding binding;
    private final String title;
    private final String content;
    private boolean isChkboxChecked;
    private boolean isChkboxVisible;

    public NotificationDialog(String title, String content) {
        this.title = title;
        this.content = content;
        setCancelable(false);



    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        binding = DialogNotificationBinding.inflate(inflater, null, false);

        if(getArguments() != null) {
            isChkboxVisible = getArguments().getBoolean("isChkboxVisible");
            log.i("isChkboxVisible: %s", isChkboxVisible);
        }


        if(isChkboxVisible) binding.chkboxNoShow.setVisibility(View.VISIBLE);
        else binding.chkboxNoShow.setVisibility(View.GONE);

        binding.tvNotificationTitle.setText(title);
        binding.tvNotificationContent.setText(content);
        binding.chkboxNoShow.setOnCheckedChangeListener((compoundButton, isChecked) -> {
            isChkboxChecked = isChecked;
        });

        binding.btnExit.setOnClickListener(btn -> {
            Bundle result = new Bundle();
            result.putBoolean("isChkboxChecked", isChkboxChecked);
            result.putBoolean("confirm", true);
            getParentFragmentManager().setFragmentResult("result", result);
            this.dismiss();
        });

        builder.setView(binding.getRoot()).create();
        return builder.create();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
