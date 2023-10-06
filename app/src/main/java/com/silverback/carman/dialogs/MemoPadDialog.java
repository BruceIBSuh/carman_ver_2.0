package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogMemoPadBinding;

public class MemoPadDialog extends DialogFragment implements TextWatcher {

    private DialogMemoPadBinding binding;
    private String title;
    private String memo;
    private int maxLength;

    @Keep
    public MemoPadDialog() {}
    public static MemoPadDialog getInstance() {
        return new MemoPadDialog();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.memo = getArguments().getString("memo");
            this.title = getArguments().getString("title");
            this.maxLength = getArguments().getInt("maxLength");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        binding = DialogMemoPadBinding.inflate(getLayoutInflater());
        setCancelable(false);

        binding.tvMemoTitle.setText(title);
        binding.tvCntMemo.setText(String.format("%s/%s", memo.length(), maxLength));

        binding.etItemMemo.setText(memo);
        binding.etItemMemo.setSelection(memo.length());
        binding.etItemMemo.requestFocus();
        binding.etItemMemo.addTextChangedListener(this);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot())
                .setPositiveButton(R.string.dialog_btn_confirm, (dialog, which) -> {
                    String memo = binding.etItemMemo.getText().toString();
                    Bundle result = new Bundle();
                    result.putString("memo", memo);
                    getParentFragmentManager().setFragmentResult("memoPad", result);
                    dismiss();
                }).setNegativeButton(R.string.dialog_btn_cancel, (dialog, which) -> dismiss());

        return builder.create();
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        String memoLength = String.format("%s/%s", s.length(), maxLength);
        SpannableString spannable = new SpannableString(memoLength);

        if(s.length() <= maxLength - 10) {
            binding.tvCntMemo.setText(memoLength);

        } else if(s.length() > maxLength - 10 && s.length() <= maxLength) {
            spannable.setSpan(new ForegroundColorSpan(Color.RED),
                    0, (int)Math.log10(maxLength) + 1,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            );

            binding.tvCntMemo.setText(spannable);

        } else {
            binding.etItemMemo.setText(s.toString().substring(0, s.length() - 1));
            binding.etItemMemo.setSelection(s.length() - 1);
            binding.etItemMemo.setEnabled(false);

            final String msg = getString(R.string.dialog_memo_limit);
            Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_INDEFINITE);
            snackbar.setActionTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            snackbar.setAction(getString(R.string.confirm), v -> {
                binding.etItemMemo.setEnabled(true);
                snackbar.dismiss();
            });
            snackbar.show();
        }
    }

    @Override
    public void afterTextChanged(Editable s) {}
}
