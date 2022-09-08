package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;

import androidx.preference.PreferenceManager;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/*
 * Receiving geofence transition events from Location Serivces in the form of an intent which contains
 * a transition type and geofence id and has been trigeered by the transition, it starts JobIntentService
 * to create a notification as the output.(JobIntentService has been deprecated as now);
 */
public class GeofenceBroadcastReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeofenceBroadcastReceiver.class);

    @Override
    public void onReceive(Context context, Intent intent) {
        log.i("Geofence broadcasting: %s", intent);
        // Check if the receiver safely gets the intent which contains GeofencingEvent.
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);
        assert geofencingEvent != null;
        if(geofencingEvent.hasError()) {
            String errMsg = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.getErrorCode());
            log.e("GeofencingEvent has an error: %s", errMsg);
        }

        Location geofenceLocation = geofencingEvent.getTriggeringLocation();
        assert geofenceLocation != null;

        // Trigger the geofence if the notification is set to true in the setting.
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean isGeofence = sharedPreferences.getBoolean(Constants.NOTI_GEOFENCE, true);
        if(isGeofence) {
            //GeofenceJobIntentService.enqueueWork(context, intent);
            Data data = new Data.Builder()
                    .putInt("sender", 0)
                    .putDouble("lng", geofenceLocation.getLongitude())
                    .putDouble("lat", geofenceLocation.getLatitude())
                    .build();

            OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(GeofenceIntentWorker.class)
                    .setInputData(data)
                    .build();

            WorkManager.getInstance(context).enqueue(workRequest);
        }
    }
}
