package com.silverback.carman.utils;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.Nullable;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.backgrounds.GeofenceBroadcastReceiver;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.List;


public class FavoriteGeofenceHelper {

    private static final LoggingHelper log = LoggingHelperFactory.create(FavoriteGeofenceHelper.class);

    private final Context context;
    private final GeofencingClient mGeofencingClient;

    //private DocumentReference evalReference;//set or update the "favorite_num" by category.
    private List<Geofence> mGeofenceList;
    //private OnGeofenceListener mListener;
    //private GeoPoint geoPoint;
    private PendingIntent geofencePendingIntent;

    // Constructor
    public FavoriteGeofenceHelper(Context context) {
        this.context = context;
        //mRoom = CarmanDatabase.getDatabaseInstance(context.getApplicationContext());
        //firestore = FirebaseFirestore.getInstance();
        mGeofencingClient = LocationServices.getGeofencingClient(context);
        //favoriteModel = new FavProviderEntity();

    }

    // Tell Location services that GEOFENCE_TRANSITION_ENTER should be triggerd if the device
    // is already inside the geofence despite the triggers are made by entrance and exit.
    private GeofencingRequest getGeofencingRequest() {
        GeofencingRequest.Builder builder = new GeofencingRequest.Builder();
        builder.setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER);
        builder.addGeofences(mGeofenceList);
        return builder.build();

    }

    // PendingIntent is to be handed to GeofencingClient of LocationServices and Geofencingclient,
    // thus, calls the service or broadcast receiver  at a later time.d
    // On Android 8.0 (API level 26) and higher, if an app is running in the background while monitoring
    // a geofence, then the device responds to geofencing events every couple of minutes.
    private PendingIntent getGeofencePendingIntent() {
        // Reuse the PendingIntent if we have already have it
        if(geofencePendingIntent != null) return geofencePendingIntent;

        // Use FLAG_UPDATE_CURRENT so that the same pendingIntent gets back when calling addGeofences()
        // and removeGeofences()
        Intent geoIntent = new Intent(context, GeofenceBroadcastReceiver.class);
        log.i("geofence noti state: %s", SettingActivity.PREF_GEOFENCE_NOTI);
        //geoIntent.putExtra("geofence", SettingActivity.PREF_GEOFENCE_NOTI);

        // Targetting S+(Version 31 and higher) requires that one of FLAG_IMMUTABLE or FLAG_MUTABLE
        // be specified when creating a PendingIntent.
        // Strongly consider using FLAG_IMMUTABLE, only use FLAG_MUTABLE if some functionality depends
        // on the PendingIntent being mutable, e.g. if it needs to be used with inline replies or bubbles.
        int flag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ?
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE :
                PendingIntent.FLAG_UPDATE_CURRENT;
        geofencePendingIntent = PendingIntent.getBroadcast(context, 0, geoIntent, flag);
        return geofencePendingIntent;
    }

    /*
     * Add a gas station or service center not only to Geofence but also to the FavProviderEntity
     * accroding to the category given as a param.
     * @param snapshot DocumentSnapshot queried from Firestore
     * @param placeHolder the last placeholder retrieved from FavProviderEntity.
     * @param category Service provier b/w Constants.GAS and Constants.SVC.
     */
    public void addFavoriteGeofence(FavProviderEntity entity) {
    //public void addFavoriteGeofence(FavProviderEntity info, int placeHolder, int category) {
        //final String providerId = info.getStnId();
        //final String providerId = entity.stationId;
        //log.i("station id: %s", providerId);
        // Get the location data saved as KATEC which is provided by Opinet and convert it
        // to GeoPoint b/c Google map is used to display the station. At a later time when
        // a local map is used, KATEC coords should be applied.
        //GeoPoint katecPoint = new GeoPoint(entity.longitude, entity.latitude);
        //GeoPoint geoPoint = GeoTrans.convert(GeoTrans.KATEC, GeoTrans.GEO, katecPoint);
        log.i("favorite entity: %s, %s, %s", entity._id, entity.longitude, entity.latitude);
        GeoPoint geoPoint = new GeoPoint(entity.longitude, entity.latitude);
        // Instantiate Genfence.Builder which requires List<Geofence> to add to Geofence.
        if(mGeofenceList == null) mGeofenceList = new ArrayList<>();
        mGeofenceList.add(new Geofence.Builder()
                .setRequestId(entity.stationId)
                .setCircularRegion(geoPoint.getY(), geoPoint.getX(), Constants.GEOFENCE_RADIUS)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)// | Geofence.GEOFENCE_TRANSITION_EXIT)//bitwise OR only
                .setLoiteringDelay(Constants.GEOFENCE_LOITERING_TIME)
                .setNotificationResponsiveness(Constants.GEOFENCE_RESPONSE_TIME)
                .build()
        );

        try {
            mGeofencingClient.addGeofences(getGeofencingRequest(), getGeofencePendingIntent())
                    .addOnSuccessListener((Activity)context, Void -> log.i("Geofence successfully added"))
                    .addOnFailureListener((Activity) context, e -> log.e("Geofence failed to add"));
        } catch(SecurityException e) { e.printStackTrace();}
    }

    // Delete the current station from DB and Geofence. To remove a favorite from Geofence, use
    // removeGeofences() with its requestId which has been already set by setGeofenceParam() and
    // provided when adding it to Favorite.
    //@SuppressWarnings("ConstantConditions")
    //public void removeFavoriteGeofence(@Nullable String name, @Nullable String id, int category) {
    public void removeFavoriteGeofence(@Nullable String stnId) {
        // Create the list which contains requestId's to remove.
        List<String> geofenceId = new ArrayList<>();
        geofenceId.add(stnId);
        mGeofencingClient.removeGeofences(geofenceId)
                .addOnSuccessListener(aVoid -> log.i("remove geofences"))
                .addOnFailureListener(Throwable::printStackTrace);
    }
}