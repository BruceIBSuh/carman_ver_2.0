package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.widget.Toast;
import androidx.preference.PreferenceManager;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class GeofenceBroadcastReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);

        if(geofencingEvent == null) {
            String errMsg = context.getString(R.string.err_geofence_null);
            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show();
            return;

        } else if(geofencingEvent.hasError()) {
            String errMsg = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.getErrorCode());
            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show();
            return;
        }

        List<Geofence> geofenceList = geofencingEvent.getTriggeringGeofences();
        assert geofenceList != null;

        List<String> reqList = new ArrayList<>();
        for(Geofence geofence : geofenceList) {
            reqList.add(geofence.getRequestId());
        }

        Location geofenceLocation = geofencingEvent.getTriggeringLocation();
        assert geofenceLocation != null;

        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean isGeofence = sharedPreferences.getBoolean(SettingActivity.PREF_GEOFENCE_NOTI, true);
        String fuelCode = sharedPreferences.getString(Constants.FUEL, "B027");

        if(isGeofence) {
            Data data = new Data.Builder()
                    .putInt("geofence", 0)
                    .putString("fuelCode", fuelCode)
                    .putLong("visitTime", System.currentTimeMillis())
                    .putStringArray("requestId", reqList.toArray(new String[0]))//freesized array
                    .build();

            OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(GeofenceNotiWorker.class)
                    .setInputData(data)
                    .build();
            WorkManager.getInstance(context).enqueue(workRequest);
        }
    }


}
