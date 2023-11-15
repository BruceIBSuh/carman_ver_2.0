package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.NUM_BOARD_PAGES;

import android.util.SparseArray;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.BoardPagerFragment;

import java.util.ArrayList;
import java.util.List;

public class BoardPagerAdapter extends FragmentStateAdapter {

    @Keep
    private BoardPagerFragment boardPagerFragment;
    private final String userId;
    private final int autoId;
    private final ArrayList<String> autofilter;
    private final SparseArray<BoardPagerFragment> sparseArray;

    public BoardPagerAdapter(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle,
                             int autoId, String userId, ArrayList<String> autofilter) {
        super(fm, lifecycle);
        this.userId = userId;
        this.autoId = autoId;
        this.autofilter = autofilter;
        sparseArray = new SparseArray<>(getItemCount());
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        boardPagerFragment = BoardPagerFragment.newInstance(position, userId, autoId, autofilter);
        sparseArray.put(position, boardPagerFragment);
        return sparseArray.get(position);
    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position);
        else {
            for(Object payload : payloads) {
                if(payload instanceof ArrayList<?>) {
                    ArrayList<?> tempList = (ArrayList<?>)payload;
                    ArrayList<String> autofilter = new ArrayList<>();
                    for(Object obj : tempList) autofilter.add((String)obj);
                    int page = sparseArray.indexOfKey(position);
                    sparseArray.valueAt(page).resetAutoFilter(autofilter);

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
