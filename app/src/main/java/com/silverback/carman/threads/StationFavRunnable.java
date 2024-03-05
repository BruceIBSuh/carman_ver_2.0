package com.silverback.carman.threads;

import android.os.Process;
import android.util.Log;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class StationFavRunnable implements Runnable {

    private final StationFavoriteMethods mCallback;

    public interface StationFavoriteMethods {
        void setFavoriteThread(Thread thread);
        String getStationId();
        void setFavoriteInfo(Info info);
    }

    private interface RetrofitApi {

        @GET("detailById.do")
        Call<FavStationModel> getStationInfoModel (
                @Query("code") String code,
                @Query("id") String id,
                @Query("out") String out
        );
    }

    public StationFavRunnable(StationFavoriteMethods callback) {
        mCallback = callback;
    }

    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        mCallback.setFavoriteThread(Thread.currentThread());

        try {
            if(Thread.interrupted()) throw new InterruptedException();
            final String key = "F186170711";
            Call<FavStationModel> call = RetrofitClient.getIntance()
                    .getRetrofitApi()
                    .getStationInfoModel(key, mCallback.getStationId(), "json");

            call.enqueue(new Callback<>() {
                @Override
                public void onResponse(@NonNull Call<FavStationModel> call,
                                       @NonNull Response<FavStationModel> response) {
                    FavStationModel model = response.body();
                    if (model != null && !model.result.info.isEmpty()) {
                        Info info = model.result.info.get(0);
                        mCallback.setFavoriteInfo(info);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<FavStationModel> call, @NonNull Throwable t) {
                    Thread.currentThread().interrupt();
                    StackTraceElement[] elements = t.getStackTrace();
                    for (StackTraceElement element : elements) {
                        Log.e(element.toString(), Objects.requireNonNull(t.getMessage()));
                    }
                }
            });

        } catch(InterruptedException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("https://www.opinet.co.kr/api/")
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder {
            private static final RetrofitClient sInstance = new RetrofitClient();
        }
        public static RetrofitClient getIntance() {
            return RetrofitClient.LazyHolder.sInstance;
        }
        public RetrofitApi getRetrofitApi() {
            return retrofitApi;
        }
    }

    private static class FavStationModel {
        @SerializedName("RESULT")
        @Expose
        public Result result;
    }

    private static class Result {
        @SerializedName("OIL")
        @Expose
        public List<Info> info;
    }

    public static class Info {
        public Info() {}

        @SerializedName("UNI_ID")
        public String stationId;

        @SerializedName("OS_NM")
        public String stationName;

        @Keep
        @SerializedName("POLL_DIV_CD")
        public String companyCode;

        @Keep
        @SerializedName("VAN_ADR")
        public String addrsOld;

        @SerializedName("NEW_ADR")
        public String addrsNew;

        @Keep
        @SerializedName("CAR_WASH_YN")
        public String carWashYN;

        @Keep
        @SerializedName("CVS_YN")
        public String cvsYN;

        @Keep
        @SerializedName("MAINT_YN")
        public String maintYN;

        @SerializedName("GIS_X_COOR")
        public double x;

        @SerializedName("GIS_Y_COOR")
        public double y;

        @SerializedName("OIL_PRICE")
        public List<OilPrice> oilPriceList;

    }


    public static class OilPrice {
        public OilPrice() {}
        @Keep
        @SerializedName("PRODCD")
        public String oilCode;

        @Keep
        @SerializedName("PRICE")
        public int price;

        @Keep
        @SerializedName("TRADE_DT")
        public String tradeDate;

        @Keep
        @SerializedName("TRADE_TM")
        public String tradeTime;

    }
}
