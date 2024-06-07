package com.silverback.carman.threads;

import android.os.Build;
import android.os.Process;
import android.util.Log;
import android.util.SparseArray;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;

public class StationHydroInfoRunnable implements Runnable {
    private static final String baseUrl = "https://el.h2nbiz.or.kr/api/chrstnList/";
    private static final String apiKey = "FH2urst1WL61F4tkPb70E3M77FUgwH23j1Fn3d8J6rp4I2y3Nt6x522WwQ09Go0Q";

    private final List<StationHydroStnRunnable.HydroStationModel> hydroStnList;
    private final SparseArray<HydroInfoModel> sparseHydroArray;
    private final StationHydroCallback callback;

    public interface StationHydroCallback {
        void setHydroInfoTaskThread(Thread thread);
        void setHydroInfoList(SparseArray<HydroInfoModel> sparseArray);
    }

    public interface RetrofitApi {
        @GET("currentInfo")
        Call<List<HydroInfoModel>> getHydroInfoData();
    }

    public StationHydroInfoRunnable(List<StationHydroStnRunnable.HydroStationModel> hydroStnList,
                                    StationHydroCallback callback )
    {
        this.hydroStnList = hydroStnList;
        this.callback = callback;
        this.sparseHydroArray = new SparseArray<>();
    }


    @Override
    public void run() {
        callback.setHydroInfoTaskThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Call<List<HydroInfoModel>> call = RetrofitClient.getIntance().getRetrofitApi().getHydroInfoData();
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<HydroInfoModel>> call,
                                   @NonNull Response<List<HydroInfoModel>> response) {

                List<HydroInfoModel> itemList = response.body();

                try {
                    if (itemList == null) throw new NullPointerException();
                } catch (NullPointerException e) {
                    StackTraceElement[] elements = e.getStackTrace();
                    for(StackTraceElement element : elements) {
                        Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                    }
                    return;
                }

                List<HydroInfoModel> filteredList;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        filteredList = itemList.stream()
                                .filter(stnList -> hydroStnList.stream().anyMatch(infoList ->
                                        infoList.hydroId.equals(stnList.hydroId)))
                                .toList();
                    } else {
                        filteredList = itemList.stream()
                                .filter(stnList -> hydroStnList.stream().anyMatch(infoList ->
                                        infoList.hydroId.equals(stnList.hydroId)))
                                .collect(Collectors.toList());
                    }

                    for(int i = 0; i < filteredList.size(); i++) {
                        addHydroInfoData(i, hydroStnList.get(i), filteredList.get(i));
                    }

                } else {
                    int index = 0;
                    for (StationHydroStnRunnable.HydroStationModel stationModel : hydroStnList) {
                        for (HydroInfoModel infoModel : itemList) {
                            if (stationModel.hydroId.equals(infoModel.hydroId)) {
                                addHydroInfoData(index, stationModel, infoModel);
                                break;
                            }
                        }

                        index++;
                    }
                }

                callback.setHydroInfoList(sparseHydroArray);
            }

            @Override
            public void onFailure(@NonNull Call<List<HydroInfoModel>> call, @NonNull Throwable t) {
                StackTraceElement[] elements = t.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(t.getMessage()));
                }

                Thread.currentThread().interrupt();

            }
        });

    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(chain -> {
                Request original = chain.request();
                Request.Builder builder = original.newBuilder().header("Authorization", apiKey);
                return chain.proceed(builder.build());
            })
            .build();

    private static class RetrofitClient {
        private final StationHydroInfoRunnable.RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
            retrofitApi = retrofit.create(StationHydroInfoRunnable.RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() { return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi; }
    }

    public static class HydroInfoModel {
        @SerializedName("chrstn_mno")
        public String hydroId;

        @SerializedName("tt_pressr")
        public int hydroPressure;

        @SerializedName("prfect_elctc_posbl_alge")
        public int chgrCapa;

        @SerializedName("wait_vhcle_alge")
        public int waitingVehicle;

        @SerializedName("cnf_sttus_cd")
        public int state;

        @SerializedName("oper_sttus_cd")
        public int operation;

        @SerializedName("pos_sttus_cd")
        public int pos;

    }

    private void addHydroInfoData(int index, StationHydroStnRunnable.HydroStationModel stnModel,
                                  HydroInfoModel infoModel)
    {
        sparseHydroArray.put(index, infoModel);
        stnModel.setChargeCapa(infoModel.chgrCapa);
        stnModel.setHydroPressure(infoModel.hydroPressure);
        stnModel.setWaitingVehicle(infoModel.waitingVehicle);
        stnModel.setPosState(infoModel.pos);
    }
}
