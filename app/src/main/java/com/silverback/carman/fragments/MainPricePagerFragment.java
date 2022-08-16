package com.silverback.carman.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.silverback.carman.MainActivity;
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
import com.silverback.carman.viewmodels.StationViewModel;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * This fragment is to display the gas prices of the district and the favorite station.
 */
public class MainPricePagerFragment extends Fragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainPricePagerFragment.class);

    // Constants
    private CarmanDatabase mRoom;
    private MainPagerDistrictPriceBinding distBinding;
    private MainPagerStationPriceBinding stnBinding;
    private StationFavTask favTask;
    private StationViewModel stnModel;
    private SimpleDateFormat sdf;

    private FavProviderDao.FirstSetFavorite firstFav;
    private List<StationFavRunnable.OilPrice> oilPriceList;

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
        stnModel = new ViewModelProvider(this).get(StationViewModel.class);
        sdf = new SimpleDateFormat("yyyyMMdd", Locale.KOREAN);

        if(getArguments() != null) {
            page = getArguments().getInt("page");
            fuelCode = getArguments().getString("fuelCode");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedStateInstance) {
        MainActivity.PricePagerFragment fragment = MainActivity.PricePagerFragment.values()[page];
        switch(fragment) {
            case DISTRICT:
                distBinding = MainPagerDistrictPriceBinding.inflate(inflater);
                return distBinding.getRoot();

            case FAVORITE:
                stnBinding = MainPagerStationPriceBinding.inflate(inflater);
                mRoom.favoriteModel().getFirstFav(0).observe(getViewLifecycleOwner(), firstFav -> {
                    if(firstFav == null) {
                        stnBinding.stnPriceView.addPriceView(fuelCode, null);
                        return;
                    }

                    this.firstFav = firstFav;
                    oilPriceList = firstFav.convJsonToList(firstFav.oilPrices);
                    int today = Integer.parseInt(sdf.format(System.currentTimeMillis()));

                    for(StationFavRunnable.OilPrice oilPrice : oilPriceList) {
                        int tradeDt = Integer.parseInt(oilPrice.getTradeDate());
                        if(today > tradeDt) {
                            log.i("update required: %s, %s", today, tradeDt);
                            favTask = ThreadManager2.startFavTask(firstFav.providerId, stnModel);
                            break;
                        }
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
            for(StationFavRunnable.OilPrice price : info.getOilPriceList()) {
                log.i("new price: %s, %s, %s, %s", price.getOilCode(), price.getPrice(),
                        price.getTradeDate(), price.getTradeTime());
            }
            // To break out of the nested for loop using label-break idiom.
            outerloop:
            for(StationFavRunnable.OilPrice curPrice : info.getOilPriceList()) {
                for(StationFavRunnable.OilPrice savedPrice : oilPriceList) {
                    if(curPrice.getOilCode().matches(savedPrice.getOilCode())) {
                        if(curPrice.getPrice() != savedPrice.getPrice()) {
                            log.i("price changed");
                            updateGasPrice(info);
                            break outerloop;
                        } else log.i("comparison: %s, %s, %s, %s", curPrice.getOilCode(),
                                curPrice.getPrice(), savedPrice.getOilCode(), savedPrice.getPrice());
                    }
                }
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if(favTask != null) favTask = null;
    }

    public void loadGasPrice(int position, String fuelCode) {
        if(position == 0 && distBinding != null) {
            distBinding.sidoPriceView.addPriceView(fuelCode);
            distBinding.sigunPriceView.addPriceView(fuelCode);

        } else if(position == 1 && stnBinding != null) {
            mRoom.favoriteModel().getFirstFav(Constants.GAS).observe(getViewLifecycleOwner(), firstFav->{
                stnBinding.stnPriceView.addPriceView(fuelCode, firstFav);
            });

        }
    }

    private void updateGasPrice(StationFavRunnable.Info info) {
        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(
                firstFav.favoriteName, firstFav.providerId);
        entity.prevPrices = entity.oilPrices;
        entity.oilPrices = firstFav.convListToJson(info.getOilPriceList());
        mRoom.favoriteModel().getFirstFav(0).observe(getViewLifecycleOwner(), fav -> {
            this.firstFav = fav;
            stnBinding.stnPriceView.addPriceView(fuelCode, fav);
        });
    }



}
