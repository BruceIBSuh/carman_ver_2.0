package com.silverback.carman.threads;

import android.content.Context;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.StationViewModel;

public class StationFavTask extends ThreadTask implements StationFavRunnable.StationFavoriteMethods {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationFavTask.class);

    // Objects
    private StationViewModel viewModel;
    private final Runnable mFavStationRunnable;
    private String stnId;
    //private boolean isFirst;

    StationFavTask() {
        super();
        mFavStationRunnable = new StationFavRunnable(this);
    }

    void initTask(String stnId, StationViewModel model) {
        this.viewModel = model;
        this.stnId = stnId;
        //this.isFirst = isFirst;//check whether it is the firstholder or a station in the list.
    }

    Runnable getPriceRunnableStation() {
        return mFavStationRunnable;
    }

    @Override
    public String getStationId() {
        return stnId;
    }

    @Override
    public void setFavoriteThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setFavoriteInfo(StationFavRunnable.Info info) {
        if(viewModel != null) viewModel.getFavStationInfo().postValue(info);
        else {
            log.i("favorite station info from geofence");
        }
    }

    // OpinetViewModel LiveData having price data of a favroite gas station in the favorite list
    // which pops up by clicking the fav button in ExpenseGasFragment
    /*
    @Override
    public void setFavoritePrice(Map<String, Float> data) {
        //viewModel.getFavoritePriceData().postValue(data);
        //weakModelReference.get().getFavoritePriceData().postValue(data);
    }
     */
    public void recycle() {

    }
}
