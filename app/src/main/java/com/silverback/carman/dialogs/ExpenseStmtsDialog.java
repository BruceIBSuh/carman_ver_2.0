package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.ServicedItemDao;
import com.silverback.carman.database.ServicedItemEntity;
import com.silverback.carman.databinding.DialogExpenseStmtsBinding;
import com.silverback.carman.databinding.DialogExpenseStmtsListviewBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment {
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);

    private CarmanDatabase mRoom;
    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private Context context;
    private int position;

    public ExpenseStmtsDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        this.context = getContext();
        this.position = requireArguments().getInt("position");
        this.stmts = requireArguments().getParcelable("stmts");
        log.i("service id: %s", stmts.serviceId);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);

        //View localView = View.inflate(getContext(), R.layout.dialog_expense_stmts, null);
        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());
        final String won = getString(R.string.unit_won);
        final String km = getString(R.string.unit_km);

        SimpleDateFormat sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.tvDatetime.setText(sdf.format(stmts.dateTime));

        DecimalFormat df = (DecimalFormat) NumberFormat.getInstance();
        binding.etOdometer.setText(df.format(stmts.mileage));
        binding.etPayment.setText(df.format(stmts.totalExpense));


        if(stmts.category == 0) {
            binding.layoutGas.setVisibility(View.VISIBLE);
            binding.listviewServicedItem.setVisibility(View.GONE);

            binding.labelStnName.setText(getString(R.string.stat_dlg_stn_gas));
            binding.etStation.setText(stmts.stnName);
            binding.etGasPayment.setText(String.format("%s%2s", df.format(stmts.gasPayment), won));
            binding.etCarwashPayment.setText(String.format("%s%2s", df.format(stmts.washPayment), won));
            binding.etMiscPayment.setText(String.format("%s%2s", df.format(stmts.extraPayment), won));
            binding.etMiscDetail.setText(stmts.extraDetail);

        } else if(stmts.category == 1) {
            binding.layoutGas.setVisibility(View.GONE);
            binding.listviewServicedItem.setVisibility(View.VISIBLE);
            binding.labelStnName.setText(getString(R.string.stat_dlg_stn_svc));
            binding.etStation.setText(stmts.serviceCenter);
            mRoom.servicedItemModel().queryServicedItemById(stmts.serviceId).observe(this, items -> {
                ListViewAdapter adapter = new ListViewAdapter(context, items);
                binding.listviewServicedItem.setAdapter(adapter);
            });

        }

        binding.imgbtnTrash.setOnClickListener(v -> {
            Snackbar snackbar = Snackbar.make(v, "Data will be lost. Proceed?", Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.confirm, view -> {
                dismiss();
            });
            snackbar.show();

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

    static class ListViewAdapter extends BaseAdapter {
        private final List<ServicedItemDao.ServicedItem> itemList;
        private final Context context;

        public ListViewAdapter(Context context, List<ServicedItemDao.ServicedItem> itemList) {
            this.context = context;
            this.itemList = itemList;
        }


        @Override
        public int getCount() {
            return itemList.size();
        }

        @Override
        public Object getItem(int position) {
            return itemList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            if(convertView == null) {
                DialogExpenseStmtsListviewBinding binding = DialogExpenseStmtsListviewBinding
                        .inflate(LayoutInflater.from(context), parent, false);

                binding.tvServicedName.setText(itemList.get(pos).itemName);
                binding.tvServicedPrice.setText(String.valueOf(itemList.get(pos).itemPrice));
                binding.tvServciedMemo.setText(itemList.get(pos).itemMemo);

                convertView = binding.getRoot();
            }

            return convertView;
        }
    }
}
