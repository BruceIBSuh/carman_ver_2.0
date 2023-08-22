package com.silverback.carman.backgrounds;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class GeofenceResetWorker extends Worker {

    private final Context context;
    private FirebaseRemoteConfig config;
    private final List<Geofence> geofenceList;
    private final CarmanDatabase mDB;
    private final GeofencingClient geofencingClient;
    private PendingIntent mGeofencePendingIntent;
    private final int GEOFENCE_RADIUS;

    public GeofenceResetWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        this.context = context;
        geofenceList = new ArrayList<>();
        geofencingClient = LocationServices.getGeofencingClient(context);
        mDB = CarmanDatabase.getDatabaseInstance(context);
        GEOFENCE_RADIUS = (int)FirebaseRemoteConfig.getInstance().getLong("geofence_radius");
    }

    @NonNull
    @Override
    public Result doWork() {
        resetGeofence();
        return Result.success();
    }

    private void resetGeofence() {
        String perm = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ?
                Manifest.permission.ACCESS_BACKGROUND_LOCATION :
                Manifest.permission.ACCESS_FINE_LOCATION;

        final int permGranted = ContextCompat.checkSelfPermission(context, perm);
        if(permGranted == PackageManager.PERMISSION_GRANTED) {
            List<FavProviderEntity> favoriteList = mDB.favoriteModel().loadAllFavProviders();

            for (FavProviderEntity entity : favoriteList) {
                geofenceList.add(new Geofence.Builder()
                        .setRequestId(entity.stationId)
                        .setCircularRegion(entity.latitude, entity.longitude, GEOFENCE_RADIUS)
                        .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                        .setExpirationDuration(Geofence.NEVER_EXPIRE)
                        .setLoiteringDelay(Constants.GEOFENCE_LOITERING_TIME)
                        .build());
            }

            geofencingClient.addGeofences(getGeofencingRequest(), getGeofencePendingIntent())
                    .addOnSuccessListener(Void -> {})
                    .addOnFailureListener(Throwable::printStackTrace);

        }

    }

    private GeofencingRequest getGeofencingRequest() {
        GeofencingRequest.Builder requestBuilder = new GeofencingRequest.Builder();
        requestBuilder.setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER);
        requestBuilder.addGeofences(geofenceList);
        return requestBuilder.build();
    }

    private PendingIntent getGeofencePendingIntent() {
        if(mGeofencePendingIntent != null) return mGeofencePendingIntent;
        Intent geoIntent = new Intent(context, GeofenceBroadcastReceiver.class);
        geoIntent.setAction(Constants.GEOFENCE_NOTI);
        mGeofencePendingIntent = PendingIntent.getBroadcast (context, 0, geoIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return mGeofencePendingIntent;
    }
}
