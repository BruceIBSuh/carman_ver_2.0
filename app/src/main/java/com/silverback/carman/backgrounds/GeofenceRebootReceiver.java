package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

/*
 * BroadcastReceiver for having reboot done, when the geofence list, if any, should be re-registered.
 *
 * Re-registration is required in case of the following reasons.
 * 1. Rebooting
 * 2. Re-installation
 * 3. The app's data is cleared
 * 4. Google Play services is cleared.
 * 5. GEOFENCE_NOT_AVAILABLE alert, which typically happens after NLP(Nestwork Location Provider)
 *    is disabled.
 *
 */


public class GeofenceRebootReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeofenceRebootReceiver.class);

    @Override
    public void onReceive(Context context, Intent intent) {
        log.i("geofence reboot receiver: %s", intent);
        final String action = intent.getAction();
        if(action != null && action.equalsIgnoreCase(Intent.ACTION_BOOT_COMPLETED) ||
                action != null && action.equalsIgnoreCase(Intent.ACTION_LOCKED_BOOT_COMPLETED)) {


            // Create WorkRequest to put it in WorkManager.enqueue(). Constraints may be defined here
            // to indicate when or how the work runs.
            OneTimeWorkRequest resetGeofence = new OneTimeWorkRequest.Builder(GeofenceResetWorker.class).build();
            WorkManager.getInstance(context).enqueue(resetGeofence);
        }
    }
}
