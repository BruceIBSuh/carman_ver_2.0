package com.silverback.carman.adapters;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import java.util.List;

public class LongClickBaseAdapter extends BaseAdapter {


    private final List<String> items;
    private final ItemClickListener mListener;

    public interface ItemClickListener {
        void onItemLongClicked(View view);
        void onItemClicked(View view);
    }

    public LongClickBaseAdapter(List<String> items, ItemClickListener listener) {
        this.items = items;
        this.mListener = listener;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public String getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        convertView.setClickable(false);
        convertView.setLongClickable(false);
        return convertView;
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        //ususal stuffs
        convertView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onItemClicked(v);
                }
            }
        });


        convertView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (mListener != null) {
                    mListener.onItemLongClicked(v);
                }
                return true;
            }
        });

        return convertView;
    }
}
