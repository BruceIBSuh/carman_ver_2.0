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

public class LocationRunnable implements Runnable,
        OnFailureListener, OnSuccessListener<LocationSettingsResponse> {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(LocationRunnable.class);

    // Constants
    private static final int REQUEST_CHECK_LOCATION_SETTINGS = 1000;
    //static final int LOCATION_TASK_COMPLETE = 1;
    //static final int LOCATION_TASK_FAIL = -1;

    // Objects and Fields
    private final Context context;
    private final LocationMethods task;
    private FusedLocationProviderClient mFusedLocationClient;
    //private Location mLastLocation, mCurrentLocation;
    //private LocationCallback locationCallback;

    private int index;


    // Interface
    public interface LocationMethods {
        void setLocationThread(Thread thread);
        void setCurrentLocation(Location location);
        void notifyLocationException(String msg);
        void handleLocationTask(int state);
    }

    // Constructor
    public LocationRunnable(Context context, LocationMethods task) {
        this.context = context;
        this.task = task;
    }

    @Override
    public void run() {
        task.setLocationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        try {
            if(Thread.interrupted()) throw new InterruptedException();
            mFusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
            LocationRequest locationRequest = CarmanLocationHelper.getLocationInstance().createLocationRequest();

            // LocationCallback should be initiated as long as LocationSettingsRequest has been
            // successfully accepted.
            CarmanLocationHelper.getLocationInstance()
                    .createLocationSetting(context, locationRequest)
                    .addOnSuccessListener(this)
                    .addOnFailureListener(this);
        } catch(InterruptedException e) {
            log.e("InterruptedException occurred: %s", e);
        }

        // Request location updates which should be handled by the Setting option.
        /*
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    log.i("Locations updated: %s, %s", location, System.currentTimeMillis());
                    task.setCurrentLocation(location);
                    task.handleLocationTask(LOCATION_TASK_COMPLETE);
                }

                //mCurrentLocation = locationResult.getLastLocation();
                //task.setCurrentLocation(mCurrentLocation);
                //task.handleLocationTask(LOCATION_TASK_COMPLETE);
                //mFusedLocationClient.removeLocationUpdates(locationCallback);
            }
        };

        mFusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());

         */

    }

    // Check if the Location setting is successful using CarmanLocationHelper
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
                /* Last Location fetched
                mFusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                    mLastLocation = location;
                    task.setCurrentLocation(mLastLocation);
                    task.handleLocationTask(LOCATION_TASK_COMPLETE);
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

            } catch (SecurityException e) {
                log.i("Fused Location failed for a security reason");
                task.notifyLocationException(context.getString(R.string.location_exception_security));
                task.handleLocationTask(LOCATION_TASK_FAIL);
            }
        }
    }

    @Override
    public void onFailure(@NonNull Exception e) {
        if (e instanceof ResolvableApiException) {
            log.i("Location Setting failed");
            // Location Settings are not satisfied, but this can be fixed by showing the user a dialog
            // Show the dialog by calling startResolutionForResult() and check the oil in onActivityResult
            try {
                ResolvableApiException resolvable = (ResolvableApiException) e;
                resolvable.startResolutionForResult((Activity) context, REQUEST_CHECK_LOCATION_SETTINGS);
            } catch (IntentSender.SendIntentException sendEx) {
                e.printStackTrace();
            }
        }
    }
}

