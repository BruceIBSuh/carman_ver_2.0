package com.silverback.carman.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

public class PostingRecyclerView extends RecyclerView {

    private View mEmptyView;

    public PostingRecyclerView(Context context) {
        super(context);
    }
    public PostingRecyclerView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }
    public PostingRecyclerView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    private void initEmptyView() {
        if(mEmptyView != null) {
            int emptyView = (getAdapter() == null || getAdapter().getItemCount() == 0)? VISIBLE : GONE;
            int thisView = (getAdapter() == null || getAdapter().getItemCount() == 0)? GONE : VISIBLE;
            mEmptyView.setVisibility(emptyView);
            PostingRecyclerView.this.setVisibility(thisView);
        }
    }

    AdapterDataObserver dataObserver = new AdapterDataObserver(){
        @Override
        public void onChanged(){
            super.onChanged();
            initEmptyView();
        }

        @Override
        public void onItemRangeInserted(int positionStart, int itemCount) {
            super.onItemRangeInserted(positionStart, itemCount);
            initEmptyView();
        }

        @Override
        public void onItemRangeRemoved(int positionStart, int itemCount) {
            super.onItemRangeRemoved(positionStart, itemCount);
            initEmptyView();
        }
    };

    @Override
    public void setAdapter(Adapter adapter) {
        Adapter<?> oldAdapter = getAdapter();
        super.setAdapter(adapter);

        if (oldAdapter != null) {
            oldAdapter.unregisterAdapterDataObserver(dataObserver);
        }

        if (adapter != null) {
            adapter.registerAdapterDataObserver(dataObserver);
        }
    }
}
