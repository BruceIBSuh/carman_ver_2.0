package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.MainExpensePagerFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

public class MainExpensePagerAdapter extends FragmentStateAdapter {
    private static final LoggingHelper log = LoggingHelperFactory.create(MainExpensePagerAdapter.class);

    private static final int NUM_PAGES = Constants.NUM_FEED_EXPENSE;
    private int position;
    private int autoId;

    public MainExpensePagerAdapter(FragmentManager fm, Lifecycle lifecycle) {
        super(fm, lifecycle);
    }

    public void setInitParams(int autoId) {
        this.autoId = autoId;
    }



    @NonNull
    @Override
    public Fragment createFragment(int position) {
        this.position = position;
        return MainExpensePagerFragment.newInstance(position, autoId);
        //return MainExpensePagerFragment.newInstance(position);
    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        log.i("MainExpPagerAdapter position: %s", position);
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            log.i("MainExpensePagerAdapter notifyItemChanged: %s", payloads.get(0));
        }
    }

    @Override
    public int getItemCount() {
        return NUM_PAGES;
    }

}
