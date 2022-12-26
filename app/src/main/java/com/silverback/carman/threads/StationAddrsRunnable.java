package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_FAIL;
import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_SUCCESS;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Process;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.tickaroo.tikxml.TikXml;
import com.tickaroo.tikxml.retrofit.TikXmlConverterFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;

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
    private final String clientId = "ortunjkmiq";
    private final String clientSecret = "R1FUEHHY2awXcKhjREaRvq9q4UrLWfmFWkOACYkL";

    private final Geocoder geoCoder;
    private final StationAddrsCallback callback;


    public interface StationAddrsCallback {
        Location getEvStationLocation();
        void setStationAddrsThread(Thread thread);
        void setEnumEvSidoCode(EvSidoCode evSidoCode);
        void handleTaskState(int state);
    }


    public StationAddrsRunnable(Context context, StationAddrsCallback callback) {
        this.callback = callback;
        geoCoder = new Geocoder(context, Locale.ENGLISH);
    }

    @Override
    public void run() {
        callback.setStationAddrsThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location location = callback.getEvStationLocation();

        requestReverseGeocode(location);


        String coord = location.getLongitude() + "," + location.getLatitude();
        log.i("coord: %s", coord);
        Call<NaverReverseGeocoderModel> call = RetrofitClient.getInstance()
                .getRetrofitApi()
                .getReverseAddrsInfo("coordsToaddr" , coord, "json");

        call.enqueue(new Callback<NaverReverseGeocoderModel>() {
            @Override
            public void onResponse(@NonNull Call<NaverReverseGeocoderModel> call,
                                   @NonNull Response<NaverReverseGeocoderModel> response) {

                NaverReverseGeocoderModel model = response.body();
                log.i("NaverReverseGeocoderModel: %s", model.toString());
            }

            @Override
            public void onFailure(@NonNull Call<NaverReverseGeocoderModel> call, Throwable t) {
                log.e("response failed: %s", t);
            }
        });


        EvSidoCode code = getAddressfromLocation(location.getLatitude(), location.getLongitude());
        log.i("sido code: %s", code);
        if(code != null) {
            callback.setEnumEvSidoCode(code);
            callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
        } //else callback.handleTaskState(EV_ADDRS_TASK_FAIL);
    }

    public interface RetrofitApi {
        @GET("/map-reversegeocode/v2/gc")
        @Headers({
                "X-NCP-APIGW-API-KEY-ID:ortunjkmiq",
                "X-NCP-APIGW-API-KEY:R1FUEHHY2awXcKhjREaRvq9q4UrLWfmFWkOACYkL"
        })

        Call<NaverReverseGeocoderModel> getReverseAddrsInfo (
                @Query(value="request") String request,
                @Query(value="coords") String coords,
                @Query(value="output") String output
        );
    }

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(endPoint)
                    //.client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    //.addCallAdapterFactory(RxJava2CallAdapterFactory.create())
                    .addConverterFactory(TikXmlConverterFactory.create(new TikXml.Builder().exceptionOnUnreadXml(false).build()))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        // Bill-Pugh Singleton instance
        private static class LazyHolder {
            private static final RetrofitClient sInstance = new RetrofitClient();
        }
        public static RetrofitClient getInstance() {
            return RetrofitClient.LazyHolder.sInstance;
        }

        public RetrofitApi getRetrofitApi() {
            return retrofitApi;
        }
    }


    public static class NaverReverseGeocoderModel {

    }

    // Refactor required as of Android13(Tiramisu), which has added the listener for getting the
    // address done.
    private EvSidoCode getAddressfromLocation(double lat, double lng) {
        try {
            List<Address> addressList = geoCoder.getFromLocation(lat, lng, 2);//last param: max results
            for(Address addrs : addressList) {
                if(addrs.getAdminArea() != null) {
                    String sido = addrs.getAdminArea().replaceAll("[\\s\\-]", "");
                    //String sigun = addrs.getFeatureName().replaceAll("[\\s\\-]", "");
                    return EvSidoCode.valueOf(sido);
                }
            }

        } catch(NullPointerException | IOException e) {
            e.printStackTrace();
        }

        return null;
    }

    public enum EvSidoCode {
        Seoul(11, 23059), Busan(26, 6467), Daegu(27, 1984), Incheon(28, 5358), Gwangju(29, 3860),
        Daejeon(30, 3321), Ulsan(31, 1984), Sejong(36, 5519), Gyeonggido(41, 31202), Gangwondo(42, 4015),
        Chungcheongbukdo(43, 3937), Chungcheongnamdo(44, 5519), Gyeongsangbukdo(47, 7155), Gyeongsangnamdo(48, 6862),
        Jeollabukdo(45, 4261), Jeollanamdo(46, 4139), Jejudo(50, 5249);

        private final int code;
        private final int number;
        EvSidoCode(int code, int number) {
            this.code = code;
            this.number = number;
        }

        public int getCode() { return code; }
        public int getEvNumber() { return number; }

    }

    public void requestReverseGeocode(Location location) {
        try {
            BufferedReader bufferedReader;
            StringBuilder sb = new StringBuilder();
            String coord = location.getLongitude() + "," + location.getLatitude();
            String query = "https://naveropenapi.apigw.ntruss.com/map-reversegeocode/v2/gc?" +
                    "request=coordsToaddr&coords=" + coord + "&sourcecrs=epsg:4326&output=json" +
                    "orders=roadaddr&output=xml";
            URL url = new URL(query);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            if(conn != null) {
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("X-NCP-APIGW-API-KEY-ID", "ortunjkmiq");
                conn.setRequestProperty("X-NCP-APIGW-API-KEY", "R1FUEHHY2awXcKhjREaRvq9q4UrLWfmFWkOACYkL");
                conn.setDoInput(true);

                int responseCode = conn.getResponseCode();
                if(responseCode == 200) {
                    bufferedReader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                } else {
                    bufferedReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                }

                String line;
                while ((line = bufferedReader.readLine()) != null) {
                    sb.append(line).append("\n");
                }

                Gson gson = new Gson();
                Address address = gson.fromJson(String.valueOf(sb), Address.class);
                log.i("Address: %s", address.toString());
            }
        } catch(Exception e) { e.printStackTrace(); };
    }




}
