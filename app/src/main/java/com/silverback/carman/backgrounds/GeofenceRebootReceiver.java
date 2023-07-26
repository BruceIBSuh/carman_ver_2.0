package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class GeofenceRebootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final String action = intent.getAction();
        if(action != null && action.equalsIgnoreCase(Intent.ACTION_BOOT_COMPLETED) ||
                action != null && action.equalsIgnoreCase(Intent.ACTION_LOCKED_BOOT_COMPLETED)) {

            OneTimeWorkRequest resetGeofence = new OneTimeWorkRequest.Builder(GeofenceResetWorker.class).build();
            WorkManager.getInstance(context).enqueue(resetGeofence);
        }
    }
}
