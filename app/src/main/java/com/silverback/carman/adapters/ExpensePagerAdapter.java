package com.silverback.carman.adapters;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.silverback.carman.fragments.ExpenseGasFragment;
import com.silverback.carman.fragments.ExpenseServiceFragment;
import com.silverback.carman.fragments.ExpenseStmtsFragment;

public class ExpensePagerAdapter extends FragmentStateAdapter {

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

    public Fragment getCurrentFragment(int position) {
        return fragments[position];
    }

}
