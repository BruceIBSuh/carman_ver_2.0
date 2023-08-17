package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.ExpensePagerFragment;
import com.silverback.carman.utils.Constants;

import java.util.List;

public class ExpenseRecentAdapter extends FragmentStateAdapter{
    private int autoId;

    public ExpenseRecentAdapter(FragmentManager fm, Lifecycle lifecycle) {
        super(fm, lifecycle);
    }
    public void setAutoId(int autoId) {
        this.autoId = autoId;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return ExpensePagerFragment.getInstance(position, autoId);
    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    @Override
    public int getItemCount() {
        return Constants.NUM_RECENT_EXPENSES;
    }

}
