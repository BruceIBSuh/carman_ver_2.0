package com.silverback.carman.adapters;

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
import java.util.List;

public class SettingSvcItemAdapter extends RecyclerView.Adapter<SettingSvcItemAdapter.ViewHolder>
        implements ItemTouchHelperCallback.RecyclerItemMoveListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingSvcItemAdapter.class);

    private final JSONArray jsonSvcItemArray;
    private final OnServiceItemAdapterCallback mCallback;
    private final SparseArray<String> sparseItemArray;
    private final int average;

    public interface OnServiceItemAdapterCallback {
        void dragServiceItem(int from, int to);
        void delServiceItem(int position);
        void changeServicePeriod(int position, SparseArray<String> value);
    }

    public SettingSvcItemAdapter(JSONArray jsonArray, int average,
                                 OnServiceItemAdapterCallback callback) {
        this.average = average;
        mCallback = callback;
        jsonSvcItemArray = jsonArray;
        sparseItemArray = new SparseArray<>();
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
                    log.i("sparseItemArray: %s", sparseItemArray);
                    if(sparseItemArray.size() > 0) {
                        mCallback.changeServicePeriod(position, sparseItemArray);
                    }
                }
            });

            holder.getMonth().setOnFocusChangeListener((v, hasFocus) -> {
                if(hasFocus) setServicePeriod(holder.getMonth(), holder.getMileage());
                else {
                    if(sparseItemArray.size() > 0) {
                        mCallback.changeServicePeriod(position, sparseItemArray);
                    }

                }
            });

        } catch(JSONException e) { e.printStackTrace();}
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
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
        return jsonSvcItemArray.length();
    }

    @Override
    public void onDragItem(int from, int to) {
        mCallback.dragServiceItem(from, to);
    }

    @Override
    public void onDeleteItem(final int pos) {
        mCallback.delServiceItem(pos);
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
                sparseItemArray.clear();
                sparseItemArray.put(0, etMileage.getHint().toString());
                sparseItemArray.put(1, month);
            }
        });
    }
}
