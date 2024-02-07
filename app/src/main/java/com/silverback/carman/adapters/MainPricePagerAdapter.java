package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.MainGasPricePagerFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

public class MainPricePagerAdapter extends FragmentStateAdapter {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainPricePagerAdapter.class);

    private enum PricePage { DISTRICT, FAVORITE }

    private MainGasPricePagerFragment districtFragment;
    private MainGasPricePagerFragment favStationFragment;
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

        MainGasPricePagerFragment.PagerEnum fragment = MainGasPricePagerFragment.PagerEnum.values()[position];
        return switch (fragment) {
            case DISTRICT -> districtFragment = MainGasPricePagerFragment.getInstance(fuelCode, 0);
            case FAVORITE -> favStationFragment = MainGasPricePagerFragment.getInstance(fuelCode, 1);
        };

    }

    @Override
    public void onBindViewHolder(@NonNull FragmentViewHolder holder, int position,
                                 @NonNull List<Object> payloads){
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else if(payloads.get(0) instanceof String) {
            switch (PricePage.values()[position]) {
                case DISTRICT -> districtFragment.loadGasPrice(0, (String) payloads.get(0));
                case FAVORITE -> favStationFragment.loadGasPrice(1, (String) payloads.get(0));
            }
        }
    }

    @Override
    public int getItemCount() {
        return MainGasPricePagerFragment.PagerEnum.values().length;
    }
}
