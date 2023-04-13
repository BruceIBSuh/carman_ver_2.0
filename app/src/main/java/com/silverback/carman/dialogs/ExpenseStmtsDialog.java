package com.silverback.carman.dialogs;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.ServicedItemDao;
import com.silverback.carman.databinding.DialogExpenseStmtsBinding;
import com.silverback.carman.databinding.DialogExpenseStmtsListviewBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.NumberTextWatcher;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment {
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);
    private enum Category { GasExpense, ServiceExpense }

    private Context context;
    private CarmanDatabase mRoom;
    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private FragmentSharedModel fragmentViewModel;
    private Calendar calendar;
    private DecimalFormat df;
    private List<Integer> etList;
    private int position;

    public ExpenseStmtsDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();
        mRoom = CarmanDatabase.getDatabaseInstance(context);
        fragmentViewModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        df = (DecimalFormat) NumberFormat.getInstance();
        etList = new ArrayList<>();

        this.position = requireArguments().getInt("position");
        this.stmts = requireArguments().getParcelable("stmts");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);
        setCancelable(false);
        //View localView = View.inflate(getContext(), R.layout.dialog_expense_stmts, null);
        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());

        SimpleDateFormat sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.etDatetime.setText(sdf.format(stmts.dateTime));
        binding.etOdometer.setText(df.format(stmts.mileage));
        binding.etPayment.setText(df.format(stmts.totalExpense));

        for(View view : binding.getRoot().getTouchables()) {
            if(view instanceof EditText) {
                etList.add(view.getId());
                view.setEnabled(false);
            }
        }

        Category expense = Category.values()[stmts.category];
        switch(expense) {
            case GasExpense:
                binding.layoutGas.setVisibility(View.VISIBLE);
                binding.layoutMemo.setVisibility(View.VISIBLE);
                binding.listviewServicedItem.setVisibility(View.GONE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_gas));
                binding.etStation.setText(stmts.stnName);
                binding.etGasPayment.setText(df.format(stmts.gasPayment));
                binding.etCarwashPayment.setText(df.format(stmts.washPayment));
                binding.etMiscPayment.setText(df.format(stmts.extraPayment));
                binding.etMiscDetail.setText(stmts.extraDetail);

                for(View view : binding.layoutGas.getTouchables()) {
                    if(view instanceof EditText) {
                        view.setEnabled(false);
                        etList.add(view.getId());
                    }
                }


                break;
            case ServiceExpense:
                binding.layoutGas.setVisibility(View.GONE);
                binding.layoutMemo.setVisibility(View.GONE);
                binding.listviewServicedItem.setVisibility(View.VISIBLE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_svc));
                binding.etStation.setText(stmts.serviceCenter);

                // Query serviced items which should get the primary key of the service manager entity.
                // then query the SerivedItemEntity with the key as foreign key.
                long serviceId = mRoom.expenseBaseModel().getServiceExpenseId(stmts.rowId);
                mRoom.servicedItemModel().queryServicedItemById(serviceId).observe(this, items -> {
                    ListViewAdapter adapter = new ListViewAdapter(context, df, binding.etPayment, items);
                    binding.listviewServicedItem.setAdapter(adapter);
                });
                break;
        }

        binding.etDatetime.setOnClickListener(v -> {
            ((ExpenseActivity)requireActivity()).setCustomTime(binding.getRoot());
            fragmentViewModel.getCustomDateAndTime().observe(this, calendar -> {
                log.i("Calendar: %s", calendar);
                this.calendar = calendar;
                binding.etDatetime.setText(sdf.format(calendar.getTimeInMillis()));
            });

        });

        // Add TextWatcher to have the decimal format when editing.
        binding.etOdometer.addTextChangedListener(new NumberTextWatcher(binding.etOdometer));
        binding.etPayment.addTextChangedListener(new NumberTextWatcher(binding.etPayment));

        binding.imgbtnTrash.setOnClickListener(v -> {
            // Remove the serviced item
            String category = (stmts.category == Category.GasExpense.ordinal())?
                    getString(R.string.stat_dlg_exp_gas) : getString(R.string.stat_spinner_service);
            String msgWarning = String.format(getString(R.string.stat_dlg_delete_data), category);
            Snackbar snackbar = Snackbar.make(v, msgWarning, Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.confirm, view -> {
                Bundle result = new Bundle();
                result.putInt("position", position);
                result.putLong("baseId", stmts.rowId);
                getParentFragmentManager().setFragmentResult("requestExpense", result);
                dismiss();
            });
            snackbar.show();
        });


        binding.imgbtnEdit.setOnClickListener(v -> {
            for(int id : etList) {
                View view = binding.getRoot().findViewById(id);
                view.setEnabled(true);
            }
        });



        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setCancelable(false);
        builder.setView(binding.getRoot())
                .setCancelable(false)
                .setPositiveButton(R.string.dialog_btn_confirm, (dialog, which) -> {
                    dismiss();
                }).setNegativeButton(R.string.dialog_btn_cancel, (dialog, which) -> dismiss());

        return builder.create();
    }

    /*
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            View view = getCurrentFocus();
            if (view instanceof EditText) {
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) event.getRawX(), (int) event.getRawY())) {
                    view.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }

     */


    private static class ListViewAdapter extends BaseAdapter {
        private final List<ServicedItemDao.ServicedItem> itemList;
        private final Context context;
        private final EditText etTotal;
        private final DecimalFormat df;

        public ListViewAdapter(Context context, DecimalFormat df, EditText totalPayment,
                               List<ServicedItemDao.ServicedItem> itemList) {
            this.context = context;
            this.etTotal = totalPayment;
            this.itemList = itemList;
            this.df = df;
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
                binding.etServicedPrice.setText(df.format(itemList.get(pos).itemPrice));
                binding.etServciedMemo.setText(itemList.get(pos).itemMemo);
                binding.btnDelItem.setOnClickListener(view -> {
                    itemList.remove(pos);
                    int total = calcRemovedItem(etTotal.getText(), binding.etServicedPrice.getText());
                    etTotal.setText(df.format(total));
                    notifyDataSetChanged();
                });

                convertView = binding.getRoot();
            }

            return convertView;
        }

        private int calcRemovedItem(CharSequence total, CharSequence sub) {
            int totalPayment = Integer.parseInt(total.toString().replaceAll(",", ""));
            int subPayment = Integer.parseInt(sub.toString().replaceAll(",", ""));
            return totalPayment - subPayment;
        }
    }


}
