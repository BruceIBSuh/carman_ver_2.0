package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_SUCCESS;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Process;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.tickaroo.tikxml.TikXml;
import com.tickaroo.tikxml.retrofit.TikXmlConverterFactory;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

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
    private FirebaseFirestore firestore;
    private com.google.firebase.firestore.Query query;


    public interface StationAddrsCallback {
        Location getEvStationLocation();
        void setStationAddrsThread(Thread thread);
        //void setEnumEvSidoCode(EvSidoCode evSidoCode);
        void setEnumEvSigunCode(EvSigunCode evSigunCode);
        void handleTaskState(int state);
    }


    public StationAddrsRunnable(Context context, StationAddrsCallback callback) {
        this.callback = callback;
        geoCoder = new Geocoder(context, Locale.ENGLISH);
        firestore = FirebaseFirestore.getInstance();
    }

    @Override
    public void run() {
        callback.setStationAddrsThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location location = callback.getEvStationLocation();



        String coord = location.getLongitude() + "," + location.getLatitude();
        Call<NaverReverseGeocoderModel> call = RetrofitClient.getInstance()
                .getRetrofitApi()
                .getReverseAddrsData(/*"coordsToaddr",*/ coord, "json");

        call.enqueue(new Callback<NaverReverseGeocoderModel>() {
            @Override
            public void onResponse(@NonNull Call<NaverReverseGeocoderModel> call,
                                   @NonNull Response<NaverReverseGeocoderModel> response) {

                NaverReverseGeocoderModel model = response.body();
                assert model != null;

                List<Addrs> addressList = model.addrsList;
                Area area = addressList.get(0).area;
                final String sido = area.area_1.name;
                final String sigun = area.area_2.name;
                log.i("naver reverse geocoding address: %s, %s", sido, sigun);

                firestore.collection("ev_addrs").document().collection("sigun")
                        .whereEqualTo("sigun_name", sigun).get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            for(QueryDocumentSnapshot snapshot : queryDocumentSnapshots) {
                                int code = Objects.requireNonNull(snapshot.getLong("sigun_code")).intValue();
                                log.i("firestore code: %s", code);


                            }
                        });

                EvSigunCode code = EvSigunCode.valueOf(area.area_2.name);
                int sigunCode = code.getCode();
                log.i("ev sigun code: %s", sigunCode);
                callback.setEnumEvSigunCode(code);
                callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
            }

            @Override
            public void onFailure(@NonNull Call<NaverReverseGeocoderModel> call, Throwable t) {
                log.e("response failed: %s", t);
            }
        });


        EvSidoCode code = getAddressfromLocation(location.getLatitude(), location.getLongitude());
        if(code != null) {
            //callback.setEnumEvSidoCode(code);
            //callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
        } //else callback.handleTaskState(EV_ADDRS_TASK_FAIL);


    }

    public interface RetrofitApi {
        @GET("/map-reversegeocode/v2/gc")
        @Headers({
                "X-NCP-APIGW-API-KEY-ID:ortunjkmiq",
                "X-NCP-APIGW-API-KEY:R1FUEHHY2awXcKhjREaRvq9q4UrLWfmFWkOACYkL"
        })

        Call<NaverReverseGeocoderModel> getReverseAddrsData(
                //@Query(value="request") String request,
                @Query(value="coords") String coord,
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
        @SerializedName("results")
        public List<Addrs> addrsList;
    }

    public static class Addrs {
        @SerializedName("name")
        public String name;
        @SerializedName("region")
        public Area area;
    }

    // area0:korea area1:sido area2:sigun area3:dong area4:no defined
    public static class Area {
        @SerializedName("area1")
        public AreaInfo area_1;
        @SerializedName("area2")
        public AreaInfo area_2;
    }

    public static class AreaInfo {
        @SerializedName("name")
        public String name;
    }


    // Refactor required as of Android13(Tiramisu), which has added the listener for getting the
    // address done.
    private EvSidoCode getAddressfromLocation(double lat, double lng) {
        try {
            List<Address> addressList = geoCoder.getFromLocation(lat, lng, 2);//last param: max results
            for(Address addrs : addressList) {
                if(addrs.getAdminArea() != null) {
                    String sido = addrs.getAdminArea().replaceAll("[\\s\\-]", "");
                    log.i("sido from google: %s", sido);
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

    public enum EvSigunCode {
        종로구(11110), 중구(11140),  용산구(11170), 성동구(11200),광진구(11215),동대문구(11230), 중랑구(11260),
        성북구(11290), 강북구(11305), 도봉구(11320), 노원구(11350), 은평구(11380), 서대문구(11410), 마포구(11440),
        양천구(11470), 강서구(11500), 구로구(11530), 금천구(11545), 영등포구(11560), 동작구(11590), 관악구(11620),
        서초구(11650), 강남구(11680), 송파구(11710), 강동구(11740),

        부산시중구(26110), 서구(26140), 동구(26170), 영도구(26200), 부산진구(26230), 동래구(26260), 남구(26290),
        북구(26320), 해운대구(26350), 사하구(26380), 금정구(26410), 부산_강서구(26440), 연제구(26470), 수영구(26500),
        사상구(26530), 기장군(26710);

        private int sigunCode;
        EvSigunCode(int sigunCode) {
            this.sigunCode = sigunCode;
        }
        public int getCode() { return sigunCode; }
        /*

        중구27110
        동구27140
        서구27170
        남구27200
        북구27230
        수성구27260
        달서구27290
        달성군27710
        중구28110
        동구28140
        미추홀구28177
        연수구28185
        남동구28200
        부평구28237
        계양구28245
        서구28260
        강화군28710
        옹진군28720
        동구29110
        서구29140
        남구29155
        북구29170
        광산구29200
        동구30110
        중구30140
        서구30170
        유성구30200
        대덕구30230
        중구31110
        남구31140
        동구31170
        북구31200
        울주군31710
        세종특별자치시36110
        수원시41110
        성남시41130
        의정부시41150
        안양시41170
        부천시41190
        광명시41210
        평택시41220
        동두천시41250
        안산시41270
        고양시41280
        과천시41290
        구리시41310
        남양주시41360
        오산시41370
        시흥시41390
        군포시41410
        의왕시41430
        하남시41450
        용인시41460
        파주시41480
        이천시41500
        안성시41550
        김포시41570
        화성시41590
        광주시41610
        양주시41630
        포천시41650
        여주시41670
        연천군41800
        가평군41820
        양평군41830
        춘천시42110
        원주시42130
        강릉시42150
        동해시42170
        태백시42190
        속초시42210
        삼척시42230
        홍천군42720
        횡성군42730
        영월군42750
        평창군42760
        정선군42770
        철원군42780
        화천군42790
        양구군42800
        인제군42810
        고성군42820
        양양군42830
        청주시43110
        충주시43130
        제천시43150
        보은군43720
        옥천군43730
        영동군43740
        증평군43745
        진천군43750
        괴산군43760
        음성군43770
        단양군43800
        천안시44130
        공주시44150
        보령시44180
        아산시44200
        서산시44210
        논산시44230
        계룡시44250
        당진시44270
        금산군44710
        부여군44760
        서천군44770
        청양군44790
        홍성군44800
        예산군44810
        태안군44825
        전주시45110
        군산시45130
        익산시45140
        정읍시45180
        남원시45190
        김제시45210
        완주군45710
        진안군45720
        무주군45730
        장수군45740
        임실군45750
        순창군45770
        고창군45790
        부안군45800
        목포시46110
        여수시46130
        순천시46150
        나주시46170
        광양시46230
        담양군46710
        곡성군46720
        구례군46730
        고흥군46770
        보성군46780
        화순군46790
        장흥군46800
        강진군46810
        해남군46820
        영암군46830
        무안군46840
        함평군46860
        영광군46870
        장성군46880
        완도군46890
        진도군46900
        신안군46910
        포항시47110
        경주시47130
        김천시47150
        안동시47170
        구미시47190
        영주시47210
        영천시47230
        상주시47250
        문경시47280
        경산시47290
        군위군47720
        의성군47730
        청송군47750
        영양군47760
        영덕군47770
        청도군47820
        고령군47830
        성주군47840
        칠곡군47850
        예천군47900
        봉화군47920
        울진군47930
        울릉군47940
        창원시48120
        진주시48170
        통영시48220
        사천시48240
        김해시48250
        밀양시48270
        거제시48310
        양산시48330
        의령군48720
        함안군48730
        창녕군48740
        고성군48820
        남해군48840
        하동군48850
        산청군48860
        함양군48870
        거창군48880
        합천군48890
        제주시50110
        서귀포시50130
        */
    }





}
