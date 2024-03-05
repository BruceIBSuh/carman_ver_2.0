package com.silverback.carman.utils;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.backgrounds.GeofenceBroadcastReceiver;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.database.FavProviderEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FavoriteGeofenceHelper {

    private final Context context;
    private final GeofencingClient mGeofencingClient;
    private List<Geofence> mGeofenceList;
    private PendingIntent geofencePendingIntent;
    private final int GEOFENCE_RADIUS;


    public FavoriteGeofenceHelper(Context context) {
        this.context = context;
        mGeofencingClient = LocationServices.getGeofencingClient(context);
        GEOFENCE_RADIUS = (int)FirebaseRemoteConfig.getInstance().getLong("geofence_radius");
    }

    private GeofencingRequest getGeofencingRequest() {
        GeofencingRequest.Builder builder = new GeofencingRequest.Builder();
        builder.setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER);
        builder.addGeofences(mGeofenceList);
        return builder.build();

    }

    private PendingIntent getGeofencePendingIntent() {
        if(geofencePendingIntent != null) return geofencePendingIntent;

        Intent geoIntent = new Intent(context, GeofenceBroadcastReceiver.class);
        geoIntent.putExtra("geofence", Constants.GEOFENCE_NOTI);

        int flag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ?
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE :
                PendingIntent.FLAG_UPDATE_CURRENT;
        geofencePendingIntent = PendingIntent.getBroadcast(context, 0, geoIntent, flag);

        return geofencePendingIntent;
    }

    public void addFavoriteGeofence(FavProviderEntity entity) {
        GeoPoint geoPoint = new GeoPoint(entity.longitude, entity.latitude);
        if(mGeofenceList == null) mGeofenceList = new ArrayList<>();
        mGeofenceList.add(new Geofence.Builder()
                .setRequestId(entity.stationId)
                .setCircularRegion(geoPoint.getY(), geoPoint.getX(), GEOFENCE_RADIUS)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .setLoiteringDelay(Constants.GEOFENCE_LOITERING_TIME)
                .setNotificationResponsiveness(Constants.GEOFENCE_RESPONSE_TIME)
                .build()
        );

        try {
            mGeofencingClient.addGeofences(getGeofencingRequest(), getGeofencePendingIntent())
                    .addOnSuccessListener((Activity)context, Void -> {})
                    .addOnFailureListener((Activity) context, e -> {});
        } catch(SecurityException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    public void removeFavoriteGeofence(@Nullable String stnId) {
        List<String> geofenceId = new ArrayList<>();
        geofenceId.add(stnId);
        mGeofencingClient.removeGeofences(geofenceId)
                .addOnSuccessListener(aVoid -> {})
                .addOnFailureListener(Throwable::printStackTrace);
    }
}