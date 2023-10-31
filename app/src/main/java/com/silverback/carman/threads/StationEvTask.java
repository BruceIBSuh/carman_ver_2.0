package com.silverback.carman.threads;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.StationViewModel;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class StationEvTask extends ThreadTask implements
        StationEvRunnable.ElecStationCallback,
        StationAddrsRunnable.StationAddrsCallback {


    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvTask.class);

    static final int EV_TASK_SUCCESS = 1;
    static final int EV_TASK_FAIL = -1;
    static final int EV_ADDRS_TASK_SUCCESS = 2;

    private final Context context;
    private final Runnable mStationAddrsRunnable;
    private final Location location;
    private final StationViewModel viewModel;
    private StationAddrsRunnable.EvStationRequest evRequest;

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
    public StationAddrsRunnable.EvStationRequest getEvStationRequest() {
        return this.evRequest;
    }

    @Override
    public Location getEvStationLocation() {
        return location;
    }

    @Override
    public void setEvStationList(@NonNull List<StationEvRunnable.Item> evList) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            Collections.sort(evList, Comparator.comparingInt(t -> (int) t.getDistance()));
        else {
            Collections.sort(evList, new Comparator<StationEvRunnable.Item>() {
                @Override
                public int compare(StationEvRunnable.Item t1, StationEvRunnable.Item t2) {
                    return Integer.compare((int) t1.getDistance(), (int) t2.getDistance());
                }
            });
        }

        log.i("ev stationList : %s", evList.size());
        viewModel.getEvStationList().postValue(evList);
    }

    @Override
    public void notifyEvStationError(Exception e) {
        viewModel.getEvExceptionMessage().postValue(String.valueOf(e.getLocalizedMessage()));
    }

    @Override
    public void handleTaskState(int state) {
        int outstate = 0;
        switch(state) {
            case EV_ADDRS_TASK_SUCCESS:
                outstate = sThreadManager.EV_ADDRS_SUCCESS;
                break;
            case EV_TASK_SUCCESS:
                outstate = sThreadManager.TASK_COMPLETE;
                break;
            case EV_TASK_FAIL:
                outstate = sThreadManager.TASK_FAIL;
                break;
            default:break;
        }

        sThreadManager.handleState(this, outstate);
    }
}
