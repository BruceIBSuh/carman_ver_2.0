package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;
import androidx.preference.PreferenceManager;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.silverback.carman.utils.Constants;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class SnoozeBroadcastReceiver extends BroadcastReceiver {

    public enum  SnoozeDuration { MIN, HOUR, HOURS, EVENING, TONIGHT, TOMORROW }

    @Override
    public void onReceive(Context context, Intent intent) {
        String pause = PreferenceManager.getDefaultSharedPreferences(context).getString("snoozeDuration", "MIN");
        int snoozeTime = getSnoozeTime(pause);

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
                .setInitialDelay(snoozeTime, TimeUnit.MINUTES)
                .setInputData(geoData)
                .addTag(String.valueOf(notiId))
                .build();

        WorkManager.getInstance(context).enqueue(snoozeWorkRequest);
        NotificationManagerCompat.from(context).cancel(notiId);
    }

    private int getSnoozeTime(String value) {
        Calendar cal = Calendar.getInstance(Locale.getDefault());
        int curHour = cal.get(Calendar.HOUR_OF_DAY);
        int curMin = cal.get(Calendar.MINUTE);
        SnoozeDuration snoozeDuration = SnoozeDuration.valueOf(value);

        switch (snoozeDuration) {
            case MIN -> cal.set(Calendar.MINUTE, curMin + 30);
            case HOUR -> cal.set(Calendar.HOUR_OF_DAY, curHour + 1);
            case HOURS -> cal.set(Calendar.HOUR_OF_DAY, curHour + 3);
            case EVENING -> cal.set(Calendar.HOUR_OF_DAY, 19);
            case TONIGHT -> cal.set(Calendar.HOUR_OF_DAY, 22);
            case TOMORROW -> {
                cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + 1);
                cal.set(Calendar.HOUR_OF_DAY, 9);
            }
        }

        cal.set(Calendar.SECOND, 0);
        long gap = cal.getTimeInMillis() - System.currentTimeMillis();
        if(gap > 0) {
            int min = (int)(gap / (1000 * 60));
            return Math.max(min, 30);
        } else return 30;

    }
}
