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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.BaseActivity;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class GeofenceNotiWorker extends Worker {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeofenceNotiWorker.class);
    private enum Sender {Geofence, Snooze}

    private final Context context;
    private final CarmanDatabase mRoom;
    private final NotificationManagerCompat notiManager;
    private final Retrofit retrofit;
    private String fuelCode;
    private int geoPrice;

    public interface RetrofitApi {
        @GET("detailById.do")
        Call<FavPriceModel> getFavPriceModel (
                @Query("code") String code,
                @Query("id") String id,
                @Query("out") String out
        );
    }

    public GeofenceNotiWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        this.context = context;
        notiManager = NotificationManagerCompat.from(context);
        mRoom = CarmanDatabase.getDatabaseInstance(context);

        final String BASE_URL = "https://www.opinet.co.kr/api/";
        Gson gson = new GsonBuilder().setLenient().create(); //make it less strict
        retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();
    }

    @NonNull
    @Override
    public Result doWork() {
        int senderCode = getInputData().getInt("geofence", 0);
        Sender sender = Sender.values()[senderCode];

        switch(sender) {
            case Geofence:
                String[] arrReqId = getInputData().getStringArray("requestId");
                assert arrReqId  != null;
                fuelCode = getInputData().getString("fuelCode");
                long visitTime = getInputData().getLong("visitTime", -1);

                for(String geoId : arrReqId) {
                    FavProviderEntity entity = mRoom.favoriteModel().queryGeofenceProvider(geoId);
                    final int notiId = createID();
                    String stnId = entity.stationId;
                    String name = entity.stationName;
                    String addrs = entity.addrsNew;
                    int category = entity.category;

                    if(category == Constants.GAS) {
                        // Get the pric list of a station triggered by the geofence
                        Call<FavPriceModel> call = retrofit.create(RetrofitApi.class)
                                .getFavPriceModel("F186170711", stnId, "json");
                        call.enqueue(new Callback<FavPriceModel>() {
                            @Override
                            public void onResponse(@NonNull Call<FavPriceModel> call,
                                                   @NonNull Response<FavPriceModel> response) {
                                FavPriceModel model = response.body();
                                assert model != null;
                                PriceInfo info = model.result.info.get(0);
                                for(OilPrice oilPrice : info.oilPriceList){
                                    if(oilPrice.oilCode.matches(fuelCode)) {
                                        geoPrice = oilPrice.price;
                                        break;
                                    }
                                }
                                createNotification(notiId, stnId, name, addrs, category, geoPrice, visitTime);
                            }

                            @Override
                            public void onFailure(@NonNull Call<FavPriceModel> call, @NonNull Throwable t) {}
                        });

                    } else if(category == Constants.SVC) {
                        createNotification(notiId, stnId, name, addrs, category, geoPrice, visitTime);
                    }



                }
                break;

            case Snooze:
                String id = getInputData().getString(Constants.GEO_ID);
                String name = getInputData().getString(Constants.GEO_NAME);
                String addrs = getInputData().getString(Constants.GEO_ADDRS);
                int category = getInputData().getInt(Constants.GEO_CATEGORY, -1);
                int geoPrice = getInputData().getInt(Constants.GEO_OILPRICE, -1);
                int snoozeId = getInputData().getInt(Constants.NOTI_ID, -1);
                long snoozeTime = getInputData().getLong(Constants.GEO_TIME, -1);
                createNotification(snoozeId, id, name, addrs, category, geoPrice, snoozeTime);
                break;
        }

        return Result.success();
    }

    // Make the notification title and bigText(contentText and extendedText).
    private void createNotification(int notiId, String providerId, String name, String addrs,
                                    int category, int geoPrice, long visitTime) {

        String title = null;
        String extendedText = null;

        final String pattern = context.getString(R.string.date_format_6);
        String time = BaseActivity.formatMilliseconds(pattern, visitTime);
        String contentText = String.format("%s\n%s\n%s", name, addrs, time);
        this.geoPrice = geoPrice;

        switch(category) {
            case Constants.GAS: // gas station
                title = context.getString(R.string.noti_geofence_title_gas);
                extendedText = context.getResources().getString(R.string.noti_geofence_content_gas);
                break;

            case Constants.SVC: // car center
                title = context.getString(R.string.noti_geofence_title_svc);
                extendedText = context.getResources().getString(R.string.noti_geofence_content_svc);
                break;

            default: break;
        }

        // Create PendingIntents for setContentIntent and addAction(Snooze)
        PendingIntent resultIntent = createResultPendingIntent(notiId, providerId, name, category, geoPrice, visitTime);
        //PendingIntent snoozeIntent = createSnoozePendingIntent(notiId, providerId, name, category, addrs, geoPrice);
        int icon = (category == Constants.GAS)? R.drawable.ic_gas_station:R.drawable.ic_service_center;

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context, Constants.CHANNEL_ID);
        mBuilder.setSmallIcon(icon)
                .setShowWhen(true)
                .setContentTitle(title)
                .setContentText(contentText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(contentText + "\n\n" + extendedText))
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Android 7 and below instead of the channel
                .setContentIntent(resultIntent)
                .setAutoCancel(true)
                // addAction(drawable, charsequence, pendingintent) is deprecated as of Android 7.
                // The icon is not available any more but it should be provided for the under 7.
                .addAction(R.drawable.ic_notification_snooze, "Snooze", createSnoozePendingIntent(
                        notiId, providerId, name, category, addrs, geoPrice, visitTime)
                ).build();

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

    private PendingIntent createResultPendingIntent(int notiId, String providerId, String name,
                                                    int category, int geoPrice, long visitTime) {
        // Create an Intent for the activity you want to start
        Intent resultIntent = new Intent(context, ExpenseActivity.class);
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        resultIntent.setAction(Constants.GEOFENCE_NOTI); // More research on the custom Intent action.
        resultIntent.putExtra(Constants.GEOFENCE_NOTI, true);
        resultIntent.putExtra(Constants.GEO_ID, providerId);
        resultIntent.putExtra(Constants.GEO_CATEGORY, category);
        resultIntent.putExtra(Constants.GEO_NAME, name);
        resultIntent.putExtra(Constants.GEO_TIME, visitTime);
        resultIntent.putExtra(Constants.GEO_OILPRICE, geoPrice);

        // Create the TaskStackBuilder and add the intent, which inflates the back stack.
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntentWithParentStack(resultIntent);
        stackBuilder.addParentStack(MainActivity.class);
        stackBuilder.addNextIntent(resultIntent);
        // More research on what this works for.
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

        // Get the PendingIntent containing the entire back stack
        int flag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ?
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE :
                PendingIntent.FLAG_UPDATE_CURRENT;
        return stackBuilder.getPendingIntent(notiId, flag);
    }

    // When clicking the snooze button, renturn an PendingIntent that sends an broadcast to create
    // WorkManager to make an snooze work delated for a fixed period.
    private PendingIntent createSnoozePendingIntent(int snoozeId, String id, String name,
                                                    int category, String addrs, int geoPrice,
                                                    long snoozeTime ) {

        Intent snoozeIntent = new Intent(context, SnoozeBroadcastReceiver.class);
        snoozeIntent.setAction(Constants.NOTI_SNOOZE);
        snoozeIntent.putExtra(Constants.GEO_ID, id);
        snoozeIntent.putExtra(Constants.GEO_NAME, name);
        snoozeIntent.putExtra(Constants.GEO_CATEGORY, category);
        snoozeIntent.putExtra(Constants.GEO_ADDRS, addrs);
        snoozeIntent.putExtra(Constants.GEO_TIME, snoozeTime);
        snoozeIntent.putExtra(Constants.GEO_OILPRICE, geoPrice);
        snoozeIntent.putExtra(Constants.NOTI_ID,  snoozeId);

        //return PendingIntent.getBroadcast(context, notiId, snoozeIntent, 0);
        return PendingIntent.getBroadcast(context, snoozeId, snoozeIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
    }

    // Create a unique notification id using the current time.
    private int createID() {
        Calendar calendar = Calendar.getInstance();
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


    private static class FavPriceModel {
        @SerializedName("RESULT")
        //@Expose
        public RetrofitResult result;
    }
    private static class RetrofitResult {
        @SerializedName("OIL")
        //@Expose
        public List<PriceInfo> info;
    }
    private static class PriceInfo {
        @SerializedName("OIL_PRICE")
        //@Expose
        public List<OilPrice> oilPriceList;
    }

    private static class OilPrice implements Serializable {
        @SerializedName("PRODCD")
        public String oilCode;
        @SerializedName("PRICE")
        public int price;
        @SerializedName("TRADE_DT")
        @Expose
        public String tradeDate;
        @SerializedName("TRADE_TM")
        @Expose
        public String tradeTime;
    }
}
