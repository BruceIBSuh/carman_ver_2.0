package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogMemoPadBinding;
import com.silverback.carman.utils.Constants;

public class MemoPadDialog extends DialogFragment implements TextWatcher {

    private DialogMemoPadBinding binding;
    private String title, memo;

    public MemoPadDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.memo = getArguments().getString("memo");
            this.title = getArguments().getString("title");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        binding = DialogMemoPadBinding.inflate(getLayoutInflater());
        setCancelable(false);

        binding.tvMemoTitle.setText(title);
        binding.tvCntMemo.setText(String.format("%s/%s", memo.length(), Constants.MAX_MEMO_LENGTH));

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
        if(s.length() <= Constants.MAX_MEMO_LENGTH) {
            String cntMemo = String.format("%s/%s", s.length(), Constants.MAX_MEMO_LENGTH);
            binding.tvCntMemo.setText(cntMemo);
        } else {
            binding.etItemMemo.setText(s.toString().substring(0, s.length() - 1));
            binding.etItemMemo.setSelection(s.length() - 1);

            final String msg = getString(R.string.dialog_memo_limit);
            Toast.makeText(requireActivity(), msg, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void afterTextChanged(Editable s) {}
}
