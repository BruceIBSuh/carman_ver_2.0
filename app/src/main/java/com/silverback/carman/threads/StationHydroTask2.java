package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;

import com.silverback.carman.viewmodels.StationViewModel;

import java.util.List;

public class StationHydroTask2 extends ThreadTask implements
        StationHydroRunnable2.HydroStationCallback {

    private Runnable stationHydroRunnable;
    private Context context;
    private Location location;
    private StationViewModel model;


    public StationHydroTask2(Context context, StationViewModel model, Location location) {
        stationHydroRunnable = new StationHydroRunnable2(this);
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
    public void setHydroStationList(List<StationHydroRunnable.HydroStationObj> hydroList) {

    }

    @Override
    public void notifyException(String msg) {

    }

    @Override
    public void handleTaskState(int state) {

    }
}
