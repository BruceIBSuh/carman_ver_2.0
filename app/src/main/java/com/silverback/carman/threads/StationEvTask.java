package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;
import android.os.Build;

import androidx.annotation.NonNull;

import com.silverback.carman.viewmodels.StationViewModel;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class StationEvTask extends ThreadTask implements
        StationEvRunnable.ElecStationCallback,
        StationAddrsRunnable.StationAddrsCallback {

    static final int EV_TASK_SUCCESS = 1;
    static final int EV_TASK_FAIL = -1;
    static final int EV_ADDRS_TASK_SUCCESS = 2;

    private final Context context;
    private final Runnable mStationAddrsRunnable;
    private final Location location;
    private final StationViewModel viewModel;
    private StationAddrsRunnable.EvStationRequest evRequest;
    private StationAddrsRunnable.EvStationParams params;


    public StationEvTask(Context context, StationViewModel viewModel, Location location){
        this.location = location;
        this.viewModel = viewModel;
        this.context = context;
        mStationAddrsRunnable = new StationAddrsRunnable(this);

    }

    public Runnable getEvStnListRunnable() {return new StationEvRunnable(context, this);}
    public Runnable getStationAddrsRunnable() {
        return mStationAddrsRunnable;
    }

    public void recycle(){}

    @Override
    public void setStationAddrsThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public void setEvStationTaskThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public void setEvRequest(StationAddrsRunnable.EvStationRequest evRequest) {
        this.evRequest = evRequest;
    }

    @Override
    public void setEvParams(StationAddrsRunnable.EvStationParams params) {
        this.params = params;
    }

    /*
    @Override
    public StationAddrsRunnable.EvStationRequest getEvStationRequest() {
        return this.evRequest;
    }

     */

    @Override
    public StationAddrsRunnable.EvStationParams getEvStationParams() {
        return this.params;
    }

    @Override
    public Location getEvStationLocation() {
        return location;
    }

    @Override
    public void setEvStationList(@NonNull List<StationEvRunnable.EvChargerItem> evList) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            evList.sort(Comparator.comparingInt(t -> (int) t.getDistance()));
        } else {
            Collections.sort(evList, (t1, t2) -> {
                return Integer.compare((int) t1.getDistance(), (int) t2.getDistance());
            });
        }

        viewModel.getEvStationList().postValue(evList);
    }


    @Override
    public void notifyEvStationError(Exception e) {
        viewModel.getEvExceptionMessage().postValue(String.valueOf(e.getLocalizedMessage()));
    }

    @Override
    public void notifyAddrsException(Exception e) {
        viewModel.getEvExceptionMessage().postValue(String.valueOf(e.getLocalizedMessage()));
    }


    @Override
    public void handleTaskState(int state) {
        int outstate = 0;
        switch (state) {
            case EV_ADDRS_TASK_SUCCESS -> outstate = sThreadManager.EV_ADDRS_SUCCESS;
            case EV_TASK_SUCCESS -> outstate = sThreadManager.TASK_COMPLETE;
            case EV_TASK_FAIL -> outstate = sThreadManager.TASK_FAIL;
        }

        sThreadManager.handleState(this, outstate);
    }
}
