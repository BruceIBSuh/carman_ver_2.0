package com.silverback.carman.views;

import android.content.Context;
import android.util.AttributeSet;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class ServiceItemRecyclerView extends RecyclerView {

    public ServiceItemRecyclerView(Context context) {
        super(context);
    }

    public ServiceItemRecyclerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttribute(context);
    }

    public ServiceItemRecyclerView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        getAttribute(context);
    }

    private void getAttribute(Context context) {
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(context);
        setLayoutManager(layoutManager);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
    }
}
