package com.silverback.carman.threads;

import android.location.Location;
import android.util.SparseArray;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.StationViewModel;
import java.util.List;

public class StationGasTask extends ThreadTask implements
        StationGasRunnable.StationListMethod,
        StationInfoRunnable.StationInfoMethods,
        StationFavRunnable.StationFavoriteMethods {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationGasTask.class);

    static final int DOWNLOAD_NEAR_STATIONS = 1;
    static final int DOWNLOAD_CURRENT_STATION = 2;
    static final int DOWNLOAD_STATION_INFO = 3;
    static final int DOWNLOAD_NEAR_STATIONS_FAIL = -1;
    static final int DOWNLOAD_CURRENT_STATION_FAIL = -2;
    static final int TASK_FAILED = -3;

    private StationViewModel viewModel;
    private final Runnable mStnListRunnable;
    private List<StationGasRunnable.GasStationItem> mStationList;
    private final SparseArray<StationInfoRunnable.Info> mStationInfoArray;
    private Location mLocation;
    private String[] defaultParams;
    private String stationId;
    private int count;

    public StationGasTask() {
        super();
        mStnListRunnable = new StationGasRunnable(this);
        mStationInfoArray = new SparseArray<>();
    }

    void initStationTask(StationViewModel viewModel, Location location, String[] params) {
        defaultParams = params;
        mLocation = location;
        this.viewModel = viewModel;
    }

    Runnable getStnListRunnable() { return mStnListRunnable; }

    Runnable getStnInfoRunnable(int index) {
        StationGasRunnable.GasStationItem item = mStationList.get(index);
        return new StationInfoRunnable(index, item, this);
    }

    Runnable getFavoriteRunnable() { return new StationFavRunnable(this); }

    void recycle() {}

    @Override
    public String[] getDefaultParam() {
        return defaultParams;
    }

    @Override
    public Location getStationLocation() {
        return mLocation;
    }

    @Override
    public void setStationTaskThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setFavoriteThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setNearStationList(List<StationGasRunnable.GasStationItem> stationList) {
        if(stationList != null) {
            mStationList = stationList;
            count = mStationList.size();
        }

        log.i("statioin list in the task: %s", mStationList.size());
        viewModel.getNearStationList().postValue(mStationList);

    }

    public List<StationGasRunnable.GasStationItem> getNearStationList() {
        return mStationList;
    }

    @Override
    public void setStationInfo(int index, StationInfoRunnable.Info info) {
        mStationInfoArray.put(index, info);
        if(count == mStationInfoArray.size()) {
            viewModel.getStationInfoArray().postValue(mStationInfoArray);
        }
    }

    @Override
    public void setCurrentStation(StationGasRunnable.GasStationItem station) {
        if(station != null) this.stationId = station.stnId;
        viewModel.getCurrentStation().postValue(station);
    }

    @Override
    public void setFavoriteInfo(StationFavRunnable.Info info) {
        viewModel.getFavStationInfo().postValue(info);
    }

    @Override
    public void notifyException(String msg) {
        viewModel.getGasExceptionMessage().postValue(msg);
    }


    @Override
    public String getStationId() {
        return stationId;
    }

    public List<StationGasRunnable.GasStationItem> getStationList() {
        return mStationList;
    }

    @Override
    public void handleTaskState(int state) {
        int outState = 0;
        switch (state) {
            case DOWNLOAD_NEAR_STATIONS:
                outState = sThreadManager.DOWNLOAD_NEAR_STATIONS;
                break;

            case DOWNLOAD_CURRENT_STATION:
                outState = sThreadManager.DOWNLOAD_CURRENT_STATION;
                break;

            case DOWNLOAD_STATION_INFO:
                outState= sThreadManager.TASK_COMPLETE;
                break;

            case DOWNLOAD_NEAR_STATIONS_FAIL:
            case DOWNLOAD_CURRENT_STATION_FAIL:
                outState = sThreadManager.TASK_FAIL;
                break;

            default: break;
        }

        sThreadManager.handleState(this, outState);
    }

}
