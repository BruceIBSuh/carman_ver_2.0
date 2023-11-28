package com.silverback.carman.threads;

import android.location.Location;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.firebase.firestore.PropertyName;
import com.google.gson.GsonBuilder;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.converter.scalars.ScalarsConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Url;

public class StationHydroRunnable2 implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvRunnable.class);

    private static final String baseUrl = "http://el.h2nbiz.or.kr/api/chrstnList/currentInfo";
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
        log.i("Hydro Location: %s", location);


        try {
            URL url = new URL(baseUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", apiKey);

            int responseCode = conn.getResponseCode();
            log.i("responseCode: %s", responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                log.i("responseCode: %s", responseCode);
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }

                log.i("response: %s", sb.toString());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

        /*
        Call<String> call = RetrofitClient.getIntance()
                .getRetrofitApi().requestHydroStation("", apiKey);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call,
                                   @NonNull Response<String> response) {

                String model = response.body();
                log.d("hydro model: %s", model);
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable t) {
                log.e("hydro model failed: %s", t.toString());
            }
        });

    }

    public interface RetrofitApi {
        @GET
        Call<String> requestHydroStation (
                @Url String url,
                @Header("Authorization") String apiKey

        );
    }


    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)

            .addInterceptor(chain -> {
                Request original = chain.request();
                Request request = original.newBuilder()
                        .header("Authorization", apiKey)
                        .method(original.method(), original.body())
                        .build();
                return chain.proceed(request);
            })

            .build();


    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;

        private RetrofitClient() {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    //.addConverterFactory(ScalarsConverterFactory.create())
                    .addConverterFactory(GsonConverterFactory.create(new GsonBuilder().setLenient().create()))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() {return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi;}
    }


    public static class HydroStationModel {
        @Keep
        public HydroStationModel() {}

        @PropertyName("chrstn_nm")
        public String stnName;

        @PropertyName("chrstn_mno")
        public int stnId;
    }
    */

}
