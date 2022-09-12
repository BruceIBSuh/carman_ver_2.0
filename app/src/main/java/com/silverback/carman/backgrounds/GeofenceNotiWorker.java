package com.silverback.carman.backgrounds;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class GeofenceNotiWorker extends Worker {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeofenceNotiWorker.class);

    private final Context context;
    private final CarmanDatabase mRoom;
    private final NotificationManagerCompat notiManager;
    private long geoTime;

    public GeofenceNotiWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        this.context = context;
        notiManager = NotificationManagerCompat.from(context);
        mRoom = CarmanDatabase.getDatabaseInstance(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        int sender = getInputData().getInt("sender", 0);
        switch(sender) {
            case 0: // Geofence
                String[] arrReqId = getInputData().getStringArray("arrRequestId");
                assert arrReqId  != null;
                for(String geoId : arrReqId) {
                    FavProviderEntity entity = mRoom.favoriteModel().queryGeofenceProvider(geoId);
                    final int notiId = createID();
                    String id = entity.stationId;
                    String name = entity.stationName;
                    String addrs = entity.addrsNew;
                    int category = entity.category;
                    String oilPrice = entity.oilPrices;
                    log.i("price: %s", oilPrice);
                    geoTime = System.currentTimeMillis();
                    createNotification(notiId, id, name, addrs, category);
                }
                break;

            case 1: // Notification
                String providerId = getInputData().getString(Constants.GEO_ID);
                String providerName = getInputData().getString(Constants.GEO_NAME);
                String providerAddrs = getInputData().getString(Constants.GEO_ADDRS);
                int category = getInputData().getInt(Constants.GEO_CATEGORY, -1);
                int snoozeNotiId = getInputData().getInt(Constants.NOTI_ID, -1);
                geoTime = getInputData().getLong(Constants.GEO_TIME, -1);
                createNotification(snoozeNotiId, providerId, providerName, providerAddrs, category);
                break;
        }

        return Result.success();
    }

    /*
    private void showNotification() {
        CarmanDatabase mDB = CarmanDatabase.getDatabaseInstance(context);
        switch(action) {
            case Constants.NOTI_GEOFENCE:
                GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);
                if(Objects.requireNonNull(geofencingEvent).hasError()) return;

                //final int geofencingTransition = geofencingEvent.getGeofenceTransition();
                final Location geofenceLocation = geofencingEvent.getTriggeringLocation();
                Location favLocation = new Location("@null");

                // Retrieve all the favorite list.
                // What if multiple providers are closely located within the radius?
                List<FavProviderEntity> entities = mDB.favoriteModel().loadAllFavProviders();
                geoTime = System.currentTimeMillis();

                for(FavProviderEntity entity : entities) {
                    log.i("FavoriteEntity: %s", entity.stationName);
                    favLocation.setLongitude(entity.longitude);
                    favLocation.setLatitude(entity.latitude);

                    //if(geofenceLocation.distanceTo(favLocation) < Constants.GEOFENCE_RADIUS) {
                    final int notiId = createID();
                    final String name = entity.stationName;
                    final String id = entity.stationId;
                    final String addrs = entity.addrsNew;
                    final int category = entity.category;

                    createNotification(notiId, id, name, addrs, category);
                    break;
                    //}
                }

                break;

            case Constants.NOTI_SNOOZE:
                String providerId = intent.getStringExtra(Constants.GEO_ID);
                String providerName = intent.getStringExtra(Constants.GEO_NAME);
                String providerAddrs = intent.getStringExtra(Constants.GEO_ADDRS);
                int category = intent.getIntExtra(Constants.GEO_CATEGORY, -1);
                int snoozeNotiId = intent.getIntExtra(Constants.NOTI_ID, -1);
                geoTime = intent.getLongExtra(Constants.GEO_TIME, -1);

                createNotification(snoozeNotiId, providerId, providerName, providerAddrs, category);
                break;
        }
    }

     */

    private void createNotification(int notiId, String providerId, String name, String addrs, int category) {
        // Make the notification title and bigText(contentText and extendedText).
        String title = null;
        String extendedText = null;
        String visitingTime = BaseActivity.formatMilliseconds(context.getString(R.string.date_format_6), geoTime);
        String contentText = String.format("%s\n%s\n%s", name, addrs, visitingTime);

        switch(category) {
            case Constants.GAS: // gas station
                title = context.getString(R.string.noti_geofence_title_gas);
                extendedText = context.getResources().getString(R.string.noti_geofence_content_gas);
                break;

            case Constants.SVC: // car center
                title = context.getString(R.string.noti_geofence_title_svc);
                extendedText = context.getResources().getString(R.string.noti_geofence_content_svc);
                break;

            default:
                break;
        }

        // Create PendingIntents for setContentIntent and addAction(Snooze)
        PendingIntent resultPendingIntent = createResultPendingIntent(notiId, providerId, name, category);
        PendingIntent snoozePendingIntent = createSnoozePendingIntent(notiId, providerId, name, category);
        int icon = (category == Constants.GAS)? R.drawable.ic_gas_station:R.drawable.ic_service_center;

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context, Constants.CHANNEL_ID);
        mBuilder.setSmallIcon(icon)
                .setShowWhen(true)
                .setContentTitle(title)
                .setContentText(contentText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(contentText + "\n\n" + extendedText))
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Android 7 and below instead of the channel
                .setContentIntent(resultPendingIntent)
                .setAutoCancel(true)
                // addAction(drawable, charsequence, pendingintent) is deprecated as of Android 7.
                // The icon is not available any more but it should be provided for the under 7.
                .addAction(R.drawable.ic_notification_snooze, "Snooze", snoozePendingIntent)
                .build();

        // Set an vibrator to the notification by the build version
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = createNotificationChannel();
            if(channel != null) channel.setVibrationPattern(new long[]{0, 500, 500, 500, 500, 500});

        } else mBuilder.setVibrate(new long[]{0, 500, 500, 500, 500, 500});

        Notification notification = mBuilder.build();
        // With the Noti tag, NotificationManager.cancel(id) does not work.
        //notiManager.notify(tag, notiId, notification);
        notiManager.notify(notiId, notification);

    }

    private PendingIntent createResultPendingIntent(int notiId, String providerId, String name, int category) {
        // Create an Intent for the activity you want to start
        Intent resultIntent = new Intent(context, ExpenseActivity.class);
        //Intent resultIntent = new Intent();
        //no idea how it works.
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        resultIntent.setAction(Constants.NOTI_GEOFENCE);
        resultIntent.putExtra(Constants.GEO_ID, providerId);
        resultIntent.putExtra(Constants.GEO_CATEGORY, category);
        resultIntent.putExtra(Constants.GEO_NAME, name);
        resultIntent.putExtra(Constants.GEO_TIME, geoTime);

        // Create the TaskStackBuilder and add the intent, which inflates the back stack.
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntentWithParentStack(resultIntent);
        stackBuilder.addParentStack(MainActivity.class);
        stackBuilder.addNextIntent(resultIntent);
        // More research on what this works for.
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

        // Get the PendingIntent containing the entire back stack
        return stackBuilder.getPendingIntent(notiId, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    // When clicking the snooze button, renturn an PendingIntent that sends an broadcast to create
    // WorkManager to make an snooze work delated for a fixed period.
    private PendingIntent createSnoozePendingIntent(int notiId, String providerId, String name, int category) {
        Intent snoozeIntent = new Intent(context, SnoozeBroadcastReceiver.class);
        snoozeIntent.setAction(Constants.NOTI_SNOOZE);
        snoozeIntent.putExtra(Constants.GEO_ID, providerId);
        snoozeIntent.putExtra(Constants.GEO_NAME, name);
        snoozeIntent.putExtra(Constants.GEO_CATEGORY, category);
        snoozeIntent.putExtra(Constants.GEO_TIME, geoTime);
        snoozeIntent.putExtra(Constants.NOTI_ID,  notiId);

        //return PendingIntent.getBroadcast(context, notiId, snoozeIntent, 0);
        return PendingIntent.getBroadcast(context, notiId, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    // Create a unique notification id using the current time.
    private int createID() {
        Calendar calendar = Calendar.getInstance();
        //calendar.setTimeInMillis(System.currentTimeMillis());
        return Integer.parseInt(new SimpleDateFormat("ddHHmmss", Locale.getDefault()).format(calendar.getTime()));

    }

    // Create Notification Channel only for Android 8+
    private NotificationChannel createNotificationChannel() {
        // Create the NotificationChannel, but only on API 26+ because the NotificationChannel class
        // is newly introduced, not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = context.getString(R.string.noti_ch_name);
            String description = context.getString(R.string.noti_ch_description);
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(Constants.CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) notificationManager.createNotificationChannel(channel);
            return channel;
        }

        return null;
    }
}
