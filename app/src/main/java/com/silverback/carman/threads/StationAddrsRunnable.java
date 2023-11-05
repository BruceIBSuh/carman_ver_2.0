package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_SUCCESS;

import android.location.Location;
import android.os.Process;
import android.util.Log;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.gson.annotations.SerializedName;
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
import retrofit2.http.Headers;
import retrofit2.http.Query;

public class StationAddrsRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationAddrsRunnable.class);

    private static final String endPoint = "https://naveropenapi.apigw.ntruss.com";
    private final StationAddrsCallback callback;
    private final CollectionReference colRef;

    public interface StationAddrsCallback {
        Location getEvStationLocation();
        void setStationAddrsThread(Thread thread);
        void setEvRequest(EvStationRequest evRequest);
        void handleTaskState(int state);
    }

    public StationAddrsRunnable(StationAddrsCallback callback) {
        this.callback = callback;
        colRef = FirebaseFirestore.getInstance().collection("admin_addrs");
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

        call.enqueue(new Callback<NaverGeoModel>() {
            @Override
            public void onResponse(@NonNull Call<NaverGeoModel> call,
                                   @NonNull Response<NaverGeoModel> response) {

                NaverGeoModel model = response.body();
                assert model != null;

                List<Addrs> addressList = model.addrsList;
                Area area = addressList.get(0).area;
                final String sido = area.area_1.name;
                final String sigun = area.area_2.name;

                log.i("reverse address:%s, %s", sido, sigun);

                //queryDistrictCode(sido, sigun);
                querySigunCode(sido, sigun);
            }

            @Override
            public void onFailure(@NonNull Call<NaverGeoModel> call, @NonNull Throwable t) {
                t.printStackTrace();
            }
        });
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

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(10000, TimeUnit.MILLISECONDS)
            .readTimeout(10000, TimeUnit.MILLISECONDS)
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
        CollectionReference ref = FirebaseFirestore.getInstance().collection("admin_district");
        ref.document(sidoName).collection("sigun").document(sigunName).get()
                .addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        DocumentSnapshot snapshot = task.getResult();
                        log.i("sigun code: %s", snapshot.getString("sigun_code"));
                        EvStationRequest evRequest = snapshot.toObject(EvStationRequest.class);
                        callback.setEvRequest(evRequest);
                        callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
                    }

                });
    }


    private void querySigunCode(String sido, String sigun) {
        colRef.whereEqualTo("sido_name", sido).get().addOnSuccessListener(docs -> {
            for(QueryDocumentSnapshot doc : docs) {
                doc.getReference().collection("sigun").whereEqualTo("sigun_name", sigun).get()
                        .addOnSuccessListener(evShots -> {
                            for(QueryDocumentSnapshot snapshot : evShots) {
                                EvStationRequest evRequest = snapshot.toObject(EvStationRequest.class);
                                callback.setEvRequest(evRequest);
                                callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
                                break;
                            }
                        }).addOnFailureListener(Throwable::printStackTrace);
            }
        }).addOnFailureListener(Throwable::printStackTrace);
    }

    public static class EvStationRequest {
        public EvStationRequest() {}
        @PropertyName("sigun_name")
        public String sigunName;
        @Keep
        @PropertyName("sigun_ev_code")
        public String sigunCode;
        @Keep
        @PropertyName("max_number")
        public int maxNumber;
        @Keep
        @PropertyName("srch_radius")
        public int searchRadius;


        //@Keep
        //public String getSigunName() { return sigunName; }
        //public String getSigunCode() { return sigunCode; }
        //public int getMaxNumber() { return maxNumber; }
        //public int getSearchRadius() { return searchRadius; }
    }
}
