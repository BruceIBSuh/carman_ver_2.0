package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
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
import com.silverback.carman.viewmodels.FragmentSharedModel;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseStmtsDialog extends DialogFragment implements View.OnClickListener  {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsDialog.class);
    private enum Category { GasExpense, ServiceExpense }

    private Context context;
    //private AlertDialog dialog;
    private Dialog dialog;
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
    private DecimalFormat df;

    private List<Integer> etList;
    private List<String> spinnerList;
    private ServicedItemListAdapter mAdapter;
    private ArrayAdapter<String> spinnerAdapter;

    private long serviceId;
    private int position;
    private boolean isEditMode;
    private String tempString;

    @Keep
    private ExpenseStmtsDialog() {}

    public static ExpenseStmtsDialog newInstance() {
        return new ExpenseStmtsDialog();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();

        mRoom = CarmanDatabase.getDatabaseInstance(context);
        mSettings = PreferenceManager.getDefaultSharedPreferences(context);
        fragmentViewModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        fm = getChildFragmentManager();
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
        df.applyPattern("#,###");
        etList = new ArrayList<>();

        this.position = requireArguments().getInt("position");
        this.stmts = requireArguments().getParcelable("stmts");
        this.isEditMode = false;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding.imgbtnEdit.setOnClickListener(this);
        binding.imgbtnTrash.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(v -> dismiss());
        binding.btnConfirm.setOnClickListener(v -> {
            stmts.mileage = Integer.parseInt(binding.etOdometer.getText().toString().replace(",", ""));
            stmts.totalExpense = Integer.parseInt(binding.tvPayment.getText().toString().replace(",", ""));

            if(category == Category.GasExpense) {
                String name = binding.etStation.getText().toString();
                String memo = binding.tvMiscMemo.getText().toString();
                int gas = Integer.parseInt(binding.etGasPayment.getText().toString().replace(",", ""));
                int wash = Integer.parseInt(binding.etCarwashPayment.getText().toString().replace(",", ""));
                int extra = Integer.parseInt(binding.etMiscPayment.getText().toString().replace(",", ""));

                mRoom.expenseBaseModel().updateGas(stmts.rowId, name, gas, wash, extra, memo);

            } else if(category == Category.ServiceExpense) {
                stmts.serviceCenter = binding.etStation.getText().toString();
                mRoom.expenseBaseModel().updateService(stmts.rowId, stmts.serviceCenter);

                if(mAdapter.removedItemList.size() > 0) {
                    for(String name : mAdapter.removedItemList) {
                        mRoom.servicedItemModel().deleteServicedItem(serviceId, name);
                    }
                }

                if(addedItemList != null && addedItemList.size() > 0) {
                    mRoom.servicedItemModel().insertServicedItems(addedItemList);
                }

                for(ServicedItemDao.ServicedItem item : itemList) {
                    long serviceId = mRoom.serviceManagerModel().getServicedItemId(stmts.rowId);
                    mRoom.servicedItemModel().uppdateServicedItem (
                            serviceId, item.itemName, item.itemPrice, item.itemMemo
                    );
                }
            }

            mRoom.expenseBaseModel().updateExpenseBase (
                    stmts.rowId, stmts.totalExpense, stmts.dateTime, stmts.mileage
            );

            Bundle result = new Bundle();
            result.putString("mode", "update");
            result.putParcelable("parcelable", stmts);
            getParentFragmentManager().setFragmentResult("stmts", result);
            dialog.dismiss();
        });

        return binding.getRoot();
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle bundle) {
        super.onCreateDialog(bundle);
        setCancelable(false);
        binding = DialogExpenseStmtsBinding.inflate(getLayoutInflater());

        for(View view : binding.getRoot().getTouchables()) {
            if(view instanceof EditText) {
                etList.add(view.getId());
                view.setEnabled(false);
            }
        }

        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        binding.etDatetime.setText(sdf.format(stmts.dateTime));
        binding.etOdometer.setText(df.format(stmts.mileage));
        binding.tvPayment.setText(df.format(stmts.totalExpense));

        //binding.imgbtnEdit.setOnClickListener(this);
        //binding.imgbtnTrash.setOnClickListener(this);
        binding.etOdometer.setOnClickListener(this);
        binding.etDatetime.setOnClickListener(v -> {
            ((ExpenseActivity)requireActivity()).setCustomTime(binding.getRoot());
            fragmentViewModel.getCustomDateAndTime().observe(this, calendar -> {
                binding.etDatetime.setText(sdf.format(calendar.getTimeInMillis()));
                stmts.dateTime = calendar.getTimeInMillis();
            });
        });

        category = Category.values()[stmts.category];
        switch (category) {
            case GasExpense -> {
                binding.layoutGas.setVisibility(View.VISIBLE);
                binding.layoutMemo.setVisibility(View.VISIBLE);
                binding.listviewServicedItem.setVisibility(View.GONE);
                binding.imgbtnAddItem.setVisibility(View.GONE);
                binding.spinnerSvcitem.setVisibility(View.GONE);
                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_gas));
                binding.etStation.setText(stmts.stnName);
                binding.etGasPayment.setOnClickListener(this);
                binding.etCarwashPayment.setOnClickListener(this);
                binding.etMiscPayment.setOnClickListener(this);
                binding.tvMiscMemo.setOnClickListener(v -> {
                    String title = binding.labelMemo.getText().toString();
                    int maxLength = (int) FirebaseRemoteConfig.getInstance().getLong("memo_length_misc");
                    ((ExpenseActivity) context).showMemoPad(fm, v, title, maxLength);
                    fm.setFragmentResultListener("memoPad", ExpenseStmtsDialog.this, (req, res) ->
                            binding.tvMiscMemo.setText(res.getString("memo"))
                    );
                });
                mRoom.gasManagerModel().loadGasExpense(stmts.rowId).observe(this, data -> {
                    binding.etGasPayment.setText(df.format(data.gasPayment));
                    binding.etCarwashPayment.setText(df.format(data.washPayment));
                    binding.etMiscPayment.setText(df.format(data.extraPayment));
                    binding.tvMiscMemo.setText(data.extraDetail);
                });
                for (View view : binding.layoutGas.getTouchables()) {
                    if (view instanceof EditText) etList.add(view.getId());
                }
            }

            case ServiceExpense -> {
                binding.layoutGas.setVisibility(View.GONE);
                binding.layoutMemo.setVisibility(View.GONE);
                binding.listviewServicedItem.setVisibility(View.VISIBLE);
                binding.imgbtnAddItem.setVisibility(View.VISIBLE);
                binding.spinnerSvcitem.setVisibility(View.VISIBLE);
                binding.labelStnName.setText(getString(R.string.stat_dlg_stn_svc));
                binding.etStation.setText(stmts.serviceCenter);
                binding.imgbtnAddItem.setOnClickListener(this);
                serviceId = mRoom.serviceManagerModel().getServicedItemId(stmts.rowId);
                itemList = mRoom.servicedItemModel().queryServicedItemById(serviceId);
                binding.imgbtnAddItem.setEnabled(false);
                binding.spinnerSvcitem.setEnabled(false);
                mAdapter = new ServicedItemListAdapter();
                binding.listviewServicedItem.setAdapter(mAdapter);
                try {
                    spinnerAdapter = createServiceItemSpinner();
                    mAdapter.setSpinnerAdapter(spinnerAdapter);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }

        /*
        dialog = new AlertDialog(context) {
            @Override
            public void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
            }
        };

         */

        dialog = new Dialog(requireContext(), android.R.style.Theme_Material_NoActionBar_Fullscreen);
        dialog.setCancelable(false);
        //dialog.setView(binding.getRoot());
        /*
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, getString(R.string.btn_cancel), (dlg, which) -> dialog.dismiss());
        dialog.setButton(DialogInterface.BUTTON_POSITIVE, getString(R.string.btn_confirm), (dlg, which) -> {
            stmts.mileage = Integer.parseInt(binding.etOdometer.getText().toString().replace(",", ""));
            stmts.totalExpense = Integer.parseInt(binding.tvPayment.getText().toString().replace(",", ""));

            if(category == Category.GasExpense) {
                String name = binding.etStation.getText().toString();
                String memo = binding.tvMiscMemo.getText().toString();
                int gas = Integer.parseInt(binding.etGasPayment.getText().toString().replace(",", ""));
                int wash = Integer.parseInt(binding.etCarwashPayment.getText().toString().replace(",", ""));
                int extra = Integer.parseInt(binding.etMiscPayment.getText().toString().replace(",", ""));

                mRoom.expenseBaseModel().updateGas(stmts.rowId, name, gas, wash, extra, memo);

            } else if(category == Category.ServiceExpense) {
                stmts.serviceCenter = binding.etStation.getText().toString();
                mRoom.expenseBaseModel().updateService(stmts.rowId, stmts.serviceCenter);

                if(mAdapter.removedItemList.size() > 0) {
                    for(String name : mAdapter.removedItemList) {
                        mRoom.servicedItemModel().deleteServicedItem(serviceId, name);
                    }
                }

                if(addedItemList != null && addedItemList.size() > 0) {
                    mRoom.servicedItemModel().insertServicedItems(addedItemList);
                }

                for(ServicedItemDao.ServicedItem item : itemList) {
                    long serviceId = mRoom.serviceManagerModel().getServicedItemId(stmts.rowId);
                    mRoom.servicedItemModel().uppdateServicedItem (
                            serviceId, item.itemName, item.itemPrice, item.itemMemo
                    );
                }
            }

            mRoom.expenseBaseModel().updateExpenseBase (
                    stmts.rowId, stmts.totalExpense, stmts.dateTime, stmts.mileage
            );

            Bundle result = new Bundle();
            result.putString("mode", "update");
            result.putParcelable("parcelable", stmts);
            getParentFragmentManager().setFragmentResult("stmts", result);
            dialog.dismiss();
        });
        */
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        InputMethodManager imm = (InputMethodManager)
                context.getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        if(dialog != null) {
            //dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            binding.btnConfirm.setEnabled(false);
        }
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if(addedItemList != null) addedItemList.clear();
        if(mAdapter != null) mAdapter = null;
        binding = null;
    }


    @Override
    public void onClick(View v) {
        if(v instanceof ImageButton) {
            if(v.getId() == R.id.imgbtn_edit) {
                log.i("edit button clicked");
                isEditMode = !isEditMode;
                //dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(isEditMode);
                binding.btnConfirm.setEnabled(isEditMode);

                int bgAddItem = (isEditMode)? R.drawable.btn_add_on : R.drawable.btn_add_off;
                int bg = (isEditMode)?R.drawable.state_view_focus:android.R.color.transparent;

                binding.imgbtnAddItem.setBackgroundResource(bgAddItem);

                for(int id : etList) {
                    EditText editText = binding.getRoot().findViewById(id);
                    editText.setEnabled(isEditMode);
                    editText.setBackground(ContextCompat.getDrawable(context, bg));

                    editText.setOnFocusChangeListener((view, hasFocus) -> {
                        if(hasFocus) {
                            tempString = editText.getText().toString();
                            if(!TextUtils.isEmpty(editText.getText())) editText.getText().clear();
                        } else if(TextUtils.isEmpty(editText.getText())) editText.setText(tempString);
                    });
                }

                if(category == Category.ServiceExpense) {
                    binding.spinnerSvcitem.setEnabled(isEditMode);
                    binding.imgbtnAddItem.setEnabled(isEditMode);
                    mAdapter.setEditModeEnabled(isEditMode);
                } else if(category == Category.GasExpense) {
                    binding.tvMiscMemo.setBackgroundResource(bg);
                }

            } else if(v.getId() == R.id.imgbtn_trash) {
                String expense = (category == Category.GasExpense)?
                        getString(R.string.stat_dlg_exp_gas) : getString(R.string.stat_spinner_service);
                String msgWarning = String.format(getString(R.string.stat_dlg_delete_data), expense);
                Snackbar snackbar = Snackbar.make(v, msgWarning, Snackbar.LENGTH_LONG);
                snackbar.setActionTextColor(Color.WHITE);
                snackbar.setAction(R.string.confirm, view -> {
                    Bundle result = new Bundle();
                    result.putString("mode", "delete");
                    result.putInt("position", position);
                    result.putLong("baseId", stmts.rowId);
                    getParentFragmentManager().setFragmentResult("stmts", result);
                    dismiss();
                });
                snackbar.show();

            } else if(v.getId() == R.id.imgbtn_add_item) {
                ServicedItemDao.ServicedItem item = new ServicedItemDao.ServicedItem();
                item.itemName = binding.spinnerSvcitem.getSelectedItem().toString();
                item.itemPrice = 0;
                item.itemMemo = null;
                mAdapter.addServicedItem(item);

                if(addedItemList == null) addedItemList = new ArrayList<>();
                ServicedItemEntity entity = new ServicedItemEntity();
                entity.svcId = serviceId;
                entity.itemName = item.itemName;
                addedItemList.add(entity);

                spinnerList.remove(item.itemName);
                spinnerAdapter.notifyDataSetChanged();
                binding.spinnerSvcitem.setSelection(0);
            }

        } else if (v instanceof EditText) {
            String title = null;
            String type = null;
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

            ((ExpenseActivity)requireActivity()).showNumberPad(this, fm, v, title, type);
        }
    }

    public void setGasTotalPayment(View v, int payment) {
        int total = 0;
        for(View view : binding.layoutGas.getTouchables()) {
            if(v.getId() == view.getId()) total += payment;
            else {
                String number = ((EditText)view).getText().toString().replaceAll(",", "");
                total += Integer.parseInt(number);
            }
        }

        binding.tvPayment.setText(df.format(total));
    }

    private ArrayAdapter<String> createServiceItemSpinner() throws JSONException {
        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        JSONArray jsonArray = new JSONArray(jsonServiceItems);
        spinnerList = new ArrayList<>();
        List<String> servicedItemList = new ArrayList<>();

        for(int i = 0; i < itemList.size(); i++) servicedItemList.add(itemList.get(i).itemName);
        for(int i = 0; i < jsonArray.length(); i++) spinnerList.add(jsonArray.optJSONObject(i).optString("name"));
        spinnerList.removeAll(servicedItemList);

        spinnerAdapter = new ArrayAdapter<>(context, R.layout.spinner_expense_stmts, spinnerList);
        binding.spinnerSvcitem.setAdapter(spinnerAdapter);

        return spinnerAdapter;
    }

    public class ServicedItemListAdapter extends BaseAdapter {
        private ArrayAdapter<String> spinnerAdapter;
        private final List<String> removedItemList;
        private final FragmentManager fm;
        private final TextView tvTotalPayment;
        private boolean isEnabled;

        private class ViewHolder {
            TextView itemName;
            TextView itemPrice;
            TextView itemMemo;
            ImageButton imgbtnDel;

            ViewHolder(View view) {
                itemName = view.findViewById(R.id.tv_serviced_name);
                itemPrice = view.findViewById(R.id.tv_serviced_price);
                itemMemo = view.findViewById(R.id.tv_serviced_memo);
                imgbtnDel = view.findViewById(R.id.btn_del_item);
            }
        }

        public ServicedItemListAdapter() {
            this.tvTotalPayment = binding.tvPayment;
            this.removedItemList = new ArrayList<>();
            this.fm = getChildFragmentManager();
        }


        void setEditModeEnabled(boolean isEnabled) {
            this.isEnabled = isEnabled;
            notifyDataSetChanged();
        }

        void addServicedItem(ServicedItemDao.ServicedItem item) {
            itemList.add(item);
            notifyDataSetChanged();
        }

        void setSpinnerAdapter(ArrayAdapter<String> adapter) {
            this.spinnerAdapter = adapter;
        }

        @Override
        public int getCount() {
            return itemList.size();
        }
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
            holder.itemName.setLabelFor(R.id.tv_serviced_price);
            holder.itemPrice.setText(df.format(itemList.get(pos).itemPrice));
            holder.itemMemo.setText(itemList.get(pos).itemMemo);

            holder.itemPrice.setEnabled(isEnabled);
            holder.itemMemo.setEnabled(isEnabled);
            holder.imgbtnDel.setEnabled(isEnabled);
            int bgImgbtnDel = (isEnabled)?R.drawable.btn_del_on:R.drawable.btn_del_off;
            holder.imgbtnDel.setBackgroundResource(bgImgbtnDel);

            int bgOutline = (isEnabled)?R.drawable.state_view_focus:android.R.color.transparent;
            holder.itemPrice.setBackgroundResource(bgOutline);
            holder.itemMemo.setBackgroundResource(bgOutline);

            holder.itemPrice.setFocusable(false);
            holder.itemMemo.setFocusable(false);

            String name = itemList.get(pos).itemName;
            holder.itemPrice.setOnClickListener(v ->
                    ((ExpenseActivity)requireActivity()).showNumberPad(this, fm, v, name, "payment")
            );

            holder.itemMemo.setOnClickListener(v -> {
                int maxLength = (int)FirebaseRemoteConfig.getInstance().getLong("memo_length_misc");
                ((ExpenseActivity) requireActivity()).showMemoPad(fm, v, name, maxLength);
                fm.setFragmentResultListener("memoPad", ExpenseStmtsDialog.this, (req, res) -> {
                    holder.itemMemo.setText(res.getString("memo"));
                    itemList.get(pos).itemMemo = res.getString("memo");
                });
            });


            holder.imgbtnDel.setOnClickListener(view -> {
                if(view.getId() == R.id.btn_del_item) {
                    String itemName = itemList.get(pos).itemName;
                    if(!TextUtils.isEmpty(itemName)) removedItemList.add(itemName);

                    int removedPrice = itemList.get(pos).itemPrice;
                    int total = Integer.parseInt(tvTotalPayment.getText().toString().replace(",", ""));
                    tvTotalPayment.setText(df.format(total - removedPrice));

                    spinnerAdapter.add(itemName);
                    spinnerAdapter.notifyDataSetChanged();

                    itemList.remove(pos);
                    notifyDataSetChanged();
                }
            });

            return convertView;
        }

        public void setServicedItemPayment(String itemName, int payment) {
            int total = 0;
            for(int i = 0; i < itemList.size(); i++) {
                if (itemList.get(i).itemName.equals(itemName)) itemList.get(i).itemPrice = payment;
                total += itemList.get(i).itemPrice;
            }

            this.tvTotalPayment.setText(df.format(total));
        }


    }
}
