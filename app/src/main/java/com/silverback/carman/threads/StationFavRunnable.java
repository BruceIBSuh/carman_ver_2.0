package com.silverback.carman.threads;


import static com.silverback.carman.threads.StationFavRunnable.RetrofitApi.BASE_URL;

import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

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

    public interface RetrofitApi {
        String BASE_URL = "https://www.opinet.co.kr/api/";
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

            call.enqueue(new Callback<FavStationModel>() {
                @Override
                public void onResponse(@NonNull Call<FavStationModel> call,
                                       @NonNull Response<FavStationModel> response) {
                    FavStationModel model = response.body();
                    if(model != null && model.result.info.size() > 0) {
                        Info info = model.result.info.get(0);
                        mCallback.setFavoriteInfo(info);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<FavStationModel> call, @NonNull Throwable t) {
                    Thread.currentThread().interrupt();
                    t.printStackTrace();
                }
            });

        } catch(InterruptedException e) { e.printStackTrace(); }
    }

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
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
        private String oilCode;
        @Keep
        @SerializedName("PRICE")
        private int price;
        @Keep
        @SerializedName("TRADE_DT")
        private String tradeDate;
        @Keep
        @SerializedName("TRADE_TM")
        private String tradeTime;

        public String getOilCode() { return oilCode; }
        public int getPrice() { return price; }
        public String getTradeDate() { return tradeDate; }
        @Keep
        public String getTradeTime() { return tradeTime; }
    }
}
