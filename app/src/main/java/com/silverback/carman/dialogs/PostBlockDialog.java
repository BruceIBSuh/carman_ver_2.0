package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardPostBlockBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class PostBlockDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(PostBlockDialog.class);

    private String ownerName;
    private String category;
    private boolean isBlocked;

    public PostBlockDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.ownerName = getArguments().getString("postOwner");
            this.category = getArguments().getString("category");
            this.isBlocked = getArguments().getBoolean("isBlocked");
            log.i("isBlocked: %s", isBlocked);
        }
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        BoardPostBlockBinding binding = BoardPostBlockBinding.inflate(inflater);
        View view = binding.getRoot();

        String itemName = (isBlocked)
                ? getString(R.string.board_popup_unblock)
                : getString(R.string.board_popup_block);
        String msg = String.format(getString(R.string.board_block_post), ownerName, itemName);

        SpannableString spannableString = new SpannableString(msg);
        int flag = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        spannableString.setSpan(new StyleSpan(Typeface.BOLD), 0, ownerName.length(), flag);
        binding.tvMessage.setText(spannableString);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setView(view)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putBoolean("isBlocked", !isBlocked);
                    getParentFragmentManager().setFragmentResult(category, result);

                }).setNegativeButton(android.R.string.no, (dialog, which) -> dismiss());

        return builder.create();
    }
}
