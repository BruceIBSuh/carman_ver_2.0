package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.LocationViewModel;

public class GeocoderReverseTask extends ThreadTask implements GeocoderReverseRunnable.GeocoderMethods {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeocoderReverseTask.class);
    static final int GEOCODER_REVERSE_SUCCESS = 1;
    static final int GEOCODER_REVERSE_FAIL = -1;

    // Objects
    private Context context;
    private Runnable mGeocoderReverseRunnable;
    private LocationViewModel model;
    private Location location;

    GeocoderReverseTask(Context context) {
        this.context = context;
    }

    void initGeocoderReverseTask(LocationViewModel model, Location location) {
        mGeocoderReverseRunnable = new GeocoderReverseRunnable(context, this);
        this.model = model;
        this.location = location;
    }

    Runnable getGeocoderRunnable() {
        return mGeocoderReverseRunnable;
    }

    void recycle() {}

    @Override
    public Location getLocation() {
        return location;
    }

    @Override
    public void setGeocoderThread(Thread thread) {
        setCurrentThread(thread);
    }

    @Override
    public void setAddress(String address) {
        model.getAddress().postValue(address);
    }

    @Override
    public void setExceptionMsg(String msg) {
        model.getGeocoderException().postValue(msg);
    }

    @Override
    public void handleGeocoderReverseTask(int state) {
        int outstate = 0;
        switch(state) {
            case GEOCODER_REVERSE_SUCCESS:
                outstate = sThreadManager.TASK_COMPLETE;
                break;

            case GEOCODER_REVERSE_FAIL:
                outstate = sThreadManager.TASK_FAIL;
                break;
        }

        sThreadManager.handleState(this, outstate);
    }


}
