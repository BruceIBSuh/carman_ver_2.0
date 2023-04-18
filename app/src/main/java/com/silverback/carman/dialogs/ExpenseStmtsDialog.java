package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.ServicedItemDao;
import com.silverback.carman.database.ServicedItemEntity;
import com.silverback.carman.databinding.DialogExpenseStmtItemsBinding;
import com.silverback.carman.databinding.DialogExpenseStmtsBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.NumberTextWatcher;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment implements View.OnFocusChangeListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);

    private enum Category { GasExpense, ServiceExpense }

    private Context context;
    private Category category;
    //private AlertDialog dialog;
    private CarmanDatabase mRoom;
    private SharedPreferences mSettings;
    private List<ServicedItemDao.ServicedItem> itemList;
    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private FragmentSharedModel fragmentViewModel;
    private static DecimalFormat df;
    private List<Integer> etList;
    private List<String> spinnerList;
    private ServicedItemListAdapter mAdapter;
    private ArrayAdapter<String> spinnerItemAdapter;

    private long serviceId;
    private int position;
    private boolean isEditMode;
    private String tempString;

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

        // Make all the edittexts the gas and service expense use in common disabled in the read mode.
        for(View view : binding.getRoot().getTouchables()) {
            if(view instanceof EditText) {
                etList.add(view.getId());
                view.setEnabled(false);
            }
        }


        SimpleDateFormat sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.etDatetime.setText(sdf.format(stmts.dateTime));
        binding.etOdometer.setText(df.format(stmts.mileage));
        binding.tvPayment.setText(df.format(stmts.totalExpense));

        // Add TextWatcher to have the decimal format when editing.
        //binding.etOdometer.addTextChangedListener(new NumberTextWatcher(binding.etOdometer));

        category = Category.values()[stmts.category];
        switch(category) {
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







                break;
        }



        // Make all the edittexts enabled in the edit mode
        binding.imgbtnEdit.setOnClickListener(v -> {
            for(int id : etList) {
                View view = binding.getRoot().findViewById(id);
                view.setEnabled(true);
                view.setBackground(ContextCompat.getDrawable(context, R.drawable.state_view_focus));
                view.setOnFocusChangeListener(this);
            }

            switch(category) {
                case GasExpense:
                    for(View view : binding.layoutGas.getTouchables()) {
                        ((EditText)view).addTextChangedListener(new NumberTextWatcher(((EditText)view)));
                    }
                    break;

                case ServiceExpense:
                    binding.imgbtnAddItem.setEnabled(true);
                    binding.spinnerAddItem.setEnabled(true);
                    mAdapter.setViewEnabled(true);
                    binding.listviewServicedItem.setAdapter(mAdapter);
                    break;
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
                result.putString("mode", "delete");
                result.putInt("position", position);
                result.putLong("baseId", stmts.rowId);
                getParentFragmentManager().setFragmentResult("requestExpense", result);
                dismiss();
            });

            snackbar.show();
        });

        binding.etDatetime.setOnClickListener(v -> {
            ((ExpenseActivity)requireActivity()).setCustomTime(binding.getRoot());
            fragmentViewModel.getCustomDateAndTime().observe(this, calendar -> {
                binding.etDatetime.setText(sdf.format(calendar.getTimeInMillis()));
                stmts.dateTime = calendar.getTimeInMillis();
            });

        });


        // AlertDialog.Builder is not used in order to override dispatchTouchEvent.
        AlertDialog dialog = new AlertDialog(requireActivity(), getTheme()) {
            @Override
            public boolean dispatchTouchEvent(@NonNull MotionEvent motionEvent) {
                log.i("dispatchTouchEvent in the dialog");
                if(getCurrentFocus() != null) {
                    View view = getCurrentFocus();
                    if (view instanceof EditText) {
                        view.clearFocus();
                        InputMethodManager imm = (InputMethodManager)
                                context.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                    }
                    return true;

                } else return super.dispatchTouchEvent(motionEvent);

            }

        };

        //dialog.setCancelable(false);
        dialog.setView(binding.getRoot());

        // Dialog positive button which makes the statement updated or deleted by its category.
        dialog.setButton(DialogInterface.BUTTON_POSITIVE, "OK", (dlg, which) -> {
            stmts.mileage = Integer.parseInt(binding.etOdometer.getText().toString().replace(",", ""));
            stmts.totalExpense = Integer.parseInt(binding.tvPayment.getText().toString().replace(",", ""));

            if(stmts.category == 0) {
                stmts.stnName = binding.etStation.getText().toString();
                stmts.gasPayment = Integer.parseInt(binding.etGasPayment.getText().toString().replace(",", ""));
                stmts.washPayment = Integer.parseInt(binding.etCarwashPayment.getText().toString().replace(",", ""));
                stmts.extraPayment = Integer.parseInt(binding.etMiscPayment.getText().toString().replace(",", ""));
                stmts.extraDetail = binding.etMiscDetail.getText().toString();

                // Update the fields of ExpenseBaseEntity and GasManagerEntity all at once using
                // @Transaction. It can be done by each table sequentially.
                mRoom.expenseBaseModel().updateGas(
                        stmts.rowId, stmts.stnName, stmts.gasPayment,
                        stmts.washPayment, stmts.extraPayment, stmts.extraDetail
                );

            } else if(stmts.category == 1) {
                // Update the service center name field of ServiceExpenseEntity
                stmts.serviceCenter = binding.etStation.getText().toString();
                mRoom.expenseBaseModel().updateService(stmts.rowId, stmts.serviceCenter);

                // In case any serviced items are removed, delete the servicd item from ServicedItemEntity
                for(String name : mAdapter.getRemovedItemList()) {
                    mRoom.servicedItemModel().deleteServicedItem(name);
                }

                // Update the price and memo field of ServicedItemEntity
                for(ServicedItemDao.ServicedItem item : mAdapter.getUpdateItemList()) {
                    log.i("item price and memo: %s, %s", item.itemPrice, item.itemMemo);
                    mRoom.servicedItemModel().uppdateServicedItem(serviceId, item.itemPrice, item.itemMemo);
                }
            }

            mRoom.expenseBaseModel().updateExpenseBase(
                    stmts.rowId, stmts.totalExpense, stmts.dateTime, stmts.mileage
            );


            Bundle result = new Bundle();
            result.putString("mode", "update");
            result.putParcelable("parcelable", stmts);
            getParentFragmentManager().setFragmentResult("requestExpense", result);
            dialog.dismiss();
        });

        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, "CANCEL", (dlg, which) -> dialog.dismiss());

        return dialog;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if(category == Category.GasExpense) return;
        // Query serviced items which should get the primary key of the service manager entity.
        // then query the SerivedItemEntity with the key as foreign key.
        serviceId = mRoom.expenseBaseModel().getServicedItemId(stmts.rowId);
        mRoom.servicedItemModel().queryServicedItemById(serviceId).observe(getViewLifecycleOwner(), items -> {
            log.i("query serviced item: %s, %s", items.get(position).itemPrice, items.get(position).itemMemo);
            this.itemList = items;
            mAdapter = new ServicedItemListAdapter(binding.tvPayment, itemList);
            mAdapter.setViewEnabled(false);
            binding.listviewServicedItem.setAdapter(mAdapter);
            // Create the spinner to show the service item which excludes already serviced
            // items.
            try {
                //String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
                //JSONArray jsonArray = new JSONArray(jsonServiceItems);
                createServiceItemSpinner();
            } catch(JSONException e) { e.printStackTrace(); }

            binding.imgbtnAddItem.setEnabled(false);
            binding.spinnerAddItem.setEnabled(false);

            binding.imgbtnAddItem.setOnClickListener(v -> {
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

        });
    }


    @Override
    public void onFocusChange(View view, boolean hasFocus) {
        if(view instanceof EditText) {
            EditText et = (EditText)view;
            if(hasFocus) {
                tempString = et.getText().toString();
                et.getText().clear();
                // In case the input type of an EditText is NumberDecimal, which means TYPE_CLASS_NUMBER
                // or TYPE_NUMBER_FLAG_DECIMAL,
                //final int inputType = InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_CLASS_NUMBER;
                //if(et.getInputType() == inputType) et.setText("0");
                //else et.getText().clear();

            } else {
                if(TextUtils.isEmpty(et.getText())) et.setText(tempString);
                else if(category == Category.GasExpense){
                    int total = 0;
                    // Calculate the total sum based on adding each item price in
                    for(View v1 : binding.layoutGas.getTouchables()) {
                        if(v1 instanceof EditText) {
                            String number = ((EditText)v1).getText().toString().replaceAll(",", "");
                            try {total += Integer.parseInt(number);}
                            catch(NumberFormatException e) {e.printStackTrace();}
                        }
                    }

                    binding.tvPayment.setText(df.format(total));
                }
            }
        }
    }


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


    // Adapter for enlisting serviced items
    private static class ServicedItemListAdapter extends BaseAdapter implements View.OnFocusChangeListener {

        private DialogExpenseStmtItemsBinding itemBinding;
        private final List<ServicedItemDao.ServicedItem> itemList;
        private final List<String> removedItemList;
        private final TextView tvPayment;
        private boolean isEnabled;
        private String tempString;

        private static class ViewHolder {
            TextView itemName;
            EditText itemPrice;
            EditText itemMemo;
            ImageButton imgbtnDel;

            public ViewHolder(View view) {
                itemName = (TextView)view.findViewById(R.id.tv_serviced_name);//itemBinding.tvServicedName;
                itemPrice = (EditText)view.findViewById(R.id.et_serviced_price);//itemBinding.etServicedPrice;
                itemMemo = (EditText)view.findViewById(R.id.et_serviced_memo);//itemBinding.etServciedMemo;
                imgbtnDel = (ImageButton)view.findViewById(R.id.btn_del_item);//itemBinding.btnDelItem;
            }
        }

        public ServicedItemListAdapter(TextView tvPayment, List<ServicedItemDao.ServicedItem> itemList)
        {
            this.itemList = itemList;
            this.tvPayment = tvPayment;
            removedItemList = new ArrayList<>();
        }

        void setViewEnabled(boolean isEnabled) {
            this.isEnabled = isEnabled;
            //notifyDataSetChanged();
        }

        @Override
        public int getCount() { return itemList.size();}
        @Override
        public Object getItem(int position) { return itemList.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            ViewHolder holder;
            Context context = parent.getContext();

            if(convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.dialog_expense_stmt_items, parent, false);
                holder = new ViewHolder(convertView);
                convertView.setTag(holder);

            } else holder = (ViewHolder)convertView.getTag();

            holder.itemPrice.setTag(pos);
            holder.itemName.setText(itemList.get(pos).itemName);
            holder.itemPrice.setText(df.format(itemList.get(pos).itemPrice));
            holder.itemMemo.setText(itemList.get(pos).itemMemo);

            holder.itemPrice.setEnabled(isEnabled);
            holder.itemMemo.setEnabled(isEnabled);
            holder.imgbtnDel.setEnabled(isEnabled);

            // When clicking the edit button, set the edittexts to the outlined background, which
            // is notified of
            if(isEnabled) {
                int outline = R.drawable.state_view_focus;
                holder.itemPrice.setBackground(ContextCompat.getDrawable(context, outline));
                holder.itemMemo.setBackground(ContextCompat.getDrawable(context, outline));
            }

            //holder.itemPrice.addTextChangedListener(new NumberTextWatcher(holder.itemPrice));
            holder.itemPrice.setOnFocusChangeListener(this);
            holder.imgbtnDel.setOnClickListener(view -> {
                removedItemList.add(itemList.get(pos).itemName);
                itemList.remove(pos);

                int total = calcRemovedItem(tvPayment.getText(), holder.itemPrice.getText());
                tvPayment.setText(df.format(total));
                notifyDataSetChanged();
            });

            return convertView;
        }


        @Override
        public void onFocusChange(View view, boolean hasFocus) {
            log.i("Focus Change in the adapter: %s", hasFocus);
            EditText et = (EditText)view;
            //et.addTextChangedListener(new NumberTextWatcher(et));
            if(hasFocus) {
                tempString = et.getText().toString();
                //et.getText().clear();
            } else {
                if(TextUtils.isEmpty(et.getText())) et.setText(tempString);
                else {
                    final int position = (int)view.getTag();
                    String price = et.getText().toString().replaceAll(",", "");
                    itemList.get(position).itemPrice = Integer.parseInt(price);
                    itemList.get(position).itemMemo = et.getText().toString();

                    setTotalPayment();
                }
            }
        }

        private void setTotalPayment() {
            int total = 0;
            for(int i = 0; i < itemList.size(); i++ ) total += itemList.get(i).itemPrice;
            tvPayment.setText(df.format(total));
        }

        private int calcRemovedItem(CharSequence total, CharSequence sub) {
            int totalPayment = Integer.parseInt(total.toString().replaceAll(",", ""));
            int subPayment = Integer.parseInt(sub.toString().replaceAll(",", ""));
            return totalPayment - subPayment;
        }

        private List<String> getRemovedItemList() {
            return removedItemList;
        }

        private List<ServicedItemDao.ServicedItem> getUpdateItemList() {
            return this.itemList;
        }

    }
}
