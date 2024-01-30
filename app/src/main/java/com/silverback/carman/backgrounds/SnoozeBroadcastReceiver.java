package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.preference.PreferenceManager;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import java.util.concurrent.TimeUnit;

public class SnoozeBroadcastReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(SnoozeBroadcastReceiver.class);

    @Override
    public void onReceive(Context context, Intent intent) {
        final int SNOOZE = (int) FirebaseRemoteConfig.getInstance().getLong("geofence_snooze");
        int pause = PreferenceManager.getDefaultSharedPreferences(context).getInt(
                "snoozeDuration", (SNOOZE > 0) ? SNOOZE : 10);

        log.i("snooze time: %s, %s", SNOOZE, pause);

        String providerId = intent.getStringExtra(Constants.GEO_ID);
        String providerName = intent.getStringExtra(Constants.GEO_NAME);
        String providerAddrs = intent.getStringExtra(Constants.GEO_ADDRS);
        int category = intent.getIntExtra(Constants.GEO_CATEGORY, -1);
        int notiId = intent.getIntExtra(Constants.NOTI_ID, -1);
        int oilPrice = intent.getIntExtra(Constants.GEO_OILPRICE, -1);
        long visitTime = intent.getLongExtra(Constants.GEO_TIME, -1);

        Constraints constraints = new Constraints.Builder().build();
        Data geoData = new Data.Builder()
                .putInt("geofence", 1)
                .putString(Constants.GEO_ID, providerId)
                .putString(Constants.GEO_NAME, providerName)
                .putString(Constants.GEO_ADDRS, providerAddrs)
                .putInt(Constants.GEO_CATEGORY, category)
                .putInt(Constants.GEO_OILPRICE, oilPrice)
                .putLong(Constants.GEO_TIME, visitTime)
                .build();


        OneTimeWorkRequest snoozeWorkRequest = new OneTimeWorkRequest.Builder(GeofenceNotiWorker.class)
                .setConstraints(constraints)
                .setInitialDelay(pause, TimeUnit.MINUTES)
                .setInputData(geoData)
                .addTag(String.valueOf(notiId))
                .build();

        WorkManager.getInstance(context).enqueue(snoozeWorkRequest);
        NotificationManagerCompat.from(context).cancel(notiId);
    }
}
