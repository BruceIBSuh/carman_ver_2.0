package com.silverback.carman.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.silverback.carman.MainActivity;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.databinding.MainPagerDistrictPriceBinding;
import com.silverback.carman.databinding.MainPagerStationPriceBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationFavRunnable;
import com.silverback.carman.threads.StationFavTask;
import com.silverback.carman.threads.ThreadManager2;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;

import java.util.List;

/**
 * This fragment is to display the gas prices of the district and the favorite station.
 */
public class MainPricePagerFragment extends Fragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainPricePagerFragment.class);

    // Constants
    private static final int DISTRICT_PRICE = 0;
    private static final int STATION_PRICE = 1;

    private CarmanDatabase room;
    private MainPagerDistrictPriceBinding distBinding;
    private MainPagerStationPriceBinding stnBinding;
    private StationFavTask favPriceTask;
    private OpinetViewModel opinetModel;
    private StationViewModel stnModel;

    private List<StationFavRunnable.OilPrice> savedPriceList;
    private FavProviderDao.FirstSetFavorite firstFavorte;

    private int page;
    private String fuelCode;


    // Constructor
    private MainPricePagerFragment() {
        // Default private construcotr leaving empty.
    }

    // ViewPager fragment should instantiate multiple MainPricePagerFragment which depends on
    // how many page the viewpager contains.
    public static MainPricePagerFragment getInstance(String fuelCode, int page) {
        MainPricePagerFragment fragment = new MainPricePagerFragment();
        Bundle args = new Bundle();
        args.putInt("page", page);
        args.putString("fuelCode", fuelCode);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        room = CarmanDatabase.getDatabaseInstance(getContext());
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        stnModel = new ViewModelProvider(this).get(StationViewModel.class);

        if(getArguments() != null) {
            page = getArguments().getInt("page");
            fuelCode = getArguments().getString("fuelCode");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedStateInstance) {
        MainActivity.PricePagerEnum fragment = MainActivity.PricePagerEnum.values()[page];
        switch(fragment) {
            case DISTRICT:
                distBinding = MainPagerDistrictPriceBinding.inflate(inflater);
                distBinding.sidoPriceView.addPriceView(fuelCode);
                distBinding.sigunPriceView.addPriceView(fuelCode);
                return distBinding.getRoot();

            case FAVORITE:
                stnBinding = MainPagerStationPriceBinding.inflate(inflater);
                room.favoriteModel().getFirstFav(Constants.GAS).observe(getViewLifecycleOwner(), firstFav -> {
                    if(firstFav == null || TextUtils.isEmpty(firstFav.providerId)) {
                        stnBinding.stnPriceView.removePriceView("No Favorite Station exists");
                    } else {
                        this.firstFavorte = firstFav;
                        log.i("conv type: %s", firstFav.convJsonToPriceList(firstFav.oilPrices));
                        //savedPriceList = firstFav.convJsonToPriceList(firstFav.oilPrices);

//                        for(StationFavRunnable.OilPrice price : savedPriceList) {
//                            log.i("price: %s, %s", price.getOilCode(), price.getPrice());
//                        }
                        favPriceTask = ThreadManager2.startFavTask(firstFav.providerId, stnModel);
                    }
                });

                return stnBinding.getRoot();
        }

        return null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        super.onViewCreated(view, state);

        stnModel.getFavStationInfo().observe(getViewLifecycleOwner(), info -> {
            List<StationFavRunnable.OilPrice>  currentPriceList = info.getOilPriceList();
            room.favoriteModel().getFirstFav(Constants.GAS).observe(getViewLifecycleOwner(), fav -> {
                if(fav == null) {
                    log.i("no fav saved");
                } else {
                    List<StationFavRunnable.OilPrice> savedPriceList = fav.convJsonToPriceList(fav.oilPrices);
                    log.i("saved fav: %s", savedPriceList.size());
                }
            });
            //if(savedPriceList == null) firstFavorte.convPriceListToJson(currentPriceList);
            //else {
                for(StationFavRunnable.OilPrice currentPrice : currentPriceList) {
                    log.i("current price: %s, %s", currentPrice.getOilCode(), currentPrice.getPrice());
                    if(currentPrice.getOilCode().matches(fuelCode)) {
                        float price = currentPrice.getPrice();
                        log.i("price: %s", price);
                    }
                }
            //}

            //stnBinding.stnPriceView.setFavStationInfo(info);
            //stnBinding.stnPriceView.addPriceView(fuelCode);
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if(favPriceTask != null) favPriceTask = null;
    }

    // Invoked for getting access to the sido and sigun priceview for referring to price values.
    /*
    public MainPagerDistrictPriceBinding getBinding(){
        return distBinding;
    }

     */

    public void reload(int position, String gasCode) {
        if(position == 0 && distBinding != null) {
            log.i("update district view: %s", gasCode);
            distBinding.sidoPriceView.addPriceView(gasCode);
            distBinding.sigunPriceView.addPriceView(gasCode);
        } else if(position == 1 && stnBinding != null) {
            log.i("favorite station update required");
            //stnBinding.stnPriceView.setFavStationInfo(firstFavorte);
            //stnBinding.stnPriceView.addPriceView(fuelCode);
        }
    }

}
