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
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.database.FavProviderEntity;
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
import com.silverback.carman.views.OpinetPriceView;
import com.silverback.carman.views.OpinetStationPriceView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * This fragment is to display the gas prices of the district and the favorite station.
 */
public class MainPricePagerFragment extends Fragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainPricePagerFragment.class);

    // Constants
    private static final int DISTRICT_PRICE = 0;
    private static final int STATION_PRICE = 1;

    private CarmanDatabase mRoom;
    private MainPagerDistrictPriceBinding distBinding;
    private MainPagerStationPriceBinding stnBinding;
    private StationFavTask favTask;
    private OpinetViewModel opinetModel;
    private StationViewModel stnModel;
    private SimpleDateFormat sdf;

    private StationFavRunnable.Info stnInfo;
    private FavProviderDao.FirstSetFavorite firstFav;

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
        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        stnModel = new ViewModelProvider(this).get(StationViewModel.class);
        sdf = new SimpleDateFormat("yyyyMMddhhmmss", Locale.KOREAN);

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
                mRoom.favoriteModel().getFirstFav(Constants.GAS).observe(getViewLifecycleOwner(), firstFav -> {
                    /*
                    if(firstFav == null || TextUtils.isEmpty(firstFav.providerId)) {
                        stnBinding.viewswitcherStnPrice.setDisplayedChild(0);
                    } else {
                        this.firstFav = firstFav;
                        stnBinding.viewswitcherStnPrice.setDisplayedChild(1);
                        stnBinding.stnPriceView.setStationName("test");
                    }

                     */
                    if(firstFav != null) {
                        this.firstFav = firstFav;
                        log.i("fuel code: %s", fuelCode);
                        stnBinding.stnPriceView.addPriceView(fuelCode);
                    }
                });

                return stnBinding.getRoot();
        }

        return null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        super.onViewCreated(view, state);
        /*
        stnModel.getFavStationInfo().observe(getViewLifecycleOwner(), info -> {
            log.i("favTask result");
            List<StationFavRunnable.OilPrice> currentPrices = info.getOilPriceList();
            List<StationFavRunnable.OilPrice> savedPrices = firstFav.convJsonToPriceList(firstFav.oilPrices);

            for(StationFavRunnable.OilPrice saved : savedPrices) {
                if(saved.getOilCode().matches(fuelCode)) {
                    for(StationFavRunnable.OilPrice current : currentPrices) {
                        if(current.getOilCode().matches(fuelCode)) {
                           float priceDiff = current.getPrice() - saved.getPrice();
                           stnBinding.stnPriceView.setFavoriteInfo(info.getStationName(), current.getPrice(), priceDiff);
                           stnBinding.stnPriceView.addPriceView(fuelCode);
                           break;
                        }
                    }
                    break;
                }
            }


        });

         */
    }

    @Override
    public void onPause() {
        super.onPause();
        if(favTask != null) favTask = null;
    }

    private void getFavStationPrice() throws ParseException {
        List<StationFavRunnable.OilPrice> priceList = firstFav.convJsonToPriceList(firstFav.oilPrices);
        for(StationFavRunnable.OilPrice price : priceList) {
            if(price.getOilCode().matches(fuelCode)) {
                String lastUpdate = price.getTradeDate() + price.getTradeTime();
                long updateTime = Objects.requireNonNull(sdf.parse(lastUpdate)).getTime();
                if(System.currentTimeMillis() - updateTime > Constants.OPINET_UPDATE_INTERVAL) {
                    favTask = ThreadManager2.startFavTask(firstFav.providerId, stnModel);
                } else {
                    //stnBinding.stnPriceView.setFavoriteInfo(firstFav.favoriteName, price.getPrice(), 0);
                }

                break;
            }
        }
    }

    public void reload(int position, String gasCode) {
        if(position == 0 && distBinding != null) {
            distBinding.sidoPriceView.addPriceView(gasCode);
            distBinding.sigunPriceView.addPriceView(gasCode);
        } else if(position == 1 && stnBinding != null) {
            log.i("favorite station update required");
            stnBinding.stnPriceView.addPriceView(gasCode);
        }
    }

}
