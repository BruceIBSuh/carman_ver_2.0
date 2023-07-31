package com.silverback.carman.dialogs;

import static com.silverback.carman.utils.Constants.MAX_COMMENT_LENGTH;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogMemoPadBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

public class MemoPadDialog extends DialogFragment implements TextWatcher {

    private static final LoggingHelper log = LoggingHelperFactory.create(MemoPadDialog.class);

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

        //View localView = View.inflate(getContext(), R.layout.dialog_memo_pad, null);
        setCancelable(false);

        //TextView tvItemName = localView.findViewById(R.id.tv_memo_title);
        //tvItemName.setText(title);
        binding.tvMemoTitle.setText(title);

        binding.tvCntMemo.setText(String.format("%s/%s",
                        getString(R.string.value_zero), Constants.MAX_MEMO_LENGTH));

        //EditText etMemo = localView.findViewById(R.id.et_item_memo);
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
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        log.i("beforeTextChanged: %s", s.length());
        binding.tvCntMemo.setText(String.format("%s/%s", s.length(), Constants.MAX_MEMO_LENGTH));
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        if(s.length() <= Constants.MAX_MEMO_LENGTH) {
            String cntMemo = String.format("%s/%s", s.length(), Constants.MAX_MEMO_LENGTH);
            binding.tvCntMemo.setText(cntMemo);
        } else {
            Toast.makeText(getContext(), "Text Limit", Toast.LENGTH_SHORT).show();
            //binding.tvCntMemo.setText(s.toString().substring(0, s.length() -1));
        }
    }

    @Override
    public void afterTextChanged(Editable s) {

    }
}
