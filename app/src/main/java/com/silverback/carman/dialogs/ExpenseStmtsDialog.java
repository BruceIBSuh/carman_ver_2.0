package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.databinding.DialogExpenseStmtsBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment {
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);

    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private int position;

    public ExpenseStmtsDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.position = requireArguments().getInt("position");
        this.stmts = requireArguments().getParcelable("stmts");
        log.i("bundle: %s", stmts.category);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);

        //View localView = View.inflate(getContext(), R.layout.dialog_expense_stmts, null);
        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());

        String name = (stmts.category == 0)? stmts.stnName : stmts.serviceCenter;
        binding.etStn.setText(name);

        SimpleDateFormat sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.etDatetime.setText(sdf.format(stmts.dateTime));

        DecimalFormat df = (DecimalFormat) NumberFormat.getInstance();
        binding.etMileage.setText(df.format(stmts.mileage));
        binding.etPayment.setText(df.format(stmts.totalExpense));

        binding.imgbtnTrash.setOnClickListener(v -> {
            Snackbar.make(v, "Data will be lost. Proceed?", Snackbar.LENGTH_LONG).show();
        });


        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setCancelable(false);
        builder.setView(binding.getRoot())
                .setCancelable(false)
                .setPositiveButton(R.string.dialog_btn_confirm, (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putString("result", "Hello World");
                    getParentFragmentManager().setFragmentResult("requestExpense", result);
                    dismiss();
                }).setNegativeButton(R.string.dialog_btn_cancel, (dialog, which) -> dismiss());

        return builder.create();
    }
}
