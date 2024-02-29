package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.util.SparseArray;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.StationViewModel;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class StationHydroTask extends ThreadTask implements
        StationHydroStnRunnable.HydroStationCallback,
        StationHydroInfoRunnable.StationHydroCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroTask.class);

    protected static final int HYDRO_TASK_SUCCESS = 1;
    protected static final int HYDRO_TASK_FAIL = -1;

    private final Runnable stationHydroRunnable;
    private final Location location;
    private final StationViewModel viewModel;
    private List<StationHydroStnRunnable.HydroStationModel> hydroList;
    private SparseArray<StationHydroInfoRunnable.HydroInfoModel> sparseHydroArray;


    public StationHydroTask(Context context, StationViewModel model, Location location) {
        stationHydroRunnable = new StationHydroStnRunnable(context, this);
        sparseHydroArray = new SparseArray<>();
        this.location = location;
        this.viewModel = model;
    }

    public Runnable getHydroListRunnable() {
        return stationHydroRunnable;
    }

    public Runnable getHydroInfoRunnable(List<StationHydroStnRunnable.HydroStationModel> hydroList) {
        return new StationHydroInfoRunnable(hydroList, this);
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
    public void setHydroInfoTaskThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setHydroStationList(List<StationHydroStnRunnable.HydroStationModel> hydroList) {
        this.hydroList = hydroList;
        log.i("hydro list within distance: %s", hydroList.size());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            hydroList.sort(Comparator.comparingInt(
                    StationHydroStnRunnable.HydroStationModel::getDistance)
            );
        } else {
            Collections.sort(hydroList, (t1, t2) -> {
                return Integer.compare((int) t1.getDistance(), (int) t2.getDistance());}
            );
        }

        viewModel.getHydroStationList().postValue(hydroList);
    }

    @Override
    public void setHydroInfoList(SparseArray<StationHydroInfoRunnable.HydroInfoModel> sparseArray) {
        log.i("Hydro sparese info: %s", sparseArray.size());
        viewModel.getHydroInfo().postValue(sparseArray);
    }

    @Override
    public void notifyHydroException(String msg) {
        viewModel.getHydroExceptionMessage().postValue(msg);
    }

    public List<StationHydroStnRunnable.HydroStationModel> getHydroList() {
        return hydroList;
    }

    @Override
    public void handleTaskState(int state) {
        int outstate = 0;
        switch (state) {
            case HYDRO_TASK_SUCCESS -> outstate = sThreadManager.HYDRO_STN_SUCCESS;
            case HYDRO_TASK_FAIL -> outstate = sThreadManager.HYDRO_STN_FAIL;
        }

        sThreadManager.handleState(this, outstate);
    }



}
