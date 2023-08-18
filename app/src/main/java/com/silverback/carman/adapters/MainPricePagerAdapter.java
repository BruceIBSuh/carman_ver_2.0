package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.MainPricePagerFragment;

import java.util.List;

public class MainPricePagerAdapter extends FragmentStateAdapter {

    private enum PricePage { DISTRICT, FAVORITE }

    private MainPricePagerFragment districtFragment;
    private MainPricePagerFragment favStationFragment;
    private String fuelCode;


    public MainPricePagerAdapter(FragmentActivity fa) {
        super(fa);
    }

    public void setFuelCode(String fuelCode) {
        this.fuelCode = fuelCode;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        MainPricePagerFragment.PagerEnum fragment = MainPricePagerFragment.PagerEnum.values()[position];
        switch(fragment) {
            case DISTRICT: return districtFragment = MainPricePagerFragment.getInstance(fuelCode, 0);
            case FAVORITE: return favStationFragment = MainPricePagerFragment.getInstance(fuelCode, 1);
            default: return MainPricePagerFragment.getInstance(fuelCode, position);
        }

    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads){
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else if(payloads.get(0) instanceof String) {
            switch(PricePage.values()[position]) {
                case DISTRICT:
                    districtFragment.loadGasPrice(0, (String)payloads.get(0));
                    break;
                case FAVORITE:
                    favStationFragment.loadGasPrice(1, (String)payloads.get(0));
                    break;
            }
        }
    }

    @Override
    public int getItemCount() {
        return MainPricePagerFragment.PagerEnum.values().length;
    }
}
