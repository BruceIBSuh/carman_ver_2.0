package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;
import android.os.Build;

import androidx.annotation.NonNull;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.StationViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class StationEvTask extends ThreadTask implements
        StationEvRunnable.ElecStationCallback,
        StationAddrsRunnable.StationAddrsCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvTask.class);
    private static final String regexEvName = "\\d*\\([\\w\\s]*\\)";

    static final int EV_TASK_SUCCESS = 1;
    static final int EV_TASK_FAIL = -1;
    static final int EV_ADDRS_TASK_SUCCESS = 2;
    static final int EV_ADDRS_TASK_FAIL = -2;

    private Context context;
    private final Runnable mStationAddrsRunnable;
    private final Location location;
    private final StationViewModel viewModel;
    private StationAddrsRunnable.EvStationRequest evRequest;
    private String sigunCode;

    private final List<StationEvRunnable.Item> evStationList;
    private int lastPage, sidoCode;
    private int currentPage = 1;

    public StationEvTask(Context context, StationViewModel viewModel, Location location){
        this.location = location;
        this.viewModel = viewModel;
        this.context = context;

        mStationAddrsRunnable = new StationAddrsRunnable(this);
        evStationList = new ArrayList<>();
    }

    public Runnable getEvStnListRunnable() {return new StationEvRunnable(context, this);}
    public Runnable getStationAddrsRunnable() {
        return mStationAddrsRunnable;
    }

    public void recycle(){
        log.i("recycle StationEvTask");
    }

    @Override
    public void setStationAddrsThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public void setEvStationTaskThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    /*
    @Override
    public void setSigunCode(String sigunCode) {
        this.sigunCode = sigunCode;
    }

     */

    @Override
    public void setEvRequest(StationAddrsRunnable.EvStationRequest evRequest) {
        this.evRequest = evRequest;
    }

    /*
    @Override
    public String getSigunCode() {
        return this.sigunCode;
    }

     */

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
        //if(evList.size() > 0) evStationList.addAll(evList);
        //if(currentPage == 3) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                Collections.sort(evList, Comparator.comparingInt(t -> (int) t.getDistance()));
            else Collections.sort(evList, (t1, t2) ->
                    Integer.compare((int) t1.getDistance(), (int) t2.getDistance()));

            viewModel.getEvStationList().postValue(evList);
        //}
        //currentPage++;
    }

    @Override
    public void notifyEvStationError(Exception e) {
        viewModel.getEvExceptionMessage().postValue(String.valueOf(e.getLocalizedMessage()));
        //currentPage++;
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
