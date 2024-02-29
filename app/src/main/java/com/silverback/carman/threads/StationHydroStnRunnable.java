package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationHydroTask.HYDRO_TASK_FAIL;
import static com.silverback.carman.threads.StationHydroTask.HYDRO_TASK_SUCCESS;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;

public class StationHydroStnRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroStnRunnable.class);

    private static final String baseUrl = "http://el.h2nbiz.or.kr/api/chrstnList/";
    private static final String apiKey = "FH2urst1WL61F4tkPb70E3M77FUgwH23j1Fn3d8J6rp4I2y3Nt6x522WwQ09Go0Q";

    private final SharedPreferences mSettings;
    private final HydroStationCallback callback;

    public interface HydroStationCallback {
        Location getHydroLocation();
        void setHydroStationThread(Thread thread);
        void setHydroStationList(List<HydroStationModel> obj);
        void handleTaskState(int state);
        void notifyHydroException(String msg);
    }

    public interface RetrofitApi {
        @GET("operationInfo")
        Call<List<HydroStationModel>> getHydroStationData();
    }

    public StationHydroStnRunnable(Context context, HydroStationCallback callback) {
        this.callback = callback;
        this.mSettings = PreferenceManager.getDefaultSharedPreferences(context);
    }

    @Override
    public void run() {
        callback.setHydroStationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location loc = callback.getHydroLocation();
        int hydroRadius = Integer.parseInt(mSettings.getString("pref_hydro_srch_radius", "25000"));

        Call<List<HydroStationModel>> call = RetrofitClient.getIntance()
                        .getRetrofitApi().getHydroStationData();

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<HydroStationModel>> call,
                                   @NonNull Response<List<HydroStationModel>> response) {

                List<HydroStationModel> itemList = response.body();
                assert itemList != null;
                log.i("HydroStation list: %s", itemList.size());

                float[] results = new float[3];
                if (itemList.size() > 0) {
                    for (int i = itemList.size() - 1; i >= 0; i--) {
                        Location.distanceBetween(loc.getLatitude(), loc.getLongitude(),
                                itemList.get(i).latitude, itemList.get(i).longitude, results
                        );

                        int distance = (int) results[0];
                        if (distance > hydroRadius) itemList.remove(i);
                        else itemList.get(i).setDistance(distance);
                    }
                }

                callback.setHydroStationList(itemList);
                callback.handleTaskState(HYDRO_TASK_SUCCESS);
            }

            @Override
            public void onFailure(@NonNull Call<List<HydroStationModel>> call, @NonNull Throwable t) {
                callback.notifyHydroException(t.getMessage());
                callback.handleTaskState(HYDRO_TASK_FAIL);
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
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() { return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi; }
    }


    public static class HydroStationModel implements Parcelable {
        @Keep
        public HydroStationModel(){}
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
        @SerializedName("ntsl_pc")
        public int hydroPrice;
        @SerializedName("use_posbl_dotw")
        public String bizDayCode;
        @SerializedName("vhcle_knd_nm")
        public String vehicle;
        @SerializedName("chrstn_ty_nm")
        public String hydroStnType;
        @SerializedName("echrgeqp_ty_cd")
        public String dispenser;
        @SerializedName("spldmd_mn_mthd_nm")
        public String supplyType;

        @SerializedName("let")
        public double latitude;
        @SerializedName("lon")
        public double longitude;

        @SerializedName("usebhr_hr_mon") public String mondayOpen;
        @SerializedName("useehr_hr_mon") public String mondayClose;
        @SerializedName("usebhr_hr_tues") public String tuesdayOpen;
        @SerializedName("useehr_hr_tues") public String tuesdayClose;
        @SerializedName("usebhr_hr_sat") public String satOpen;
        @SerializedName("useehr_hr_sat") public String satClose;
        @SerializedName("usebhr_hr_sun") public String sunOpen;
        @SerializedName("useehr_hr_sun") public String sunClose;
        @SerializedName("usebhr_hr_hldy") public String holidayOpen;
        @SerializedName("useehr_hr_hldy") public String holidayClose;

        private int distance;
        public void setDistance(int distance) { this.distance = distance; }
        public int getDistance() { return distance; }

        private int operationCode;
        public void setOperationCode(int code) { this.operationCode = code; }
        public int getOperationCode() { return operationCode; }

        private int hydroPressure;
        public void setHydroPressure(int pressure) { this.hydroPressure = pressure; }
        public int getHydroPressure() { return hydroPressure; }

        private int chargeCapa;
        public void setChargeCapa(int capa) { this.chargeCapa = capa; }
        public int getChargeCapa() { return chargeCapa; }

        private int waitingVehicle;
        public void setWaitingVehicle(int vehicle) { this.waitingVehicle = vehicle; }
        public int getWaitingVehicle() { return waitingVehicle; }

        private int posState;
        public void setPosState(int pos) { this.posState = pos; }
        public int getPosState() { return posState; }

        
        public HydroStationModel(Parcel in) {
            hydroId = in.readString();
            hydroName = in.readString();
            hydroCall = in.readString();
            addrNew = in.readString();
            addrOld = in.readString();
            bizDayCode = in.readString();
            hydroStnType = in.readString();
            vehicle = in.readString();
            dispenser = in.readString();
            supplyType = in.readString();
            mondayOpen = in.readString(); mondayClose = in.readString();
            tuesdayOpen = in.readString(); tuesdayClose = in.readString();
            satOpen = in.readString(); satClose = in.readString();
            sunOpen = in.readString(); sunOpen = in.readString();
            holidayOpen = in.readString(); holidayClose = in.readString();
            hydroPrice = in.readInt();

            hydroPressure = in.readInt();
            chargeCapa = in.readInt();
            waitingVehicle = in.readInt();
            distance = in.readInt();
            posState = in.readInt();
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
            out.writeString(bizDayCode);
            out.writeString(hydroStnType);
            out.writeString(vehicle);
            out.writeString(dispenser);
            out.writeString(supplyType);

            out.writeString(mondayOpen); out.writeString(mondayClose);
            out.writeString(tuesdayOpen); out.writeString(tuesdayOpen);
            out.writeString(satOpen); out.writeString(satClose);
            out.writeString(sunOpen); out.writeString(sunClose);
            out.writeString(holidayOpen);out.writeString(holidayClose);
            out.writeInt(hydroPrice);

            out.writeInt(hydroPressure);out.writeInt(chargeCapa);out.writeInt(waitingVehicle);
            out.writeInt(getDistance());out.writeInt(posState);
        }
    }
}
