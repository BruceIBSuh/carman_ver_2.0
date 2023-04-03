package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogExpenseStmtsBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class ExpenseStmtsDialog extends DialogFragment {
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);

    private DialogExpenseStmtsBinding binding;

    public ExpenseStmtsDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);
        //View localView = View.inflate(getContext(), R.layout.dialog_expense_stmts, null);
        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());
        setCancelable(false);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot())
                .setPositiveButton(R.string.dialog_btn_confirm, (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putString("result", "Hello World");
                    getParentFragmentManager().setFragmentResult("requestExpense", result);
                    dismiss();
                }).setNegativeButton(R.string.dialog_btn_cancel, (dialog, which) -> dismiss());

        return builder.create();
    }
}
