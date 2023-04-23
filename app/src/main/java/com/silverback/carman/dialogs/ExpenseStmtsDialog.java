package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.ServicedItemDao;
import com.silverback.carman.database.ServicedItemEntity;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment implements View.OnClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);
    private enum Category { GasExpense, ServiceExpense }

    private Context context;
    private Category category;
    private CarmanDatabase mRoom;
    private SharedPreferences mSettings;
    private List<ServicedItemDao.ServicedItem> itemList;
    private List<ServicedItemEntity> addedItemList;
    private DialogExpenseStmtsBinding binding;
    private ExpenseBaseDao.ExpenseStatement stmts;
    private FragmentSharedModel fragmentViewModel;
    private FragmentManager fm;
    private SimpleDateFormat sdf;
    private static DecimalFormat df;
    private List<Integer> etList;
    private List<String> spinnerList;
    private ServicedItemListAdapter mAdapter;
    private ArrayAdapter<String> spinnerAdapter;

    private NumberPadDialog numPad;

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
        fm = getChildFragmentManager();
        df = (DecimalFormat) NumberFormat.getInstance();
        etList = new ArrayList<>(); // EditText list in the dialog

        this.position = requireArguments().getInt("position");
        this.stmts = requireArguments().getParcelable("stmts");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);
        setCancelable(false);

        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());

        // Make all the edittext views showing basic data disabled in the read mode.
        for(View view : binding.getRoot().getTouchables()) {
            if(view instanceof EditText) {
                etList.add(view.getId());
                view.setEnabled(false);
            }
        }

        // Set initial basic data which Gas and Service use in common.
        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.etDatetime.setText(sdf.format(stmts.dateTime));
        binding.etOdometer.setText(df.format(stmts.mileage));
        binding.tvPayment.setText(df.format(stmts.totalExpense));

        // Set dependent data by category
        category = Category.values()[stmts.category];
        switch(category) {
            case GasExpense:
                binding.layoutGas.setVisibility(View.VISIBLE);
                binding.layoutMemo.setVisibility(View.VISIBLE);
                binding.listviewServicedItem.setVisibility(View.GONE);
                binding.imgbtnAddItem.setVisibility(View.GONE);
                binding.spinnerSvcitem.setVisibility(View.GONE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_gas));
                binding.etStation.setText(stmts.stnName);

                // Query the gas expense data from GasManagerEntity
                mRoom.gasManagerModel().loadGasExpense(stmts.rowId).observe(this ,data -> {
                    binding.etGasPayment.setText(df.format(data.gasPayment));
                    binding.etCarwashPayment.setText(df.format(data.washPayment));
                    binding.etMiscPayment.setText(df.format(data.extraPayment));
                    binding.etMiscDetail.setText(data.extraDetail);
                });

                // Make edittext views which shows gas data disabled and add them in the list.
                for(View view : binding.layoutGas.getTouchables()) {
                    if(view instanceof EditText) {
                        //view.setEnabled(false);
                        etList.add(view.getId());
                    }
                }

                break;

            case ServiceExpense:
                binding.layoutGas.setVisibility(View.GONE);
                binding.layoutMemo.setVisibility(View.GONE);
                binding.listviewServicedItem.setVisibility(View.VISIBLE);
                binding.imgbtnAddItem.setVisibility(View.VISIBLE);
                binding.spinnerSvcitem.setVisibility(View.VISIBLE);

                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_svc));
                binding.etStation.setText(stmts.serviceCenter);
                binding.imgbtnAddItem.setOnClickListener(this);

                // Query serviced item data from ServicedItemEntity with the service id, which
                // gets from ServiceManagerEntity with the rowId.
                serviceId = mRoom.serviceManagerModel().getServicedItemId(stmts.rowId);
                log.i("service id: %s", serviceId);
                mRoom.servicedItemModel().queryServicedItemById(serviceId).observe(this, items -> {
                    log.i("servicedItem queried");
                    binding.imgbtnAddItem.setEnabled(false);
                    binding.spinnerSvcitem.setEnabled(false);

                    // Create BaseAdapter with serviced item data in it and disable the item listview
                    // until the edit button clicks.
                    this.itemList = items;
                    mAdapter = new ServicedItemListAdapter(binding.tvPayment, itemList);
                    mAdapter.setViewEnabled(false);
                    binding.listviewServicedItem.setAdapter(mAdapter);

                    // Create the spinner filled with the service item
                    try {
                        spinnerAdapter = createServiceItemSpinner();
                        mAdapter.setSpinnerAdapter(spinnerAdapter);
                    } catch(JSONException e) { e.printStackTrace(); }
                });

                break;
        }

        // AlertDialog.Builder shouldn't be used in order to override dispatchTouchEvent.
        AlertDialog dialog = new AlertDialog(requireActivity(), getTheme()) {
            @Override
            public boolean dispatchTouchEvent(@NonNull MotionEvent motionEvent) {
                if(getCurrentFocus() != null) {
                    View view = getCurrentFocus();
                    if(view instanceof EditText) {
                        view.clearFocus();
                        InputMethodManager imm = (InputMethodManager)
                                context.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                    }
                    return true;

                } else return super.dispatchTouchEvent(motionEvent);
            }
        };

        dialog.setCancelable(false);
        dialog.setView(binding.getRoot());

        // Event Hanlder which should be placed after Dialog.setView(View)
        binding.imgbtnEdit.setOnClickListener(this);
        binding.imgbtnTrash.setOnClickListener(this);
        binding.etDatetime.setOnClickListener(this);

        binding.etOdometer.setOnClickListener(this);
        binding.etGasPayment.setOnClickListener(this);
        binding.etCarwashPayment.setOnClickListener(this);
        binding.etMiscPayment.setOnClickListener(this);

        /*
        FragmentManager fm = getChildFragmentManager();
        ((ExpenseActivity)requireContext()).showNumberPad(fm, binding.etOdometer, getString(R.string.exp_label_odometer), "distance");
        ((ExpenseActivity)requireContext()).showNumberPad(fm, binding.etGasPayment, getString(R.string.stat_spinner_gas), "payment");
        ((ExpenseActivity)requireContext()).showNumberPad(fm, binding.etCarwashPayment, getString(R.string.main_feed_pager_wash), "payment");
        ((ExpenseActivity)requireContext()).showNumberPad(fm, binding.etMiscPayment, getString(R.string.gas_label_expense_misc), "payment");


        binding.etOdometer.setFocusable(false);
        binding.etOdometer.setOnClickListener(v ->
                showNumberPad(binding.etOdometer, getString(R.string.exp_label_odometer), "distance")
        );
        binding.etGasPayment.setFocusable(false);
        binding.etGasPayment.setOnClickListener(v ->
                showNumberPad(binding.etGasPayment, getString(R.string.stat_spinner_gas), "payment"));

        binding.etCarwashPayment.setFocusable(false);
        binding.etCarwashPayment.setOnClickListener(v -> showNumberPad(binding.etCarwashPayment));

        binding.etMiscPayment.setFocusable(false);
        binding.etMiscPayment.setOnClickListener(v -> showNumberPad(binding.etMiscPayment));


        binding.etOdometer.addTextChangedListener(new NumberTextWatcher(binding.etOdometer));
        binding.etGasPayment.addTextChangedListener(new NumberTextWatcher(binding.etGasPayment));
        binding.etCarwashPayment.addTextChangedListener(new NumberTextWatcher(binding.etCarwashPayment));
        binding.etMiscPayment.addTextChangedListener(new NumberTextWatcher(binding.etMiscPayment));
        */
        binding.etDatetime.setOnClickListener(v -> {
            ((ExpenseActivity)requireActivity()).setCustomTime(binding.getRoot());
            fragmentViewModel.getCustomDateAndTime().observe(this, calendar -> {
                binding.etDatetime.setText(sdf.format(calendar.getTimeInMillis()));
                stmts.dateTime = calendar.getTimeInMillis();
            });
        });

        // Dialog positive button which makes the statement updated or deleted by its category.
        dialog.setButton(DialogInterface.BUTTON_POSITIVE, getString(R.string.btn_confirm), (dlg, which) -> {
            stmts.mileage = Integer.parseInt(binding.etOdometer.getText().toString().replace(",", ""));
            stmts.totalExpense = Integer.parseInt(binding.tvPayment.getText().toString().replace(",", ""));

            if(category == Category.GasExpense) {
                //stmts.stnName = binding.etStation.getText().toString();
                String name = binding.etStation.getText().toString();
                String memo = binding.etMiscDetail.getText().toString();
                int gas = Integer.parseInt(binding.etGasPayment.getText().toString().replace(",", ""));
                int wash = Integer.parseInt(binding.etCarwashPayment.getText().toString().replace(",", ""));
                int extra = Integer.parseInt(binding.etMiscPayment.getText().toString().replace(",", ""));

                // Update the gas expense
                mRoom.expenseBaseModel().updateGas(stmts.rowId, name, gas, wash, extra, memo);

            } else if(category == Category.ServiceExpense) {
                // Update the service center name field of ServiceExpenseEntity
                stmts.serviceCenter = binding.etStation.getText().toString();
                mRoom.expenseBaseModel().updateService(stmts.rowId, stmts.serviceCenter);

                // In case any serviced items are removed, delete the servicd item from ServicedItemEntity
                for(String name : mAdapter.getRemovedItemList()) {
                    log.i("Removed Item: %s", name);
                    mRoom.servicedItemModel().deleteServicedItem(serviceId, name);
                }

                if(addedItemList != null && addedItemList.size() > 0) {
                    mRoom.servicedItemModel().insertServicedItems(addedItemList);
                }

                // Update the price and memo field of ServicedItemEntity
                for(ServicedItemDao.ServicedItem item : mAdapter.getUpdateItemList()) {
                    long serviceId = mRoom.serviceManagerModel().getServicedItemId(stmts.rowId);
                    log.i("item price and memo: %s, %s, %s", serviceId, item.itemPrice, item.itemMemo);
                    mRoom.servicedItemModel().uppdateServicedItem(serviceId, item.itemPrice, item.itemMemo);
                }
            }

            // Update the station basic data(totalExpense, dateTime, mileage) by category.
            mRoom.expenseBaseModel().updateExpenseBase(
                    stmts.rowId, stmts.totalExpense, stmts.dateTime, stmts.mileage
            );

            // Send updated basic data as parcelized to the parent fragment
            Bundle result = new Bundle();
            result.putString("mode", "update");
            result.putParcelable("parcelable", stmts);
            getParentFragmentManager().setFragmentResult("requestExpense", result);

            dialog.dismiss();
        });

        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, getString(R.string.btn_cancel),
                (dlg, which) -> dialog.dismiss()
        );





        return dialog;


    }

    // Fragments outlive their views. Make sure you clean up any references to the binding class
    // instance in the fragment's onDestroyView() method.
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


    @Override
    public void onClick(View v) {
        if(v instanceof ImageButton) {
            if(v.getId() == R.id.imgbtn_edit) {
                isEditMode = !isEditMode;
                for(int id : etList) {
                    EditText editText = binding.getRoot().findViewById(id);
                    editText.setEnabled(isEditMode);
                    int bg = (isEditMode)?R.drawable.state_view_focus:android.R.color.transparent;
                    editText.setBackground(ContextCompat.getDrawable(context, bg));
                    editText.setOnFocusChangeListener((view, hasFocus) -> {
                        if(hasFocus) {
                            tempString = editText.getText().toString();
                            if(!TextUtils.isEmpty(editText.getText())) editText.getText().clear();
                        } else if(TextUtils.isEmpty(editText.getText())) editText.setText(tempString);
                    });
                }

                binding.spinnerSvcitem.setEnabled(isEditMode);
                binding.imgbtnAddItem.setEnabled(isEditMode);

                if(mAdapter != null) {
                    mAdapter.setViewEnabled(isEditMode);
                    mAdapter.notifyDataSetChanged();
                }

            } else if(v.getId() == R.id.imgbtn_trash) {
                // Remove the serviced item
                String expense = (category == Category.GasExpense)?
                        getString(R.string.stat_dlg_exp_gas) : getString(R.string.stat_spinner_service);

                String msgWarning = String.format(getString(R.string.stat_dlg_delete_data), expense);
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

            } else if(v.getId() == R.id.imgbtn_add_item) {
                // On selecting an service item in the spinner, add the item in the list view. At the same
                // time, create ServicedItemEntity to insert the data.
                if(addedItemList == null) addedItemList = new ArrayList<>();
                ServicedItemEntity entity = new ServicedItemEntity();
                entity.svcId = serviceId;
                addedItemList.add(entity);

                ServicedItemDao.ServicedItem item = new ServicedItemDao.ServicedItem();
                item.itemName = binding.spinnerSvcitem.getSelectedItem().toString();
                //item.itemPrice = 0;
                //item.itemMemo = null;

                // Update the item list
                if(!mAdapter.isEnabled) mAdapter.setViewEnabled(true);
                mAdapter.addNewServicedItem(item);
                //binding.listviewServicedItem.setAdapter(mAdapter);

                // Remove the added item from the spinner and update the spinner.
                spinnerList.remove(item.itemName);
                spinnerAdapter.notifyDataSetChanged();
                binding.spinnerSvcitem.setSelection(0);

            }

        } else if (v instanceof TextView) {
            //if(v instanceof EditText) v.setFocusable(false);
            String title = "";
            String type = "";
            int payment;

            if(v == binding.etOdometer) {
                title = getString(R.string.exp_label_odometer);
                type = "distance";
            } else if(v == binding.etGasPayment) {
                title = getString(R.string.stat_spinner_gas);
                type = "payment";
            } else if(v == binding.etCarwashPayment) {
                title = getString(R.string.main_feed_pager_wash);
                type = "payment";
            } else if(v == binding.etMiscPayment) {
                title = getString(R.string.gas_label_expense_misc);
                type = "payment";
            }

            ((ExpenseActivity)requireActivity()).showNumberPad(fm, v, title, type);
            fragmentViewModel.getNumpadValue().observe(this, data -> {
                final int viewId = data.keyAt(0);
                final int value = data.valueAt(0);
                int total = 0;
                for(View view : binding.layoutGas.getTouchables()) {
                    if(view.getId() == viewId) total += value;
                    else {
                        String number = ((EditText)view).getText().toString().replaceAll(",", "");
                        total += Integer.parseInt(number);
                    }
                }

                binding.tvPayment.setText(df.format(total));

            });

        }
    }

    /*
    private void showNumberPad(EditText editText, String title, String type) {
        editText.setFocusable(false);
        editText.setOnClickListener(v -> {
            if(numPad == null) numPad = new NumberPadDialog();
            if(numPad.isAdded()) return;

            Bundle args = new Bundle();
            String value = editText.getText().toString();
            args.putInt("viewId", editText.getId());
            args.putString("initValue", value);
            args.putString("title", title);
            args.putString("type", type);
            numPad.setArguments(args);

            getChildFragmentManager().setFragmentResultListener("reqNumPad", this, (req, res) -> {
                int viewId = res.getInt("viewId");
                int number = res.getInt("number");
                editText.setText(df.format(number));
            });

            numPad.show(getChildFragmentManager(), "numberPad");
        });



        //editText.addTextChangedListener(new NumberTextWatcher(editText));


    }

     */

    private ArrayAdapter<String> createServiceItemSpinner() throws JSONException {
        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        JSONArray jsonArray = new JSONArray(jsonServiceItems);
        spinnerList = new ArrayList<>();
        List<String> servicedItemList = new ArrayList<>();

        for(int i = 0; i < itemList.size(); i++) servicedItemList.add(itemList.get(i).itemName);
        for(int i = 0; i < jsonArray.length(); i++) spinnerList.add(jsonArray.optJSONObject(i).optString("name"));
        spinnerList.removeAll(servicedItemList);

        spinnerAdapter = new ArrayAdapter<>(context, R.layout.expense_dialog_spinner, spinnerList);
        binding.spinnerSvcitem.setAdapter(spinnerAdapter);

        return spinnerAdapter;
    }

    // Adapter for enlisting serviced items
    public static class ServicedItemListAdapter extends BaseAdapter {

        private ArrayAdapter<String> spinnerAdapter;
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

            ViewHolder(View view) {
                itemName = view.findViewById(R.id.tv_serviced_name);
                itemPrice = view.findViewById(R.id.et_serviced_price);
                itemMemo = view.findViewById(R.id.et_serviced_memo);
                imgbtnDel = view.findViewById(R.id.btn_del_item);

                itemPrice.addTextChangedListener(new NumberTextWatcher(itemPrice));
            }
        }

        public ServicedItemListAdapter(TextView tvPayment, List<ServicedItemDao.ServicedItem> itemList)
        {
            this.itemList = itemList;
            this.tvPayment = tvPayment;
            removedItemList = new ArrayList<>();
        }

        // Set params and update the adapter.
        void setViewEnabled(boolean isEnabled) {
            this.isEnabled = isEnabled;
            notifyDataSetChanged();
        }

        void addNewServicedItem(ServicedItemDao.ServicedItem item) {
            itemList.add(item);
            notifyDataSetChanged();
        }

        void setSpinnerAdapter(ArrayAdapter<String> adapter) {
            this.spinnerAdapter = adapter;
        }

        @Override
        public int getCount() { return itemList.size();}
        @Override
        public Object getItem(int position) { return itemList.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            Context context = parent.getContext();
            ViewHolder holder;
            if(convertView == null) {
                convertView = LayoutInflater.from(context).inflate(
                        R.layout.dialog_expense_stmt_items, parent, false);
                holder = new ViewHolder(convertView);
                convertView.setTag(holder);

            } else holder = (ViewHolder)convertView.getTag();

            holder.itemName.setText(itemList.get(pos).itemName);
            holder.itemPrice.setText(df.format(itemList.get(pos).itemPrice));
            holder.itemMemo.setText(itemList.get(pos).itemMemo);

            holder.itemPrice.setEnabled(isEnabled);
            holder.itemMemo.setEnabled(isEnabled);
            holder.imgbtnDel.setEnabled(isEnabled);

            // When clicking the edit button, set the edittexts to the outlined background, which
            // is notified of
            int bg = (isEnabled)?R.drawable.state_view_focus:android.R.color.transparent;
            holder.itemPrice.setBackground(ContextCompat.getDrawable(context, bg));
            holder.itemMemo.setBackground(ContextCompat.getDrawable(context, bg));

            holder.itemPrice.setFocusable(false);
            //holder.itemPrice.addTextChangedListener(new NumberTextWatcher(holder.itemPrice));
            //holder.itemPrice.setOnClickListener(v -> ExpenseStmtsDialog.this.showNumberPad(holder.itemPrice));

            // Set tags to indicate the current position in the convertView.
            holder.itemPrice.setTag(pos);
            holder.itemMemo.setTag(pos);
            holder.imgbtnDel.setTag(pos);

            //holder.itemPrice.addTextChangedListener(new NumberTextWatcher(holder.itemPrice));
            holder.itemPrice.setOnFocusChangeListener((view, hasFocus) -> {
                EditText editText = (EditText)view;
                if(hasFocus) {
                    tempString = editText.getText().toString();
                    editText.getText().clear();
                } else {
                    if(TextUtils.isEmpty(editText.getText())) editText.setText(tempString);
                    else {
                        String price = editText.getText().toString().replace(",", "");
                        itemList.get(pos).itemPrice = Integer.parseInt(price);
                        int total = calcTotalPayment();
                        log.i("total sum: %s", total);
                        tvPayment.setText(df.format(total));
                    }
                }
            });

            holder.itemMemo.setOnFocusChangeListener((view, hasFocus) -> {
                EditText et = (EditText)view;
                if(hasFocus) {
                    tempString = et.getText().toString();
                    et.getText().clear();
                } else {
                    if(TextUtils.isEmpty(et.getText())) et.setText(tempString);
                    else itemList.get(pos).itemMemo = et.getText().toString();
                }
            });

            holder.imgbtnDel.setOnClickListener(view -> {
                if(view.getId() == R.id.btn_del_item) {
                    String itemName = itemList.get(pos).itemName;
                    removedItemList.add(itemName);

                    int removedPrice = itemList.get(pos).itemPrice;
                    int total = Integer.parseInt(tvPayment.getText().toString().replace(",", ""));
                    tvPayment.setText(df.format(total - removedPrice));

                    // Add the removed service item from the spinner and update
                    spinnerAdapter.add(itemName);
                    spinnerAdapter.notifyDataSetChanged();

                    itemList.remove(pos);
                    notifyDataSetChanged();
                }
            });

            return convertView;
        }

        private int calcTotalPayment() {
            int total = 0;
            for(int i = 0; i < itemList.size(); i++ ) total += itemList.get(i).itemPrice;
            log.i("total: %s", total);
            //tvPayment.setText(df.format(total));
            return total;
        }

        private List<String> getRemovedItemList() {
            return removedItemList;
        }

        private List<ServicedItemDao.ServicedItem> getUpdateItemList() {
            for(ServicedItemDao.ServicedItem item : itemList) {
                log.i("current items: %s, %s, %s", item.itemName, item.itemPrice, item.itemMemo);
            }
            return this.itemList;
        }

    }




}
