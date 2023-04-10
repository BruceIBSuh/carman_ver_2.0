package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.LocationViewModel;

import java.lang.ref.WeakReference;

public class LocationTask extends ThreadTask implements LocationRunnable.LocationMethods {

    private static final LoggingHelper log = LoggingHelperFactory.create(LocationTask.class);

    static final int LOCATION_TASK_COMPLETE = 1;
    static final int LOCATION_TASK_FAIL = -1;

    private LocationViewModel viewModel;
    private final Runnable mLocationRunnable;

    // Constructor
    LocationTask(Context context) {
        super();
        mLocationRunnable = new LocationRunnable(context, this);
    }

    void initLocationTask(LocationViewModel viewModel) {
        this.viewModel = viewModel;
    }

    Runnable getLocationRunnable() {
        return mLocationRunnable;
    }

    public void recycle() {}

    @Override
    public void setLocationThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setCurrentLocation(Location location) {
        viewModel.getLocation().postValue(location);
    }

    @Override
    public void notifyLocationException(String msg) {
        viewModel.getLocationException().postValue(msg);
    }

    @Override
    public void handleLocationTask(int state) {
        int outstate = 0;
        switch(state){
            case LOCATION_TASK_COMPLETE:
                outstate = sThreadManager.TASK_COMPLETE;
                break;
            case LOCATION_TASK_FAIL:
                outstate = sThreadManager.TASK_FAIL;
                break;
        }

        sThreadManager.handleState(this, outstate);
    }

}