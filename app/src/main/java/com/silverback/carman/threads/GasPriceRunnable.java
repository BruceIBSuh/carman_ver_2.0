package com.silverback.carman.threads;

import static com.silverback.carman.threads.GasPriceTask.TASK_COMPLETE;
import static com.silverback.carman.threads.GasPriceTask.TASK_FAIL;

import android.content.Context;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.utils.Constants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class GasPriceRunnable implements Runnable {

    private static final String API_KEY = "F186170711";
    private static final String BASE_URL = "https://www.opinet.co.kr/api/";

    static final int AVG = 0;
    static final int SIDO = 1;
    static final int SIGUN = 2;

    private final Context context;
    private final OpinetPriceListMethods task;
    private final int category;


    public interface OpinetPriceListMethods {
        void setGasPriceThread(Thread currentThread);
        void setErrorMessage(String error);
        void handlePriceTaskState(int state);
        String getDistrictCode();
    }

    public interface RetrofitApi {
        @GET("avgAllPrice.do")
        Call<AvgPriceModel> getAvgPriceModel (
                @Query("code") String code,
                @Query("out") String out
        );

        @GET("avgSidoPrice.do")
        Call<SidoPriceModel> getSidoPriceModel(
                @Query("code") String code,
                @Query("out") String out,
                @Query("sido") String sido
        );

        @GET("avgSigunPrice.do")
        Call<SigunPriceModel> getSigunPriceModel(
                @Query("code") String code,
                @Query("out") String out,
                @Query("sido") String sido,
                @Query("sigun") String sigun
        );
    }

    GasPriceRunnable(Context context, int category, OpinetPriceListMethods task) {
        this.context = context;
        this.category = category;
        this.task = task;
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder()/*.setLenient()*/.create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { private static final RetrofitClient sInstance = new RetrofitClient(); }
        public static RetrofitClient getIntance() { return RetrofitClient.LazyHolder.sInstance; }
        public RetrofitApi getRetrofitApi() { return retrofitApi;}
    }

    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        try {
            switch(category) {
                case AVG:
                    task.setGasPriceThread(Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();

                    Call<AvgPriceModel> avgCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getAvgPriceModel(API_KEY, "json");

                    avgCall.enqueue(new Callback<AvgPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<AvgPriceModel> call,
                                               @NonNull Response<AvgPriceModel> response) {
                            AvgPriceModel avgModel = response.body();
                            assert avgModel != null;
                            List<AvgPrice> avgPriceList = new ArrayList<>(avgModel.result.avgPriceList);
                            if(!avgPriceList.isEmpty()) {
                                avgPriceList.remove(avgPriceList.get(3));
                                savePriceInfo(avgPriceList, Constants.AVG_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);
                            }

                        }

                        @Override
                        public void onFailure(@NonNull Call<AvgPriceModel> call, @NonNull Throwable t) {
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                        }
                    });

                    break;

                case SIDO:
                    task.setGasPriceThread(Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();
                    final String sidoCode = task.getDistrictCode().substring(0, 2);
                    Call<SidoPriceModel> sidoCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getSidoPriceModel(API_KEY, "json", sidoCode);

                    sidoCall.enqueue(new Callback<SidoPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<SidoPriceModel> call,
                                               @NonNull Response<SidoPriceModel> response) {
                            SidoPriceModel sidoModel = response.body();
                            assert sidoModel != null;
                            List<SidoPrice> sidoPriceList = new ArrayList<>(sidoModel.result.sidoPriceList);

                            if(!sidoPriceList.isEmpty()) {
                                savePriceInfo(sidoPriceList, Constants.SIDO_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);

                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<SidoPriceModel> call, @NonNull Throwable t) {
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                        }
                    });

                    break;

                case SIGUN:
                    task.setGasPriceThread(Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();

                    final String sigunCode = task.getDistrictCode();
                    Call<SigunPriceModel> sigunCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getSigunPriceModel(API_KEY, "json", sigunCode.substring(0, 2), sigunCode);

                    sigunCall.enqueue(new Callback<SigunPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<SigunPriceModel> call,
                                               @NonNull Response<SigunPriceModel> response) {
                            SigunPriceModel sigunModel = response.body();
                            assert sigunModel != null;
                            List<SigunPrice> sigunPriceList = new ArrayList<>(sigunModel.result.sigunPriceList);

                            if(!sigunPriceList.isEmpty()) {
                                savePriceInfo(sigunPriceList, Constants.SIGUN_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<SigunPriceModel> call, @NonNull Throwable t) {
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                        }
                    });

                    break;
            }

        } catch (InterruptedException e) {
            e.printStackTrace();
            task.setErrorMessage(e.getMessage());
            task.handlePriceTaskState(TASK_FAIL);
        }
    }

    private static class AvgPriceModel {
        @SerializedName("RESULT")
        public AvgResult result;
    }
    private static class AvgResult implements Serializable {
        @SerializedName("OIL")
        public List<AvgPrice> avgPriceList;

    }

    public static class AvgPrice implements Serializable {
        @Keep
        @SerializedName("TRADE_DT")
        public String tradeDt;

        @SerializedName("PRODCD")
        public String prodCd;

        @Keep
        @SerializedName("PRODNM")
        public String prodNm;

        @SerializedName("PRICE")
        public String price;

        @SerializedName("DIFF")
        public String diff;
    }

    private static class SidoPriceModel {
        @SerializedName("RESULT")
        public SidoResult result;
    }

    private static class SidoResult implements Serializable {
        @SerializedName("OIL")
        public List<SidoPrice> sidoPriceList;
    }

    public static class SidoPrice implements Serializable{
        @Keep
        @SerializedName("SIDOCD")
        public String sidoCd;

        @SerializedName("SIDONM")
        public String sidoName;

        @SerializedName("PRODCD")
        public String prodCd;

        @SerializedName("PRICE")
        public String price;

        @SerializedName("DIFF")
        public String diff;
    }

    private static class SigunPriceModel {
        @SerializedName("RESULT")
        public SigunResult result;
    }

    private static class SigunResult implements Serializable {
        @SerializedName("OIL")
        public List<SigunPrice> sigunPriceList;
    }

    public static class SigunPrice implements Serializable {
        @Keep
        @SerializedName("SIGUNCD")
        public String sigunCd;

        @SerializedName("SIGUNNM")
        public String sigunName;

        @SerializedName("PRODCD")
        public String prodCd;

        @SerializedName("PRICE")
        public String price;

        @SerializedName("DIFF")
        public String diff;

    }

    private synchronized void savePriceInfo(Object obj, String fName) {
        File file = new File(context.getCacheDir(), fName);
        try (FileOutputStream fos = new FileOutputStream(file);
             ObjectOutputStream oos = new ObjectOutputStream(fos)){
            oos.writeObject(obj);
        } catch (IOException e) { e.printStackTrace();}
    }



}
