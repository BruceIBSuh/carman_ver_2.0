package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.NUM_BOARD_PAGES;
import static com.silverback.carman.BoardActivity.PAGINATION;

import android.content.Context;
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
        log.i("create fragment: %s", position);
        BoardPagerFragment fragment = BoardPagerFragment.newInstance(position, userId, autofilter);
        //fragmentList.add(fragment);
        //return fragmentList.get(position);
        sparseArray.put(position, fragment);
        log.i("sparse array: %s", sparseArray.indexOfKey(position));
        return sparseArray.get(position);
    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        log.i("onBindViewHolder: %s, %s", position, sparseArray.size());
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position);
        else {
            log.i("partial binding:%s, %s", position, payloads);
            for(Object payload : payloads) {
                if(payload instanceof ArrayList<?>) {
                    ArrayList<?> tempList = (ArrayList<?>)payload;//(ArrayList<?>)payloads.get(0);
                    ArrayList<String> autofilter = new ArrayList<>();
                    /* Unknown bug here
                     * java.lang.NullPointerException: Attempt to invoke virtual method
                     * 'void com.silverback.carman.fragments.BoardPagerFragment.resetAutoFilter
                     * (java.util.ArrayList)' on a null object reference
                     */
                    for(Object obj : tempList) autofilter.add((String)obj);
                    log.i("autofilter changed: %s, %s", position, autofilter);

                    // In case the autoclub button in MainActivity clicks, the index of the auto
                    // club page is to be 0, not 2. Therefore, get the index first, then based on it,
                    // get the autoclub fragment. Otherwise ArrayOutofBound exception occurs.
                    // In the regular process, the auto index will be 2 and this method is not called.
                    int page = sparseArray.indexOfKey(position);
                    sparseArray.valueAt(page).resetAutoFilter(autofilter);
                    log.i("posting page: %s, %s, %s", position, page, sparseArray.valueAt(page));
                    //sparseArray.get(2).resetAutoFilter(autofilter);

                    break;
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return NUM_BOARD_PAGES;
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
