package com.silverback.carman.adapters;

import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.SettingCardviewChecklistBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.ItemTouchHelperCallback;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SettingSvcItemAdapter extends RecyclerView.Adapter<SettingSvcItemAdapter.ViewHolder>
        implements ItemTouchHelperCallback.RecyclerItemMoveListener {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(SettingSvcItemAdapter.class);

    // Objects & UIs
    private Context mContext;
    private List<JSONObject> svcItemList;
    private JSONArray jsonSvcItemArray;
    private OnServiceItemAdapterCallback mCallback;
    //private OnAdapterCallback mListener;

    private SparseArray<String> sparseItemArray;
    private int average;
    //private ViewGroup parent;


    // Interface
    public interface OnServiceItemAdapterCallback {
        void dragServiceItem(int from, int to);
        void delServiceItem(int position);
        void changeServicePeriod(int position, SparseArray<String> value);
    }

    // Constructor
    public SettingSvcItemAdapter(JSONArray jsonArray, int average,
                                 OnServiceItemAdapterCallback callback) {

        this.average = average;
        mCallback = callback;
        jsonSvcItemArray = jsonArray;
        svcItemList = new ArrayList<>();
        sparseItemArray = new SparseArray<>();

        for(int i = 0; i < jsonSvcItemArray.length(); i++) {
            svcItemList.add(jsonSvcItemArray.optJSONObject(i));
        }
    }

    protected static class ViewHolder extends RecyclerView.ViewHolder {
        private final SettingCardviewChecklistBinding binding;
        public ViewHolder(View view) {
            super(view);
            binding = SettingCardviewChecklistBinding.bind(view);
        }

        TextView getNumber() { return binding.tvNumber; }
        TextView getItemName() { return binding.tvName; }
        EditText getMileage() { return binding.etDefaultMileage; }
        EditText getMonth() { return binding.etDefaultMonth; }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View itemView = inflater.inflate(R.layout.setting_cardview_checklist, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        try {
            holder.getNumber().setText(String.valueOf(position + 1));
            holder.getItemName().setText(jsonSvcItemArray.getJSONObject(position).getString("name"));
            holder.getMileage().setHint(jsonSvcItemArray.getJSONObject(position).getString("mileage"));
            holder.getMonth().setHint(jsonSvcItemArray.getJSONObject(position).getString("month"));

            holder.getMileage().setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) setServiceMileage(holder.getMileage(), holder.getMonth());
                else {
                    log.i("lose mileage focus: %s", position);
                    if(position != 0) mCallback.changeServicePeriod(position, sparseItemArray);
                }
            });

            holder.getMonth().setOnFocusChangeListener((v, hasFocus) -> {
                if(hasFocus) setServicePeriod(holder.getMonth(), holder.getMileage());
                else {
                    log.i("lose month focus: %s", position);
                    if(position != 0) mCallback.changeServicePeriod(position, sparseItemArray);
                }
            });

        } catch(JSONException e) { e.printStackTrace();}
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        // Invalidte the textview for changing the number accroding to a new position as a oil of
        // dragging.
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            for(Object obj : payloads) {
                if(obj instanceof Boolean && ((Boolean) obj)) {
                    holder.getNumber().setText(String.valueOf(position + 1));
                }
            }
        }

    }

    @Override
    public int getItemCount() {
        // Kind of cheat coding to add a new item to ServiceItemList.
        svcItemList.add(jsonSvcItemArray.optJSONObject(jsonSvcItemArray.length()));
        return jsonSvcItemArray.length();

    }

    // The following 2 callback methods are invoked by ItemTouchHelperCallback.RecyclerItemMoveListener
    // to drag or swipe of the RecycerView items.
    @Override
    public void onDragItem(int from, int to) {
        /*
        if (from < to) for (int i = from; i < to; i++) Collections.swap(svcItemList, i, i + 1);
        else for (int i = from; i > to; i--) Collections.swap(svcItemList, i, i - 1);
         */
        //notifyItemRangeChanged(to, Math.abs(from - to) + 1, true);
        mCallback.dragServiceItem(from, to);
    }

    @Override
    public void onDeleteItem(final int pos) {
        mCallback.delServiceItem(pos);
        /*
        Snackbar snackbar = Snackbar.make(parent, "Do you really remove this item?", Snackbar.LENGTH_LONG);
        snackbar.setAction("REMOVE", v -> {
            mCallback.delServiceItem(pos);
            snackbar.dismiss();

        }).addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar snackkbar, int event) {
                if(event == Snackbar.Callback.DISMISS_EVENT_TIMEOUT) {
                    notifyItemChanged(pos);
                }
            }
        });

        snackbar.show();
        */
    }

    private void setServiceMileage(EditText etMileage, EditText etMonth) {
        etMileage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void afterTextChanged(Editable editable) {
                String mileage = (TextUtils.isEmpty(etMileage.getText()))
                        ? etMileage.getHint().toString()
                        : etMileage.getText().toString();
                log.i("mileage: %s", mileage);
                int month = (Integer.parseInt(mileage) * 12) / average;
                if(month > 0) {
                    etMonth.setText(String.valueOf(month));
                    sparseItemArray.clear();
                    sparseItemArray.put(0, mileage);
                    sparseItemArray.put(1, etMonth.getText().toString());
                }
            }
        });
    }

    private void setServicePeriod(EditText etMonth, EditText etMileage) {
        etMonth.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void afterTextChanged(Editable editable) {
                String month = (TextUtils.isEmpty(etMonth.getText())
                        ? etMonth.getHint().toString()
                        : etMonth.getText().toString());
                log.i("month: %s", month);
                sparseItemArray.clear();
                sparseItemArray.put(0, etMileage.getHint().toString());
                sparseItemArray.put(1, month);
            }
        });
    }



}
