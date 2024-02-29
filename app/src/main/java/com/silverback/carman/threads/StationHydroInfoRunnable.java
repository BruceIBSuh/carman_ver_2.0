package com.silverback.carman.threads;

import android.os.Process;
import android.util.SparseArray;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.List;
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
import retrofit2.http.Query;

public class StationHydroInfoRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroInfoRunnable.class);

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
        //this.hydroStnModel = hydroStnModel;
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
                    e.printStackTrace();
                    return;
                }

                List<HydroInfoModel> filteredList;
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    filteredList = itemList.stream()
                            .filter(stnList -> hydroStnList.stream().anyMatch(infoList ->
                                    infoList.hydroId.equals(stnList.hydroId)))
                            .collect(Collectors.toList());

                    for(int i = 0; i < filteredList.size(); i++) {
                        addHydroInfoData(i, hydroStnList.get(i), filteredList.get(i));
                        /*
                        sparseHydroArray.put(i, filteredList.get(i));
                        hydroStnList.get(i).setOperationCode(filteredList.get(i).operation);
                        hydroStnList.get(i).setChargeCapa(filteredList.get(i).chgrCapa);
                        hydroStnList.get(i).setHydroPressure(filteredList.get(i).hydroPressure);
                        hydroStnList.get(i).setWaitingVehicle(filteredList.get(i).waitingVehicle);
                        hydroStnList.get(i).setPosState(filteredList.get(i).pos);

                         */
                    }

                } else {
                    log.i("hydroStnList: %s", hydroStnList.size());
                    int index = 0;
                    for (StationHydroStnRunnable.HydroStationModel stationModel : hydroStnList) {
                        for (HydroInfoModel infoModel : itemList) {
                            if (stationModel.hydroId.equals(infoModel.hydroId)) {
                                addHydroInfoData(index, stationModel, infoModel);
                                break;
                                /*
                                log.i("info index: %s", index);
                                sparseHydroArray.put(index, infoModel);
                                stationModel.setOperationCode(infoModel.operation);
                                stationModel.setChargeCapa(infoModel.chgrCapa);
                                stationModel.setHydroPressure(infoModel.hydroPressure);
                                stationModel.setWaitingVehicle(infoModel.waitingVehicle);
                                stationModel.setPosState(infoModel.pos);
                                break;

                                 */
                            }
                        }

                        index++;
                    }
                }

                callback.setHydroInfoList(sparseHydroArray);
            }

            @Override
            public void onFailure(@NonNull Call<List<HydroInfoModel>> call, @NonNull Throwable t) {
                t.printStackTrace();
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

        @SerializedName("chrstn_nm")
        public String hydroName;

        @SerializedName("tt_pressr")
        public int hydroPressure;

        @SerializedName("prfect_elctc_posbl_alge")
        public int chgrCapa;

        @SerializedName("wait_vhcle_alge")
        public int waitingVehicle;

        @SerializedName("cnf_sttus_cd")
        public int state;

        @SerializedName("cnf_sttus_nm")
        public String stnState;

        @SerializedName("oper_sttus_cd")
        public int operation;

        @SerializedName("oper_sttus_nm")
        public String stnOperation;

        @SerializedName("pos_sttus_cd")
        public int pos;

        @SerializedName("pos_sttus_nm")
        public String posState;

        @SerializedName("last_mdfcn_dt")
        public String lastUpdate;
    }

    private void addHydroInfoData(int index, StationHydroStnRunnable.HydroStationModel stnModel,
                                  HydroInfoModel infoModel)
    {
        sparseHydroArray.put(index, infoModel);
        stnModel.setOperationCode(infoModel.operation);
        stnModel.setChargeCapa(infoModel.chgrCapa);
        stnModel.setHydroPressure(infoModel.hydroPressure);
        stnModel.setWaitingVehicle(infoModel.waitingVehicle);
        stnModel.setPosState(infoModel.pos);
    }
}
