package com.silverback.carman.threads;

import com.silverback.carman.viewmodels.StationViewModel;

public class StationFavTask extends ThreadTask implements StationFavRunnable.StationFavoriteMethods {

    private StationViewModel viewModel;
    private final Runnable mFavStationRunnable;
    private String stnId;

    StationFavTask() {
        super();
        mFavStationRunnable = new StationFavRunnable(this);
    }

    void initTask(String stnId, StationViewModel model) {
        this.viewModel = model;
        this.stnId = stnId;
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
    }

    public void recycle() {}
}
