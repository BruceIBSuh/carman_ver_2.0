package com.silverback.carman.threads;

import android.location.Location;
import android.os.Process;

import androidx.annotation.NonNull;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.Query;

public class StationHydroRunnable2 implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvRunnable.class);

    private static final String endPoint = "http://el.h2nbiz.or.kr";
    private static final String apiKey = "FH2urst1WL61F4tkPb70E3M77FUgwH23j1Fn3d8J6rp4I2y3Nt6x522WwQ09Go0Q";

    private HydroStationCallback callback;

    public interface HydroStationCallback {
        Location getHydroLocation();
        void setHydroStationThread(Thread thread);
        void setHydroStationList(List<StationHydroRunnable.HydroStationObj> hydroList);
        void notifyException(String msg);
        void handleTaskState(int state);
    }

    public StationHydroRunnable2(HydroStationCallback callback) {
        this.callback = callback;
    }

    @Override
    public void run() {
        callback.setHydroStationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location location = callback.getHydroLocation();


        Call<HydroStationModel> call = RetrofitClient.getIntance()
                .getRetrofitApi().requestHydroStation(apiKey);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<HydroStationModel> call,
                                   @NonNull Response<HydroStationModel> response) {

                HydroStationModel model = response.body();
                log.i("hydro model: %s", model);
            }

            @Override
            public void onFailure(@NonNull Call<HydroStationModel> call, @NonNull Throwable t) {
                log.e("hydro model failed: %s", t);
            }
        });


    }


    private interface RetrofitApi {
        @GET("/api/chrstnList/basics")
        Call<HydroStationModel> requestHydroStation (
            @Header("Authorization") String apiKey
        );
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient().newBuilder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            /*
            .addInterceptor(chain -> {
                Request original = chain.request();
                Request request = original.newBuilder()
                        .header("Authorization", apiKey)
                        .method(original.method(), original.body())
                        .build();
                return chain.proceed(request);
            })
            */
            .build();


    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(endPoint)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() {return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi;}
    }


    public static class HydroStationModel {

    }

}
