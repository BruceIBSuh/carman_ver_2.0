package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_ADDRS_TASK_SUCCESS;

import android.location.Location;
import android.os.Process;
import android.text.TextUtils;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private String sigunCode;
    private int max;

    public interface StationAddrsCallback {
        Location getEvStationLocation();
        void setStationAddrsThread(Thread thread);
        void setEvRequest(EvStationRequest evRequest);
        void setEvParams(EvStationParams params);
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

                log.i("reverse geocode: %s, %s", sido, sigun);
                EvStationParams evParams = new EvStationParams();
                convDistrictCode(sido, sigun);
                if(!TextUtils.isEmpty(sigunCode)) {
                    evParams.setMaxCount(max);
                    evParams.setSigunCode(sigunCode);
                    callback.setEvParams(evParams);
                    callback.handleTaskState(EV_ADDRS_TASK_SUCCESS);
                }
                //queryDistrictCode(sido, sigun);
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

    public static class EvStationParams {
        int maxCount;
        String sigunCode;
        public EvStationParams() {}

        public int getMaxCount() {
            return maxCount;
        }

        public void setMaxCount(int maxCount) {
            this.maxCount = maxCount;
        }

        public String getSigunCode() {
            return sigunCode;
        }

        public void setSigunCode(String sigunCode) {
            this.sigunCode = sigunCode;
        }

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

    private void convDistrictCode(String sido, String sigun) {
        switch(sido) {
            case "강원특별자치도" -> {
                switch(sigun) {
                    case "강릉시" -> { max = 1000; sigunCode = "42150"; }
                    case "고성군" -> { max = 1000; sigunCode = "42820"; }
                    case "동해시" -> { max = 1000; sigunCode = "42170"; }
                    case "삼척시" -> {
                        log.i("Gangwon Samcheog");
                        max = 1000; sigunCode = "42230";
                    }
                    case "속초시" -> { max = 1000; sigunCode = "42210"; }
                    case "양구군" -> { max = 1000; sigunCode = "42800"; }
                    case "양양군" -> { max = 1000; sigunCode = "42830"; }
                    case "영월군" -> { max = 1000; sigunCode = "42750"; }
                    case "원주시" -> { max = 1000; sigunCode = "42130"; }
                    case "인제군" -> { max = 1000; sigunCode = "42810"; }
                    case "정선군" -> { max = 1000; sigunCode = "42770"; }
                    case "철원군" -> { max = 1000; sigunCode = "42780"; }
                    case "춘천시" -> { max = 1000; sigunCode = "42110"; }
                    case "태백시" -> { max = 1000; sigunCode = "42190"; }
                    case "평창군" -> { max = 1000; sigunCode = "42760"; }
                    case "홍천군" -> { max = 1000; sigunCode = "42720"; }
                    case "화천군" -> { max = 1000; sigunCode = "42790"; }
                    case "횡성군" -> { max = 1000; sigunCode = "42730"; }
                }
            }

            case "경기도" -> {
                switch(sigun) {
                    case "가평군" -> { max = 432; sigunCode = "41820"; }
                    case "고양시" -> { max = 5123; sigunCode = "41280"; }
                    case "과천시" -> { max = 332; sigunCode = "41290"; }
                    case "광명시" -> { max = 1077; sigunCode = "41210"; }
                    case "광주시" -> { max = 1397; sigunCode = "41610"; }
                    case "구리시" -> { max = 878; sigunCode = "41310"; }
                    case "군포시" -> { max = 992; sigunCode = "41410"; }
                    case "김포시" -> { max = 3187; sigunCode = "41570"; }
                    case "남양주시" -> { max = 4372; sigunCode = "41360"; }
                    case "동두천시" -> { max = 444; sigunCode = "41250"; }
                    case "부천시" -> { max = 2322; sigunCode = "41190"; }
                    case "성남시" -> { max = 5258; sigunCode = "41130"; }
                    case "수원시" -> { max = 5670; sigunCode = "41110"; }
                    case "시흥시" -> { max = 2769; sigunCode = "41390"; }
                    case "안산시" -> { max = 2141; sigunCode = "41270"; }
                    case "안성시" -> { max = 1054; sigunCode = "41550"; }
                    case "안양시" -> { max = 1917; sigunCode = "41170"; }
                    case "양주시" -> { max = 1625; sigunCode = "41630"; }
                    case "양평군" -> { max = 402; sigunCode = "41830"; }
                    case "여주시" -> { max = 541; sigunCode = "41670"; }
                    case "연천군" -> { max = 119; sigunCode = "41800"; }
                    case "오산시" -> { max = 1161; sigunCode = "41370"; }
                    case "용인시" -> { max = 7153; sigunCode = "41460"; }
                    case "의왕시" -> { max = 825; sigunCode = "41430"; }
                    case "의정부시" -> { max = 2213; sigunCode = "41150"; }
                    case "이천시" -> { max = 1128; sigunCode = "41500"; }
                    case "파주시" -> { max = 2513; sigunCode = "41480"; }
                    case "평택시" -> { max = 3705; sigunCode = "41220"; }
                    case "포천시" -> { max = 526; sigunCode = "41650"; }
                    case "하남시" -> { max = 1960; sigunCode = "41450"; }
                    case "화성시" -> { max = 5668; sigunCode = "41590"; }
                    default -> {}
                }

            }

            case "경상남도" -> {
                switch(sigun) {
                    case "거제시" -> { max = 1000; sigunCode = "48310"; }
                    case "거창군" -> { max = 1000; sigunCode = "48880"; }
                    case "고성군" -> { max = 1000; sigunCode = "48820"; }
                    case "김해시" -> { max = 1000; sigunCode = "48250"; }
                    case "남해군" -> { max = 1000; sigunCode = "48840"; }
                    case "밀양시" -> { max = 1000; sigunCode = "48270"; }
                    case "사천시" -> { max = 1000; sigunCode = "48240"; }
                    case "산청군" -> { max = 1000; sigunCode = "48860"; }
                    case "양산시" -> { max = 1000; sigunCode = "48330"; }
                    case "의령군" -> { max = 1000; sigunCode = "48720"; }
                    case "진주시" -> { max = 1000; sigunCode = "48170"; }
                    case "창녕군" -> { max = 1000; sigunCode = "48740"; }
                    case "창원시" -> { max = 1000; sigunCode = "48120"; }
                    case "통영시" -> { max = 1000; sigunCode = "48220"; }
                    case "하동군" -> { max = 1000; sigunCode = "48850"; }
                    case "함안군" -> { max = 1000; sigunCode = "48730"; }
                    case "함양군" -> { max = 1000; sigunCode = "48870"; }
                    case "합천군" -> { max = 1000; sigunCode = "48890"; }
                }
            }

            case "경상북도" -> {
                switch(sigun) {
                    case "경주시" -> { max = 1000; sigunCode = "47130"; }
                    case "고령군" -> { max = 1000; sigunCode = "47830"; }
                    case "구미시" -> { max = 1000; sigunCode = "47190"; }
                    case "군위군" -> { max = 1000; sigunCode = "47720"; }
                    case "김천시" -> { max = 1000; sigunCode = "47150"; }
                    case "문경시" -> { max = 1000; sigunCode = "47280"; }
                    case "봉화군" -> { max = 1000; sigunCode = "47920"; }
                    case "상주시" -> { max = 1000; sigunCode = "47250"; }
                    case "성주군" -> { max = 1000; sigunCode = "47840"; }
                    case "안동시" -> { max = 1000; sigunCode = "47170"; }
                    case "영덕군" -> { max = 1000; sigunCode = "47770"; }
                    case "영양군" -> { max = 1000; sigunCode = "47760"; }
                    case "영주시" -> { max = 1000; sigunCode = "47210"; }
                    case "영천시" -> { max = 1000; sigunCode = "47230"; }
                    case "예천군" -> { max = 1000; sigunCode = "47900"; }
                    case "울릉군" -> { max = 1000; sigunCode = "47940"; }
                    case "울진군" -> { max = 1000; sigunCode = "47930"; }
                    case "의성군" -> { max = 1000; sigunCode = "47730"; }
                    case "청도군" -> { max = 1000; sigunCode = "47820"; }
                    case "청송군" -> { max = 1000; sigunCode = "47750"; }
                    case "칠곡군" -> { max = 1000; sigunCode = "47850"; }
                    case "포항시" -> { max = 1000; sigunCode = "47110"; }
                }
            }

            case "광주광역시" -> {
                switch(sigun) {
                    case "광산구" -> { max = 1000; sigunCode = "29200"; }
                    case "남구" -> { max = 1000; sigunCode = "29155"; }
                    case "동구" -> { max = 1000; sigunCode = "29110"; }
                    case "북구" -> { max = 1000; sigunCode = "29170"; }
                    case "서구" -> { max = 1000; sigunCode = "29140"; }
                }
            }

            case "대구광역시" -> {
                switch(sigun) {
                    case "남구" -> { max = 1000; sigunCode = "27200"; }
                    case "달서구" -> { max = 1000; sigunCode = "27290"; }
                    case "달성군" -> { max = 1000; sigunCode = "27710"; }
                    case "동구" -> { max = 1000; sigunCode = "27140"; }
                    case "북구" -> { max = 1000; sigunCode = "27230"; }
                    case "서구" -> { max = 1000; sigunCode = "27170"; }
                    case "수성구" -> { max = 1000; sigunCode = "27260"; }
                    case "중구" -> { max = 1000; sigunCode = "27110"; }
                }
            }

            case "대전광역시" -> {
                switch(sigun) {
                    case "대덕구" -> { max = 1000; sigunCode = "30230"; }
                    case "동구" -> { max = 1000; sigunCode = "30110"; }
                    case "서구" -> { max = 1000; sigunCode = "30170"; }
                    case "유성구" -> { max = 1000; sigunCode = "30200"; }
                    case "중구" -> { max = 1000; sigunCode = "30140"; }
                }
            }

            case "부산광역시" -> {
                switch(sigun) {
                    case "강서구" -> { max = 1000; sigunCode = "26440"; }
                    case "금정구" -> { max = 1000; sigunCode = "26410"; }
                    case "기장군" -> { max = 1000; sigunCode = "26710"; }
                    case "남구" -> { max = 1000; sigunCode = "26290"; }
                    case "동구" -> { max = 1000; sigunCode = "26170"; }
                    case "동래구" -> { max = 1000; sigunCode = "26260"; }
                    case "부산진구" -> { max = 1000; sigunCode = "26230"; }
                    case "북구" -> { max = 1000; sigunCode = "26320"; }
                    case "사상구" -> { max = 1000; sigunCode = "26530"; }
                    case "사하구" -> { max = 1000; sigunCode = "26380"; }
                    case "서구" -> { max = 1000; sigunCode = "26140"; }
                    case "수영구" -> { max = 1000; sigunCode = "26500"; }
                    case "연제구" -> { max = 1000; sigunCode = "26470"; }
                    case "영도구" -> { max = 1000; sigunCode = "26200"; }
                    case "중구" -> { max = 1000; sigunCode = "26110"; }
                    case "해운대구" -> { max = 1000; sigunCode = "26350"; }
                }
            }

            case "서울특별시" -> {
                switch(sigun) {
                    case "강남구" -> { max = 3557; sigunCode = "11680"; }
                    case "강동구" -> { max = 1679; sigunCode = "11740"; }
                    case "강북구" -> { max = 822; sigunCode = "11305"; }
                    case "강서구" -> { max = 2583; sigunCode = "11500"; }
                    case "관악구" -> { max = 933; sigunCode = "11620"; }
                    case "광진구" -> { max = 812; sigunCode = "11215"; }
                    case "구로구" -> { max = 2161; sigunCode = "11530"; }
                    case "금천구" -> { max = 1375; sigunCode = "11545"; }
                    case "노원구" -> { max = 2011; sigunCode = "11350"; }
                    case "도봉구" -> { max = 1036; sigunCode = "11320"; }
                    case "동대문구" -> { max = 1258; sigunCode = "11230"; }
                    case "동작구" -> { max = 1498; sigunCode = "11590"; }
                    case "마포구" -> { max = 2217; sigunCode = "11440"; }
                    case "서대문구" -> { max = 1221; sigunCode = "11410"; }
                    case "서초구" -> { max = 2952; sigunCode = "11650"; }
                    case "성동구" -> { max = 2449; sigunCode = "11200"; }
                    case "성북구" -> { max = 2261; sigunCode = "11290"; }
                    case "송파구" -> { max = 3159; sigunCode = "11710"; }
                    case "양천구" -> { max = 1344; sigunCode = "11470"; }
                    case "영등포구" -> { max = 1907; sigunCode = "11560"; }
                    case "용산구" -> { max = 1447; sigunCode = "11170"; }
                    case "은평구" -> { max = 1951; sigunCode = "11380"; }
                    case "종로구" -> { max = 910; sigunCode = "11110"; }
                    case "중구" -> { max = 1308; sigunCode = "11140"; }
                    case "중랑구" -> { max = 1735; sigunCode = "11260"; }
                }
            }

            case "세종특별자치시" -> { max = 1000; sigunCode = "36110"; }

            case "울산광역시" -> {
                switch(sigun) {
                    case "남구" -> { max = 1000; sigunCode = "31140"; }
                    case "동구" -> { max = 1000; sigunCode = "31170"; }
                    case "북구" -> { max = 1000; sigunCode = "31200"; }
                    case "울주군" -> { max = 1000; sigunCode = "31710"; }
                    case "중구" -> { max = 1000; sigunCode = "31110"; }
                }
            }

            case "인천광역시" -> {
                switch(sigun) {
                    case "계양구" -> { max = 1000; sigunCode = "28245"; }
                    case "남동구" -> { max = 1000; sigunCode = "28200"; }
                    case "동구" -> { max = 1000; sigunCode = "28140"; }
                    case "미추홀구" -> { max = 1000; sigunCode = "28177"; }
                    case "부평구" -> { max = 1000; sigunCode = "28237"; }
                    case "서구" -> { max = 1000; sigunCode = "28260"; }
                    case "연수구" -> { max = 1000; sigunCode = "28185"; }
                    case "중구" -> { max = 1000; sigunCode = "28110"; }
                }
            }

            case "전라남도" -> {
                switch(sigun) {
                    case "강진군" -> { max = 1000; sigunCode = "46810"; }
                    case "고흥군" -> { max = 1000; sigunCode = "46770"; }
                    case "곡성군" -> { max = 1000; sigunCode = "46720"; }
                    case "광양시" -> { max = 1000; sigunCode = "46230"; }
                    case "구례군" -> { max = 1000; sigunCode = "46730"; }
                    case "나주시" -> { max = 1000; sigunCode = "46170"; }
                    case "담양군" -> { max = 1000; sigunCode = "46710"; }
                    case "목포시" -> { max = 1000; sigunCode = "46110"; }
                    case "무안군" -> { max = 1000; sigunCode = "46840"; }
                    case "보성군" -> { max = 1000; sigunCode = "46780"; }
                    case "순천시" -> { max = 1000; sigunCode = "46150"; }
                    case "신안군" -> { max = 1000; sigunCode = "46910"; }
                    case "여수시" -> { max = 1000; sigunCode = "46130"; }
                    case "영광군" -> { max = 1000; sigunCode = "46870"; }
                    case "영암군" -> { max = 1000; sigunCode = "46830"; }
                    case "완도군" -> { max = 1000; sigunCode = "46890"; }
                    case "장성군" -> { max = 1000; sigunCode = "46880"; }
                    case "장흥군" -> { max = 1000; sigunCode = "46800"; }
                    case "진도군" -> { max = 1000; sigunCode = "46900"; }
                    case "함평군" -> { max = 1000; sigunCode = "46860"; }
                    case "해남군" -> { max = 1000; sigunCode = "46870"; }
                    case "화순군" -> { max = 1000; sigunCode = "46790"; }

                }
            }

            case "전라북도" -> {
                switch(sigun) {
                    case "고창군" -> { max = 1000; sigunCode = "45790"; }
                    case "군산시" -> { max = 1000; sigunCode = "45130"; }
                    case "김제시" -> { max = 1000; sigunCode = "45210"; }
                    case "남원시" -> { max = 1000; sigunCode = "45190"; }
                    case "무주군" -> { max = 1000; sigunCode = "45730"; }
                    case "부안군" -> { max = 1000; sigunCode = "45800"; }
                    case "순창군" -> { max = 1000; sigunCode = "45770"; }
                    case "완주군" -> { max = 1000; sigunCode = "45710"; }
                    case "익산시" -> { max = 1000; sigunCode = "45140"; }
                    case "임실군" -> { max = 1000; sigunCode = "45750"; }
                    case "장수군" -> { max = 1000; sigunCode = "45740"; }
                    case "전주시" -> { max = 1000; sigunCode = "45110"; }
                    case "정읍시" -> { max = 1000; sigunCode = "45180"; }
                    case "진안군" -> { max = 1000; sigunCode = "45720"; }
                }
            }

            case "제주특별자치도" -> {
                switch(sigun) {
                    case "서귀포시" -> { max = 1000; sigunCode = "50130"; }
                    case "제주시" -> { max = 1200; sigunCode = "50110"; }
                }
            }

            case "충청남도" -> {
                switch(sigun) {
                    case "계룡시" -> { max = 1000; sigunCode = "44250"; }
                    case "공주시" -> { max = 1000; sigunCode = "44150"; }
                    case "금산군" -> { max = 1000; sigunCode = "44710"; }
                    case "논산시" -> { max = 1000; sigunCode = "44230"; }
                    case "당진시" -> { max = 1000; sigunCode = "44270"; }
                    case "보령시" -> { max = 1000; sigunCode = "44180"; }
                    case "부여군" -> { max = 1000; sigunCode = "44760"; }
                    case "서산시" -> { max = 1000; sigunCode = "44210"; }
                    case "서천군" -> { max = 1000; sigunCode = "44770"; }
                    case "아산시" -> { max = 1000; sigunCode = "44200"; }
                    case "예산군" -> { max = 1000; sigunCode = "44810"; }
                    case "천안시" -> { max = 1000; sigunCode = "44130"; }
                    case "청양군" -> { max = 1000; sigunCode = "44790"; }
                    case "태안군" -> { max = 1000; sigunCode = "44825"; }
                    case "홍성군" -> { max = 1000; sigunCode = "44800"; }
                }
            }

            case "충청북도" -> {
                switch(sigun) {
                    case "괴산군" -> { max = 1000; sigunCode = "43760"; }
                    case "단양군" -> { max = 1000; sigunCode = "43800"; }
                    case "보은군" -> { max = 1000; sigunCode = "43720"; }
                    case "영동군" -> { max = 1000; sigunCode = "43740"; }
                    case "옥천군" -> { max = 1000; sigunCode = "43730"; }
                    case "음성군" -> { max = 1000; sigunCode = "43770"; }
                    case "제천시" -> { max = 1000; sigunCode = "43150"; }
                    case "증평군" -> { max = 1000; sigunCode = "43745"; }
                    case "진천군" -> { max = 1000; sigunCode = "43750"; }
                    case "청주시" -> { max = 1000; sigunCode = "43110"; }
                    case "충주시" -> { max = 1000; sigunCode = "43130"; }
                }
            }

            default -> {}

        }
    }
}
