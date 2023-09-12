package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogAlertGeneralBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.util.Objects;

public class GeneralAlertDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeneralAlertDialog.class);
    private static GeneralAlertDialog alertFragment;
    private FragmentSharedModel fragmentModel;
    private String title, message;
    private int category;

    private GeneralAlertDialog() {}

    public static GeneralAlertDialog newInstance(String title, String msg, int page) {
        if(alertFragment == null) alertFragment = new GeneralAlertDialog();
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("message", msg);
        args.putInt("page", page);
        alertFragment.setArguments(args);
        return alertFragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            title = getArguments().getString("title");
            message = getArguments().getString("message");
            category = getArguments().getInt("page");
            fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        log.i("category: %s, %s", category, Constants.YOUTUBE);
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        DialogAlertGeneralBinding binding = DialogAlertGeneralBinding.inflate(inflater);
        binding.tvAlertTitle.setText(title);

        if(category == Constants.YOUTUBE) {
            binding.tvMessage.setVisibility(View.GONE);
            binding.etYoutubeLink.setVisibility(View.VISIBLE);
            binding.imgviewYoutube.setOnClickListener(v -> {
                Intent youtubeIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"));
                startActivity(youtubeIntent);
            });

            binding.imgviewAttachLink.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) requireActivity().getSystemService(Context.CLIPBOARD_SERVICE);
                if(clipboard.hasPrimaryClip()) {
                    ClipData.Item item = Objects.requireNonNull(clipboard.getPrimaryClip()).getItemAt(0);
                    if(!TextUtils.isEmpty(item.getText())) binding.etYoutubeLink.setText(item.getText());
                }
            });

        } else binding.tvMessage.setText(message);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot()).setPositiveButton(getString(R.string.btn_confirm), (dialog, which) -> {
            switch(category) {
                case Constants.GAS:
                    fragmentModel.getAlertGasResult().setValue(true);
                    break;

                case Constants.SVC:
                    fragmentModel.getAlertSvcResult().setValue(true);
                    break;

                case Constants.BOARD:
                    Bundle result = new Bundle();
                    result.putBoolean("confirmed", true);
                    getParentFragmentManager().setFragmentResult("alert", result);
                    break;

                case Constants.YOUTUBE:
                    Bundle youtubeResult = new Bundle();
                    youtubeResult.putString("youtubeLink", binding.etYoutubeLink.getText().toString());
                    getParentFragmentManager().setFragmentResult("alert", youtubeResult);
                    break;
            }

            dismiss();

        }).setNegativeButton(getString(R.string.btn_cancel), (dialog, which) -> dismiss());

        return builder.create();
    }

}
