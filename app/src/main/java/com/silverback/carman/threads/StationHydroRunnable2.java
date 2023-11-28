package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_TASK_SUCCESS;

import android.location.Location;
import android.os.Process;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;

public class StationHydroRunnable2 implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroRunnable2.class);

    private String baseUrl = "http://el.h2nbiz.or.kr/api/chrstnList/";
    private String apiKey = "FH2urst1WL61F4tkPb70E3M77FUgwH23j1Fn3d8J6rp4I2y3Nt6x522WwQ09Go0Q";

    private HydroStationCallback callback;


    public interface HydroStationCallback {
        Location getHydroLocation();
        void setHydroStationThread(Thread thread);
        void setHydroStationList(List<StationHydroRunnable.HydroStationObj> obj);
        void handleTaskState(int state);
        void notifyException(String msg);
    }

    public interface HydroApiService {
        @GET("operationInfo") // Replace with your actual endpoint
        Call<List<HydroStationModel>> getData(@Header("Authorization") String key);
    }

    public StationHydroRunnable2(HydroStationCallback callback) {
        this.callback = callback;
    }

    @Override
    public void run() {
        callback.setHydroStationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        Location loc = callback.getHydroLocation();

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl) // Replace with your base URL
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        HydroApiService apiService = retrofit.create(HydroApiService.class);
        Call<List<HydroStationModel>> call = apiService.getData(apiKey);
        //Response<HydroStationList> response = call.execute();

        call.enqueue(new Callback<List<HydroStationModel>>() {
            @Override
            public void onResponse(@NonNull Call<List<HydroStationModel>> call,
                                   @NonNull Response<List<HydroStationModel>> response) {
                // Handle successful response
                List<HydroStationModel> itemList = response.body();
                assert itemList != null;

                float[] results = new float[3];
                if(itemList.size() > 0) {
                    for (int i = itemList.size() - 1; i >= 0; i--) {
                        Location.distanceBetween (loc.getLatitude(), loc.getLongitude(),
                                itemList.get(i).latitude, itemList.get(i).longitude, results
                        );

                        int distance = (int) results[0];
                        log.i("distance: %s", distance);
                        if (distance > 10000) itemList.remove(i);
                        else {
                            log.i("hydro within distance: %s", itemList.get(i).hydroName);
                        }
                    }


                    //callback.setHydroStationList(itemList);
                    //callback.handleTaskState(EV_TASK_SUCCESS);

                } else {
                    Thread.currentThread().interrupt();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<HydroStationModel>> call, @NonNull Throwable t) {
                // Handle failure
                log.e("Hydro failed: %s", t);
            }
        });
    }

    private static class HydroStationModel {
        @SerializedName("chrstn_nm")
        public String hydroName;
        @SerializedName("chrstn_mno")
        public String hydroId;
        @SerializedName("let")
        public Double latitude;
        @SerializedName("lon")
        public Double longitude;
    }
}
