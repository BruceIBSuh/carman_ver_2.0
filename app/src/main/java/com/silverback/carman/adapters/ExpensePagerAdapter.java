package com.silverback.carman.adapters;

import static androidx.recyclerview.widget.RecyclerView.NO_ID;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.ExpenseGasFragment;
import com.silverback.carman.fragments.ExpenseServiceFragment;
import com.silverback.carman.fragments.ExpenseStmtsFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.lang.ref.WeakReference;

// Adapter for ViewPager2 placed below the top frame, which displays ExpenseGasFragment,
// ExpenseServiceFragment, and ExpenseGraphFragment in order.
public class ExpensePagerAdapter extends FragmentStateAdapter {
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpensePagerAdapter.class);

    private int autoId;
    private int totalMileage;

    private final Fragment[] fragments = new Fragment[]{
            new ExpenseGasFragment(),
            new ExpenseServiceFragment(),
            new ExpenseStmtsFragment()
    };

    public ExpensePagerAdapter(FragmentManager fm, Lifecycle lifecycle) {
        super(fm, lifecycle);
    }
    public void setAutoParams(int autoId, int totalMileage) {
        this.autoId = autoId;
        this.totalMileage = totalMileage;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        Bundle bundle = new Bundle();
        bundle.putInt("autoId", autoId);
        bundle.putInt("totalMileage", totalMileage);
        fragments[position].setArguments(bundle);
        return fragments[position];
    }

    @Override
    public int getItemCount() {
        return fragments.length;
    }

    @Override
    public long getItemId(int position) {
        return fragments[position].hashCode();
    }

    /*
    @Override
    public boolean containsItem(long itemId){
        log.i("containsItem: %s", itemId != fragments[2].hashCode());
        return itemId != fragments[2].hashCode();
    }
     */

    public Fragment getCurrentFragment(int position) {
        return fragments[position];
    }

}
