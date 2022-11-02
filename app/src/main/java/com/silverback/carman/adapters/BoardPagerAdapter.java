package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.AUTOCLUB;
import static com.silverback.carman.BoardActivity.NUM_PAGES;

import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.BoardActivity;
import com.silverback.carman.fragments.BoardPagerFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.List;

/*
 * REFACTOR: FragmentStatePagerAdapter(FragmentPagerAdapter) to FragmentStateAdapter
 * Extends FragmentStateAdapter abstract class, implementing the createFragment() to supply instances
 * of fragments therein as new pages and getitemCount()
 */


public class BoardPagerAdapter extends FragmentStateAdapter {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardPagerAdapter.class);

    // Objects
    private final String userId;
    private final ArrayList<String> autofilter;
    //private final List<BoardPagerFragment> fragmentList;
    private final SparseArray<BoardPagerFragment> sparseArray;

    public BoardPagerAdapter(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle,
                             String userId, ArrayList<String> autofilter) {
        super(fm, lifecycle);
        this.userId = userId;
        this.autofilter = autofilter;
        //fragmentList = new ArrayList<>();
        sparseArray = new SparseArray<>(getItemCount());

    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        BoardPagerFragment fragment = BoardPagerFragment.newInstance(position, userId, autofilter);
        //fragmentList.add(fragment);
        sparseArray.put(position, fragment);
        //return fragmentList.get(position);
        return sparseArray.get(position);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FragmentViewHolder holder, int position, @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            log.i("board partial binidng");
            for(Object payload : payloads) {
                log.i("payload: %s", payload);
                if(payload instanceof ArrayList<?>) {
                    ArrayList<?> tempList = (ArrayList<?>)payload;//(ArrayList<?>)payloads.get(0);
                    ArrayList<String> autofilter = new ArrayList<>();
                    for(Object obj : tempList) autofilter.add((String)obj);
                    //autoFragment.updateAutoFilter(autofilter);
                    //fragmentList.get(AUTOCLUB).resetAutoFilter(autofilter);
                    sparseArray.valueAt(position).resetAutoFilter(autofilter);

                    break;
                } else if(payload instanceof BoardPagerFragment) {
                    log.i("adapter creating boardpageradapter");
                    //fragmentList.add((BoardPagerFragment)payload);
                    sparseArray.put(position, (BoardPagerFragment)payload);
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return NUM_PAGES;
    }

    @Override
    public long getItemId(int position){
        return position;
    }

    @Override
    public boolean containsItem(long itemId) {
        return false;
    }

}
