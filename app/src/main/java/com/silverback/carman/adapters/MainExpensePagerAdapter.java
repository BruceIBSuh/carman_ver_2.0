package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.MainFeedPagerFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

public class MainExpensePagerAdapter extends FragmentStateAdapter {
    private static final LoggingHelper log = LoggingHelperFactory.create(MainExpensePagerAdapter.class);

    private static final int NUM_PAGES = Constants.NUM_FEED_EXPENSE;
    private int autoId;

    public MainExpensePagerAdapter(FragmentManager fm, Lifecycle lifecycle) {
        super(fm, lifecycle);
    }

    public void setAutoId(int autoId) {
        this.autoId = autoId;
        log.i("autoId passed in MainExpensePagerAdapter: %s", autoId);
    }

    @Override
    public int getItemCount() {
        return NUM_PAGES;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return MainFeedPagerFragment.newInstance(position, autoId);
        //return MainFeedPagerFragment.newInstance(position);

    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        log.i("MainExpensepagre position: %s", position);
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            log.i("MainExpensePagerAdapter notifyItemChanged: %s", payloads.get(0));
        }
    }

}
