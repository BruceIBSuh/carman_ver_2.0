package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;

import com.silverback.carman.viewmodels.LocationViewModel;

public class GeocoderReverseTask extends ThreadTask implements GeocoderReverseRunnable.GeocoderMethods {

    static final int GEOCODER_REVERSE_SUCCESS = 1;
    static final int GEOCODER_REVERSE_FAIL = -1;

    private final Context context;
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
        sThreadManager.handleState(this, state);
    }


}
