package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationHydroTask.HYDRO_TASK_FAIL;
import static com.silverback.carman.threads.StationHydroTask.HYDRO_TASK_SUCCESS;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.google.gson.annotations.SerializedName;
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

public class StationHydroRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroRunnable.class);

    private static final String baseUrl = "http://el.h2nbiz.or.kr/api/chrstnList/";
    private static final String apiKey = "FH2urst1WL61F4tkPb70E3M77FUgwH23j1Fn3d8J6rp4I2y3Nt6x522WwQ09Go0Q";

    private final SharedPreferences mSettings;
    private final HydroStationCallback callback;
    private List<HydroStationModel> itemList;


    public interface HydroStationCallback {
        Location getHydroLocation();
        void setHydroStationThread(Thread thread);
        void setHydroStationList(List<HydroStationModel> obj);
        void handleTaskState(int state);
        void notifyException(String msg);
    }

    public interface HydroApiService {
        @GET("operationInfo") // Replace with your actual endpoint
        Call<List<HydroStationModel>> getData(@Header("Authorization") String key);
    }

    public StationHydroRunnable(Context context, HydroStationCallback callback) {
        this.callback = callback;
        this.mSettings = PreferenceManager.getDefaultSharedPreferences(context);
        this.itemList = new ArrayList<>();
    }

    @Override
    public void run() {
        callback.setHydroStationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location loc = callback.getHydroLocation();
        int hydroRadius = Integer.parseInt(mSettings.getString("pref_hydro_station", "25000"));

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                /*
                .addInterceptor(new Interceptor() {
                    @NonNull
                    @Override
                    public okhttp3.Response intercept(@NonNull Chain chain) throws IOException {
                        Request original = chain.request();
                        Request.Builder builder = original.newBuilder().header("Authorization", apiKey);

                        return chain.proceed(builder.build());
                    }
                })

                 */
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl) // Replace with your base URL
                //.client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        HydroApiService apiService = retrofit.create(HydroApiService.class);
        Call<List<HydroStationModel>> call = apiService.getData(apiKey);
        //Response<HydroStationList> response = call.execute();

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<HydroStationModel>> call,
                                   @NonNull Response<List<HydroStationModel>> response) {
                itemList.clear();
                itemList = response.body();
                assert itemList != null;


                float[] results = new float[3];
                if (itemList.size() > 0) {
                    for (int i = itemList.size() - 1; i >= 0; i--) {
                        Location.distanceBetween(loc.getLatitude(), loc.getLongitude(),
                                itemList.get(i).latitude, itemList.get(i).longitude, results
                        );

                        log.i("LOCATION: %s, %s", itemList.get(i).longitude, itemList.get(i).latitude);

                        int distance = (int) results[0];
                        if (distance > hydroRadius) itemList.remove(i);
                        else itemList.get(i).setDistance(distance);
                    }

                    if (itemList.size() > 0) {
                        callback.setHydroStationList(itemList);
                        callback.handleTaskState(HYDRO_TASK_SUCCESS);

                    } else {
                        callback.handleTaskState(HYDRO_TASK_FAIL);
                    }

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

    public static class HydroStationModel implements Parcelable {
        @SerializedName("chrstn_mno")
        public String hydroId;

        @SerializedName("chrstn_nm")
        public String hydroName;

        @SerializedName("chrstn_cttpc")
        public String hydroCall;

        @SerializedName("road_nm_addr")
        public String addrNew;

        @SerializedName("lotno_addr")
        public String addrOld;

        @SerializedName("vhcle_kind_nm")
        public String vehicle;

        @SerializedName("echrgeqp_ty_cd")
        public String dispenser;

        @SerializedName("ntsl_pc")
        public int hydroPrice;

        @SerializedName("use_posbl_dotw")
        public String bizHour;

        @SerializedName("let")
        public double latitude;
        @SerializedName("lon")
        public double longitude;

        public int distance;
        public void setDistance(int distance) { this.distance = distance; }
        public int getDistance() { return distance; }

        public HydroStationModel(Parcel in) {
            hydroId = in.readString();
            hydroName = in.readString();
            hydroCall = in.readString();
            addrNew = in.readString();
            addrOld = in.readString();
            addrNew = in.readString();
            vehicle = in.readString();
            bizHour = in.readString();
            dispenser = in.readString();
            hydroPrice = in.readInt();
            latitude = in.readDouble();
            longitude = in.readDouble();
        }

        public static final Parcelable.Creator<HydroStationModel> CREATOR = new Parcelable.Creator<>() {
            @Override
            public HydroStationModel createFromParcel(Parcel in) {
                return new HydroStationModel(in);
            }

            @Override
            public HydroStationModel[] newArray(int size) {
                return new HydroStationModel[size];
            }
        };

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(@NonNull Parcel out, int i) {
            out.writeString(hydroId);
            out.writeString(hydroName);
            out.writeString(hydroCall);
            out.writeString(addrNew);
            out.writeString(addrOld);
            out.writeString(vehicle);
            out.writeString(bizHour);
            out.writeString(dispenser);
            out.writeInt(hydroPrice);
            out.writeDouble(latitude);
            out.writeDouble(longitude);
        }
    }
}
