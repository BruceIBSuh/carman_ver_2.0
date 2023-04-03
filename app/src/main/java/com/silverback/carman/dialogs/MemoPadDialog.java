package com.silverback.carman.dialogs;


import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogServiceMemoBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.FragmentSharedModel;

/**
 * A simple {@link Fragment} subclass.
 */
public class MemoPadDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(MemoPadDialog.class);

    private int viewId;
    private String title, memo;

    public MemoPadDialog() {
        // Required empty public constructor
    }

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
        //View localView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_service_memo, null);
        View localView = View.inflate(getContext(), R.layout.dialog_service_memo, null);
        // Prevent this dialog from closing by clicking outside of the dialog
        setCancelable(false);

        TextView tvItemName = localView.findViewById(R.id.tv_memo_title);
        tvItemName.setText(title);

        EditText etMemo = localView.findViewById(R.id.et_item_memo);
        etMemo.setText(memo);
        etMemo.setSelection(memo.length());
        etMemo.requestFocus();

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(localView)
                .setPositiveButton(R.string.dialog_btn_confirm, (dialog, which) -> {
                    String memo = etMemo.getText().toString();
                    Bundle result = new Bundle();
                    result.putInt("viewId", viewId);
                    result.putString("memo", memo);
                    getParentFragmentManager().setFragmentResult("requestMemo", result);
                    dismiss();
                }).setNegativeButton(R.string.dialog_btn_cancel, (dialog, which) -> dismiss());

        return builder.create();
    }

}
