package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.List;

public class MainListPopupAdapter extends BaseAdapter {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainListPopupAdapter.class);

    private final Context context;
    private final List<String> menuList;
    private List<Drawable> iconList;

    public MainListPopupAdapter(Context context, List<String> menuList, List<Drawable> iconList) {
        this.context = context;
        this.menuList = menuList;
        this.iconList= iconList;
    }

    @Override
    public int getCount() {
        return menuList.size();
    }

    @Override
    public Object getItem(int position) {
        return menuList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if(convertView == null) {
            holder = new ViewHolder();
            convertView = LayoutInflater.from(context).inflate(R.layout.main_popup_menu, parent, false);
            holder.tvMenuTitle = (TextView) convertView.findViewById(R.id.tv_popup_title);
            holder.menuIcon = (ImageView) convertView.findViewById(R.id.imgview_popup_menu);
            convertView.setTag(holder);

        } else holder = (ViewHolder) convertView.getTag();

        log.i("title: %s", menuList.get(position));
        holder.tvMenuTitle.setText(menuList.get(position));
        holder.menuIcon.setImageDrawable(iconList.get(position));


        return convertView;
    }

    public static class ViewHolder {
        private TextView tvMenuTitle;
        private ImageView menuIcon;
    }
}
