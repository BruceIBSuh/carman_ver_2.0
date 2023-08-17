package com.silverback.carman.threads;

import static com.silverback.carman.threads.LocationTask.LOCATION_TASK_COMPLETE;
import static com.silverback.carman.threads.LocationTask.LOCATION_TASK_FAIL;

import android.app.Activity;
import android.content.Context;
import android.content.IntentSender;
import android.location.Location;
import android.os.Looper;
import android.os.Process;
import androidx.annotation.NonNull;
import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.LocationSettingsStates;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationToken;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.CarmanLocationHelper;
import com.silverback.carman.utils.Constants;

public class LocationRunnable implements Runnable,
        OnFailureListener, OnSuccessListener<LocationSettingsResponse> {

    private static final LoggingHelper log = LoggingHelperFactory.create(LocationRunnable.class);

    private static final int REQUEST_CHECK_LOCATION_SETTINGS = 1000;

    private final Context context;
    private final LocationMethods task;
    private LocationRequest locationRequest;
    private FusedLocationProviderClient mFusedLocationClient;
    private Location mLastLocation;
    private int index = 0;

    public interface LocationMethods {
        void setLocationThread(Thread thread);
        void setCurrentLocation(Location location);
        void notifyLocationException(String msg);
        void handleLocationTask(int state);
    }

    public LocationRunnable(Context context, LocationMethods task) {
        this.context = context;
        this.task = task;
    }

    @Override
    public void run() {
        task.setLocationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        try {
            if(Thread.currentThread().isInterrupted()) throw new InterruptedException();
            mFusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
            locationRequest = CarmanLocationHelper.getLocationInstance().createLocationRequest();

            CarmanLocationHelper.getLocationInstance()
                    .createLocationSetting(context, locationRequest)
                    .addOnSuccessListener(this)
                    .addOnFailureListener(this);

        } catch(InterruptedException e) { e.printStackTrace();}

    }

    @Override
    public void onSuccess(LocationSettingsResponse locationSettingsResponse) {
        LocationSettingsStates locationStates = locationSettingsResponse.getLocationSettingsStates();
        if(locationStates != null && !locationStates.isGpsUsable()) {
            task.notifyLocationException(context.getString(R.string.location_notify_gps));
            Thread.currentThread().interrupt();

        } else if(locationStates != null && !locationStates.isNetworkLocationUsable()) {
            task.notifyLocationException(context.getString(R.string.location_notify_network));
            Thread.currentThread().interrupt();

        } else {
            try {
                /*
                mFusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                    if(location != null) {
                        log.i("Last Location: %s", location);
                        mLastLocation = location;
                        task.setCurrentLocation(location);
                        task.handleLocationTask(LOCATION_TASK_COMPLETE);
                    }

                });
                 */

                final int priority = Priority.PRIORITY_HIGH_ACCURACY ;
                final CancellationToken token = new CancellationTokenSource().getToken();
                mFusedLocationClient.getCurrentLocation(priority, token).addOnSuccessListener(location -> {
                    if(location != null) {
                        log.i("location successfully fetched");
                        task.setCurrentLocation(location);
                        task.handleLocationTask(LOCATION_TASK_COMPLETE);
                    } else {
                        log.i("Fused Location failed");
                        task.notifyLocationException(context.getString(R.string.location_null));
                        Thread.currentThread().interrupt();
                        task.handleLocationTask(LOCATION_TASK_FAIL);
                    }
                });

                /*
                mFusedLocationClient.requestLocationUpdates(locationRequest, new LocationCallback() {
                    @Override
                    public void onLocationResult(@NonNull LocationResult locationResult) {
                        super.onLocationResult(locationResult);
                        for (Location location : locationResult.getLocations()) {
                            if(mLastLocation == null) break;
                            else if(mLastLocation.distanceTo(location) > Constants.UPDATE_LOCATION){
                                log.i("request location update: %s", location);
                                task.setCurrentLocation(location);
                                task.handleLocationTask(LOCATION_TASK_COMPLETE);
                                mFusedLocationClient.removeLocationUpdates(this);
                                break;
                            }
                        }

                        if(index == 2) mFusedLocationClient.removeLocationUpdates(this);
                        else index ++;
                    }
                }, Looper.getMainLooper());

                 */

            } catch (SecurityException e) {
                task.notifyLocationException(context.getString(R.string.location_exception_security));
                task.handleLocationTask(LOCATION_TASK_FAIL);
            }

        }
    }

    @Override
    public void onFailure(@NonNull Exception e) {
        if (e instanceof ResolvableApiException) {
            try {
                ResolvableApiException resolvable = (ResolvableApiException) e;
                resolvable.startResolutionForResult((Activity) context, REQUEST_CHECK_LOCATION_SETTINGS);
            } catch (IntentSender.SendIntentException sendEx) { e.printStackTrace(); }
        }
    }
}

