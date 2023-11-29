package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;

import com.silverback.carman.viewmodels.StationViewModel;

import java.util.Comparator;
import java.util.List;

public class StationHydroTask extends ThreadTask implements
        StationHydroRunnable.HydroStationCallback {

    protected static final int HYDRO_TASK_SUCCESS = 1;
    protected static final int HYDRO_TASK_FAIL = -1;

    private Runnable stationHydroRunnable;
    private Context context;
    private Location location;
    private StationViewModel model;


    public StationHydroTask(Context context, StationViewModel model, Location location) {
        stationHydroRunnable = new StationHydroRunnable(context, this);
        this.context = context;
        this.location = location;
        this.model = model;
    }

    public Runnable getHydroListRunnable() {
        return stationHydroRunnable;
    }

    @Override
    public Location getHydroLocation() {
        return location;
    }

    @Override
    public void setHydroStationThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public void setHydroStationList(List<StationHydroRunnable.HydroStationModel> hydroList) {
        hydroList.sort(Comparator.comparingInt(StationHydroRunnable.HydroStationModel::getDistance));
        model.getHydroStationList().postValue(hydroList);
    }

    @Override
    public void notifyException(String msg) {

    }

    @Override
    public void handleTaskState(int state) {

    }
}
