package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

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
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.NumberTextWatcher;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import org.json.JSONArray;
import org.json.JSONException;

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
    private SharedPreferences mSettings;
    private List<ServicedItemDao.ServicedItem> itemList;;
    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private FragmentSharedModel fragmentViewModel;
    private Calendar calendar;
    private static DecimalFormat df;
    private List<Integer> etList;
    private List<String> spinnerList;
    private ServicedItemListAdapter mAdapter;
    private ArrayAdapter<String> spinnerItemAdapter;

    private int position;
    private boolean isEditMode;

    public ExpenseStmtsDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();
        mRoom = CarmanDatabase.getDatabaseInstance(context);
        mSettings = PreferenceManager.getDefaultSharedPreferences(context);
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

        // Make the all the edittexts disabled in the read mode.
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
                binding.imgbtnAddItem.setVisibility(View.GONE);
                binding.spinnerAddItem.setVisibility(View.GONE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_gas));
                binding.etStation.setText(stmts.stnName);
                binding.etGasPayment.setText(df.format(stmts.gasPayment));
                binding.etCarwashPayment.setText(df.format(stmts.washPayment));
                binding.etMiscPayment.setText(df.format(stmts.extraPayment));
                binding.etMiscDetail.setText(stmts.extraDetail);

                // The remaining edittexts is set to be disabled and save the ids in the list for
                // resetting them to be enabled.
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
                binding.imgbtnAddItem.setVisibility(View.VISIBLE);
                binding.spinnerAddItem.setVisibility(View.VISIBLE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_svc));
                binding.etStation.setText(stmts.serviceCenter);

                binding.imgbtnAddItem.setEnabled(false);
                binding.spinnerAddItem.setEnabled(false);

                // Query serviced items which should get the primary key of the service manager entity.
                // then query the SerivedItemEntity with the key as foreign key.
                long serviceId = mRoom.expenseBaseModel().getServiceExpenseId(stmts.rowId);
                mRoom.servicedItemModel().queryServicedItemById(serviceId).observe(this, items -> {
                    this.itemList = items;
                    mAdapter = new ServicedItemListAdapter(context, binding.etPayment, itemList);
                    mAdapter.setViewEnabled(false);
                    binding.listviewServicedItem.setAdapter(mAdapter);

                    // Create the spinner to show the service item which excludes already serviced
                    // items.
                    try {
                        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
                        JSONArray jsonArray = new JSONArray(jsonServiceItems);
                        createServiceItemSpinner();
                    } catch(JSONException e) { e.printStackTrace(); }

                });

                binding.imgbtnAddItem.setOnClickListener(view -> {
                    ServicedItemDao.ServicedItem item = new ServicedItemDao.ServicedItem();
                    item.itemName = binding.spinnerAddItem.getSelectedItem().toString();
                    item.itemPrice = 0;
                    item.itemMemo = String.format("%10s", "");
                    itemList.add(item);

                    // Update the item list
                    mAdapter.setViewEnabled(true);
                    binding.listviewServicedItem.setAdapter(mAdapter);

                    // Update the spinner
                    spinnerList.remove(item.itemName);
                    spinnerItemAdapter.notifyDataSetChanged();
                    binding.spinnerAddItem.setSelection(0);
                });



                break;
        }

        binding.etDatetime.setOnClickListener(v -> {
            ((ExpenseActivity)requireActivity()).setCustomTime(binding.getRoot());
            fragmentViewModel.getCustomDateAndTime().observe(this, calendar -> {
                this.calendar = calendar;
                binding.etDatetime.setText(sdf.format(calendar.getTimeInMillis()));
            });

        });

        // Add TextWatcher to have the decimal format when editing.
        binding.etOdometer.addTextChangedListener(new NumberTextWatcher(binding.etOdometer));
        binding.etPayment.addTextChangedListener(new NumberTextWatcher(binding.etPayment));

        // Make all the edittexts enabled in the edit mode
        binding.imgbtnEdit.setOnClickListener(v -> {
            for(int id : etList) {
                View view = binding.getRoot().findViewById(id);
                view.setEnabled(true);
            }

            // ServiceExpense set the delete button of the listview to be visible
            if(mAdapter != null && expense == Category.ServiceExpense) {
                binding.imgbtnAddItem.setEnabled(true);
                binding.spinnerAddItem.setEnabled(true);

                mAdapter.setViewEnabled(true);
                binding.listviewServicedItem.setAdapter(mAdapter);

            }
        });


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
        }String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        JSONArray jsonArray = new JSONArray(jsonServiceItems);
        return super.dispatchTouchEvent(event);
    }

     */

    private void createServiceItemSpinner() throws JSONException {
        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        JSONArray jsonArray = new JSONArray(jsonServiceItems);
        spinnerList = new ArrayList<>();
        List<String> servicedItemList = new ArrayList<>();

        for(int i = 0; i < itemList.size(); i++) servicedItemList.add(itemList.get(i).itemName);
        for(int i = 0; i < jsonArray.length(); i++) spinnerList.add(jsonArray.optJSONObject(i).optString("name"));
        spinnerList.removeAll(servicedItemList);

        spinnerItemAdapter = new ArrayAdapter<>(context, R.layout.expense_dialog_spinner, spinnerList);
        binding.spinnerAddItem.setAdapter(spinnerItemAdapter);
    }



    private static class ServicedItemListAdapter extends BaseAdapter {
        private DialogExpenseStmtsListviewBinding itemBinding;
        private final List<ServicedItemDao.ServicedItem> itemList;
        private final Context context;
        private final EditText etTotal;
        private boolean isEnabled;

        public ServicedItemListAdapter(Context context, EditText totalPayment,
                                       List<ServicedItemDao.ServicedItem> itemList) {
            this.context = context;
            this.etTotal = totalPayment;
            this.itemList = itemList;
        }

        void setViewEnabled(boolean isEnabled) {
            this.isEnabled = isEnabled;
            notifyDataSetChanged();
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
            ViewHolder holder;
            if(convertView == null) {
                //itemBinding = DialogExpenseStmtsListviewBinding.inflate(LayoutInflater.from(context), parent, false);
                convertView = LayoutInflater.from(context).inflate(R.layout.dialog_expense_stmts_listview, parent, false);
                holder = new ViewHolder();
                //convertView = itemBinding.getRoot();

                holder.itemName = convertView.findViewById(R.id.tv_serviced_name);//itemBinding.tvServicedName;
                holder.itemPrice = convertView.findViewById(R.id.et_serviced_price);//itemBinding.etServicedPrice;
                holder.itemMemo = convertView.findViewById(R.id.et_serviced_memo);//itemBinding.etServciedMemo;
                holder.imgbtnDel = convertView.findViewById(R.id.btn_del_item);//itemBinding.btnDelItem;

                convertView.setTag(holder);

            } else {
                holder = (ViewHolder)convertView.getTag();
            }

            holder.itemName.setText(itemList.get(pos).itemName);
            holder.itemPrice.setText(df.format(itemList.get(pos).itemPrice));
            holder.itemMemo.setText(itemList.get(pos).itemMemo);

            holder.itemPrice.setEnabled(isEnabled);
            holder.itemMemo.setEnabled(isEnabled);
            holder.imgbtnDel.setEnabled(isEnabled);

            //listViewBinding.btnDelItem.setVisibility(View.VISIBLE);
            holder.imgbtnDel.setOnClickListener(view -> {
                log.i("base adapter position: %s, %s", pos, itemList.get(pos).itemName);
                itemList.remove(pos);
                //int total = calcRemovedItem(etTotal.getText(), itemBinding.etServicedPrice.getText());
                //etTotal.setText(df.format(total));
                notifyDataSetChanged();

                // required to update the eliminated item to the spinner
            });

            return convertView;
        }

        private int calcRemovedItem(CharSequence total, CharSequence sub) {
            int totalPayment = Integer.parseInt(total.toString().replaceAll(",", ""));
            int subPayment = Integer.parseInt(sub.toString().replaceAll(",", ""));
            return totalPayment - subPayment;
        }

        private static class ViewHolder {
            TextView itemName;
            EditText itemPrice;
            EditText itemMemo;
            ImageButton imgbtnDel;

            public ViewHolder() {}

        }
    }



}
