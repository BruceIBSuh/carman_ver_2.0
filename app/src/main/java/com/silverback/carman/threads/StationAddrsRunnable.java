package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_SUCCESS;

import android.location.Location;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Query;

public class StationAddrsRunnable implements Runnable {

    private static final String endPoint = "https://naveropenapi.apigw.ntruss.com";
    private final StationAddrsCallback callback;
    private final CollectionReference colRef;

    public interface StationAddrsCallback {
        Location getEvStationLocation();
        void setStationAddrsThread(Thread thread);
        void setEvRequest(EvStationRequest evRequest);
        void notifyAddrsException(Exception e);
        void handleTaskState(int state);
    }

    public interface RetrofitApi {
        @GET("/map-reversegeocode/v2/gc")
        @Headers({
                "X-NCP-APIGW-API-KEY-ID:ortunjkmiq",
                "X-NCP-APIGW-API-KEY:R1FUEHHY2awXcKhjREaRvq9q4UrLWfmFWkOACYkL"
        })

        Call<NaverGeoModel> getReverseAddrsData(
                @Query(value="coords") String coord,
                @Query(value="output") String output
        );
    }

    public StationAddrsRunnable(StationAddrsCallback callback) {
        this.callback = callback;
        colRef = FirebaseFirestore.getInstance().collection("admin_district");
    }

    @Override
    public void run() {
        callback.setStationAddrsThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location location = callback.getEvStationLocation();
        String coord = location.getLongitude() + "," + location.getLatitude();

        Call<NaverGeoModel> call = RetrofitClient.getInstance()
                .getRetrofitApi()
                .getReverseAddrsData(coord, "json");

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<NaverGeoModel> call,
                                   @NonNull Response<NaverGeoModel> response) {

                NaverGeoModel model = response.body();
                if(model == null) {
                    callback.notifyAddrsException(new NullPointerException());
                    Thread.currentThread().interrupt();
                    return;
                }

                List<Addrs> addressList = model.addrsList;
                if(addressList == null || addressList.size() == 0) {
                    callback.notifyAddrsException(new IndexOutOfBoundsException());
                    Thread.currentThread().interrupt();
                    return;
                }

                Area area = addressList.get(0).area;
                final String sido = area.area_1.name;
                final String sigun = area.area_2.name.split("\\W+")[0];

                queryDistrictCode(sido, sigun);
            }

            @Override
            public void onFailure(@NonNull Call<NaverGeoModel> call, @NonNull Throwable t) {
                callback.notifyAddrsException(new SocketTimeoutException(t.toString()));
                t.printStackTrace();
            }
        });
    }



    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(endPoint)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getInstance() { return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi; }
    }

    public static class NaverGeoModel {
        @SerializedName("results")
        public List<Addrs> addrsList;
    }

    public static class Addrs {
        @SerializedName("name")
        public String name;
        @SerializedName("region")
        public Area area;
    }

    public static class Area {
        @SerializedName("area1")
        public AreaInfo area_1;

        @SerializedName("area2")
        public AreaInfo area_2;

        @Keep
        @SerializedName("area3")
        public AreaInfo area_3;
    }

    public static class AreaInfo {
        @SerializedName("name")
        public String name;
    }

    private void queryDistrictCode(String sidoName, String sigunName) {
        colRef.document(sidoName).collection("sigun").document(sigunName).get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();
                if(snapshot.exists()) {
                    EvStationRequest evRequest = snapshot.toObject(EvStationRequest.class);
                    callback.setEvRequest(evRequest);
                    callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
                }
            }
        });
    }

    public static class EvStationRequest {
        @Keep
        public EvStationRequest() {}

        @PropertyName("sigun_code")
        public String sigunCode;

        @PropertyName("max_num")
        public int maxNumber;

        @Keep
        @PropertyName("srch_radius")
        public int searchRadius;
    }
}
