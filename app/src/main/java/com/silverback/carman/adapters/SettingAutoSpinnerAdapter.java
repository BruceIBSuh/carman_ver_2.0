package com.silverback.carman.adapters;

import android.content.Context;
import android.database.DataSetObserver;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.silverback.carman.R;
import com.silverback.carman.database.SettingPreferenceDao;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

public class SettingAutoSpinnerAdapter extends BaseAdapter {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingAutoSpinnerAdapter.class);

    private final Context context;
    private List<String> autoNameList;
    private SpinnerViewHolder viewHolder;
    private final ItemClickListener mListener;

    public interface ItemClickListener {
        void onItemLongClicked(View view, int position);
        void onItemClicked(View view, int position);
    }

    private static class SpinnerViewHolder {
        //ImageView autoIcon;
        TextView autoName;
    }

    public SettingAutoSpinnerAdapter(Context context, List<String> autoNameList) {
        this.context = context;
        this.autoNameList = autoNameList;
        this.mListener = (ItemClickListener) context;
    }

    @Override
    public int getCount() {
        return autoNameList.size();
    }

    @Override
    public String getItem(int position) {
        return autoNameList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if(convertView == null) {
            viewHolder = new SpinnerViewHolder();
            convertView = LayoutInflater.from(context).inflate(R.layout.spinner_autoname, parent, false);
            viewHolder.autoName = convertView.findViewById(R.id.setting_autoName);
            convertView.setTag(viewHolder);
            convertView.setClickable(false);

        } else viewHolder = (SpinnerViewHolder) convertView.getTag();

        viewHolder.autoName.setText(autoNameList.get(position));

        return convertView;
    }

    @Override
    public View getDropDownView(int position, View dropdownView, ViewGroup parent) {
        if(dropdownView == null) {
            viewHolder = new SpinnerViewHolder();
            dropdownView = LayoutInflater.from(context).inflate(R.layout.spinner_autoname_dropdown, parent, false);
            viewHolder.autoName = dropdownView.findViewById(R.id.autoname_dropdown);
            dropdownView.setTag(viewHolder);

        } else viewHolder = (SpinnerViewHolder) dropdownView.getTag();

        viewHolder.autoName.setText(autoNameList.get(position));

        // OnLongClickListener, OnClickListener event handler
        dropdownView.setOnClickListener(view -> {
            log.i("click listener: %s", position);
            mListener.onItemClicked(viewHolder.autoName, position);
        });

        dropdownView.setOnLongClickListener(view -> {
            log.i("long click listener");
            mListener.onItemLongClicked(viewHolder.autoName, position);
            return true;
        });

        return dropdownView;
    }

    public void addItem(int index, String autoName) {
        this.autoNameList.add(index, autoName);
    }
    public void changeItem(int index, String autoName) {
        this.autoNameList.set(index, autoName);
    }
    public void removeItem(String autoName) {
        this.autoNameList.remove(autoName);
    }



//    public void addAll(List<String> autoNameList) {
//        this.autoNameList = autoNameList;
//    }
//    public void clear() {
//        autoNameList.clear();
//    }

}
