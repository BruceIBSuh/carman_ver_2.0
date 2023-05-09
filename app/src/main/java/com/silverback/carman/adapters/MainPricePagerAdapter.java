package com.silverback.carman.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.adapter.FragmentViewHolder;

import com.silverback.carman.fragments.MainPricePagerFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

/*
 * This class is a viewpager adapter that displays the gas price of a region and a station set as
 * the place of interest in each page, the fragment of which is defined in MainPricePagerFragment as
 * a single fragment with different values.
 *
 * FragmentStatePagerAdapter destroy the entire fragment when it is not visible, keeping the saved
 * state of the fragment, thus use much less memory compared with FragmentPagerAdapter.
 *
 * The apdater may react when the spinner selects a  new fuel code or users sets or changes the
 * first-set favorite gas station in PreferenceActivity, which is notified by favoritePriceComplete()
 * of OpinetViewModel in GeneralFragment.
 */

public class MainPricePagerAdapter extends FragmentStateAdapter {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainPricePagerAdapter.class);

    private enum PricePage { DISTRICT, FAVORITE }

    private MainPricePagerFragment districtFragment;
    private MainPricePagerFragment favStationFragment;
    private String fuelCode;
    private boolean isGasPriceUpdated;


    public MainPricePagerAdapter(FragmentActivity fa) {
        super(fa);
    }
    // Invoked when the spinner changes or users reset the top priority gas station.
    public void setFuelCode(String fuelCode) {
        this.fuelCode = fuelCode;
    }

//    public void checkGasPriceUpdate(boolean isUpdated) {
//        this.isGasPriceUpdated = isUpdated;
//    }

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
