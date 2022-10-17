package com.silverback.carman.backgrounds;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationFavRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.StationViewModel;

import java.util.ArrayList;
import java.util.List;

/*
 * Receiving geofence transition events from Location Serivces in the form of an intent which contains
 * a transition type and geofence id and has been trigeered by the transition, it starts JobIntentService
 * to create a notification as the output.(JobIntentService has been deprecated as now);
 */
public class GeofenceBroadcastReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeofenceBroadcastReceiver.class);

    @Override
    public void onReceive(Context context, Intent intent) {
        // Check if the receiver safely gets the intent which contains GeofencingEvent.
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);
        if(geofencingEvent == null) return;

        if(geofencingEvent.hasError()) {
            String errMsg = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.getErrorCode());
            log.e("GeofencingEvent has an error: %s", errMsg);
        }

        List<Geofence> geofenceList = geofencingEvent.getTriggeringGeofences();
        assert geofenceList != null;

        List<String> reqList = new ArrayList<>();
        for(Geofence geofence : geofenceList) {
            log.i("geofence: %s", geofence.getRequestId());
            reqList.add(geofence.getRequestId());
        }



        Location geofenceLocation = geofencingEvent.getTriggeringLocation();
        assert geofenceLocation != null;

        // Trigger the geofence if the notification is set to true in the setting.
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean isGeofence = sharedPreferences.getBoolean(Constants.NOTI_GEOFENCE, true);
        String fuelCode = sharedPreferences.getString(Constants.FUEL, "B027");
        if(isGeofence) {
            assert fuelCode != null;
            Data data = new Data.Builder()
                    .putInt("geofence", 0)
                    .putString("fuelCode", fuelCode)
                    .putStringArray("requestId", reqList.toArray(new String[0]))//freesized array

                    //.putDouble("lng", geofenceLocation.getLongitude())
                    //.putDouble("lat", geofenceLocation.getLatitude())
                    .build();

            OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(GeofenceNotiWorker.class)
                    .setInputData(data)
                    .build();

            WorkManager.getInstance(context).enqueue(workRequest);

            // Temp Coding
            //GeofenceJobIntentService.enqueueWork(context, intent);
        }
    }


}
