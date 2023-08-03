package com.silverback.carman.utils;

import android.content.Context;
import androidx.annotation.NonNull;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.SettingsClient;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

public class CarmanLocationHelper implements
        OnSuccessListener<LocationSettingsResponse>, OnFailureListener {

    private LocationRequest locationRequest;

    private CarmanLocationHelper() {}

    private static class CarmanInnerClazz {
        private static final CarmanLocationHelper sLocationInstance = new CarmanLocationHelper();
    }

    public static CarmanLocationHelper getLocationInstance() {
        return CarmanInnerClazz.sLocationInstance;
    }

    public LocationRequest createLocationRequest() {
        LocationRequest.Builder builder = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, Constants.INTERVAL
        );
        //builder.setPriority(Priority.PRIORITY_HIGH_ACCURACY);
        //builder.setIntervalMillis(Constants.INTERVAL);

//        locationRequest.setInterval(Constants.INTERVAL);
//        locationRequest.setFastestInterval(Constants.FASTEST_INTERVAL);
//        locationRequest.setMaxWaitTime(Constants.MAX_WAIT);
//        locationRequest.setPriority(Priority.PRIORITY_HIGH_ACCURACY);

        return builder.build();
    }

    public Task<LocationSettingsResponse> createLocationSetting(
            Context context, LocationRequest locationRequest) {

        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder();
        builder.addLocationRequest(locationRequest);

        SettingsClient settingClient = LocationServices.getSettingsClient(context);
        return settingClient.checkLocationSettings(builder.build());
    }

    @Override
    public void onSuccess(LocationSettingsResponse locationSettingsResponse) {}

    @Override
    public void onFailure(@NonNull Exception e){ e.printStackTrace();}
}
