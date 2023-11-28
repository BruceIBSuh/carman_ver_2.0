package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_TASK_FAIL;
import static com.silverback.carman.threads.StationEvTask.EV_TASK_SUCCESS;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.google.gson.annotations.SerializedName;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.Arrays;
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

public class StationEvRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvRunnable.class);

    private static final String endPoint = "http://apis.data.go.kr/B552584/EvCharger/";
    private static final String serviceKey =
            "Wd%2FkK0BbiWJlv1Rj9oR0Q7WA0aQ0UO3%2FY11uMkriK57e25" +
            "VBUaNk1hQxQWv0svLZln5raxjA%2BFuCXzqm8pWu%2FQ%3D%3D";


    private final Context context;
    private final SharedPreferences mSettings;
    private final ElecStationCallback callback;

    private List<EvChargerItem> itemList;
    private List<String> kindList;

    public interface ElecStationCallback {
        void setEvStationTaskThread(Thread thread);
        void setEvStationList(List<EvChargerItem> evList);
        Location getEvStationLocation();
        StationAddrsRunnable.EvStationRequest getEvStationRequest();

        void handleTaskState(int state);
        void notifyEvStationError(Exception e);
    }

    public StationEvRunnable(Context context, ElecStationCallback callback) {
        this.context = context;
        this.callback = callback;
        this.mSettings = PreferenceManager.getDefaultSharedPreferences(context);

        itemList = new ArrayList<>();
        kindList = new ArrayList<>();
    }

    @Override
    public void run() {
        callback.setEvStationTaskThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        String kind = mSettings.getString("pref_ev_station", "00");
        switch (kind) {
            case "01" -> kindList.add("H0");
            case "02" -> {
                String[] publicArea = {"A0", "J0", "D0"};
                kindList.addAll(Arrays.asList(publicArea));
            }
            case "03" -> {
                String[] commercial = {"E0", "F0", "I0"};
                kindList.addAll(Arrays.asList(commercial));
            }
            case "04" -> kindList.add("B0");
            case "05" -> kindList.add("C0");
            default -> throw(new IllegalArgumentException("no station located"));
        }

        Location location = callback.getEvStationLocation();
        try {
            if(Thread.interrupted()) throw new InterruptedException();

            StationAddrsRunnable.EvStationRequest evRequest = callback.getEvStationRequest();
            String sigunCode = evRequest.sigunCode;
            int maxNum = (evRequest.maxNumber > 0)? evRequest.maxNumber + 100 : 5000;
            int radius = Integer.parseInt(mSettings.getString("pref_ev_srch_radius", "1000"));

            Call<EvStationModel> call = RetrofitClient.getIntance()
                    .getRetrofitApi()
                    .reqeustEvStation(serviceKey, 1, sigunCode, maxNum, 5,  "JSON", kindList);

            call.enqueue(new Callback<EvStationModel>() {
                @Override
                public void onResponse(@NonNull Call<EvStationModel> call,
                                       @NonNull Response<EvStationModel> response) {
                    final EvStationModel model = response.body();
                    if(model == null) {
                        callback.notifyEvStationError(new Exception("response failed"));
                        Thread.currentThread().interrupt();
                        return;
                    }

                    itemList.clear();
                    itemList = model.items.itemList;
                    log.i("raw item list: %s", itemList.size());

                    float[] results = new float[3];
                    if(itemList.size() > 0) {
                        for (int i = itemList.size() - 1; i >= 0; i--) {
                            Location.distanceBetween (
                                    location.getLatitude(), location.getLongitude(),
                                    itemList.get(i).lat, itemList.get(i).lng, results
                            );

                            int distance = (int) results[0];
                            if (distance > radius) itemList.remove(i);
                            else itemList.get(i).setDistance(distance);
                        }

                        log.i("Filtered Items: %s, %s", radius, itemList.size());
                        callback.setEvStationList(itemList);
                        callback.handleTaskState(EV_TASK_SUCCESS);

                    } else {
                        String msg = context.getString(R.string.main_no_ev);
                        callback.notifyEvStationError(new Exception(msg));
                        Thread.currentThread().interrupt();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<EvStationModel> call, @NonNull Throwable t) {
                    callback.notifyEvStationError(new Exception(t));
                    callback.handleTaskState(EV_TASK_FAIL);
                    Thread.currentThread().interrupt();
                }
            });

        } catch (InterruptedException e) { e.printStackTrace(); }
    }

    private interface RetrofitApi {
        @GET("getChargerInfo")
        Call<EvStationModel> reqeustEvStation(
                @Query(value = "serviceKey", encoded = true) String serviceKey,
                @Query(value = "pageNo") int page,
                @Query(value = "zscode") String sigunCode,
                @Query(value = "numOfRows") int rows,
                @Query(value = "period") int period,
                @Query(value = "dataType") String dataType,
                //@Query(value = "kindDetail") List<String> kindDetail;
                //@Query(value = "kind") String kind);
                @Query(value = "kind") List<String> kind);

    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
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
        public static RetrofitClient getIntance() {return RetrofitClient.LazyHolder.sInstance;}

        public RetrofitApi getRetrofitApi() { return retrofitApi;}
    }

    public static class EvStationModel {
        @SerializedName("items")
        public Items items;
    }

    public static class Items {
        @SerializedName("item")
        public List<EvChargerItem> itemList;
    }

    public static class EvChargerItem implements Parcelable {
        @SerializedName("statNm") public String statNm;
        @SerializedName("statId") public String statId;
        @SerializedName("chgerId") public String chgerId;
        @SerializedName("chgerType") public String chgerType;
        @SerializedName("addr") public String addr;
        @SerializedName("location") public String location;
        @SerializedName("lat") public double lat;
        @SerializedName("lng") public double lng;
        @SerializedName("useTime") public String useTime;
        @Keep @SerializedName("busiId") public String busiId;
        @Keep @SerializedName("bnm") public String bnm;
        @SerializedName("busiNm") public String busiNm;
        @SerializedName("busiCall") public String busiCall;
        @SerializedName("stat") public int stat;
        @SerializedName("statUpdDt") public String statUpdDt;
        @SerializedName("nowTsdt") public String nowTsdt;
        @SerializedName("output") public String output;
        @SerializedName("method") public String method;
        @SerializedName("parkingFree") public boolean parkingFree;
        @SerializedName("note") public String note;
        @SerializedName("limitYn") public boolean limitYn;
        @SerializedName("limitDetail") public String limitDetail;
        @Keep @SerializedName("zcode") public String zcode;
        @Keep @SerializedName("powerType") public String powerType;
        @Keep @SerializedName("lastTsdt") public String lastTsdt;
        @Keep @SerializedName("lastTedt") public String lastTedt;

        @Keep @SerializedName("delYn") public boolean delYn;
        @Keep @SerializedName("delDetail") public String delDetail;
        @Keep @SerializedName("kind") public String kind;
        @Keep @SerializedName("kindDetail") public String kindDetail;


        @Keep public String getStnType() { return convStationType(kind); }
        @Keep public String getStnTypeDetail() { return convStationTypeDetail(kindDetail); }

        public String getChgrType() {return convChargerType(chgerType);}

        private int distance;
        public int getDistance() { return distance; }
        public void setDistance(int distance) { this.distance = distance; }

        private int cntCharger;
        public void setCntCharger(int cnt) { this.cntCharger = cnt;}
        public int getCntCharger() { return cntCharger; }

        private int cntCharging;
        public int getCntCharging() { return cntCharging; }
        public void setCntCharging(int cntCharging) { this.cntCharging = cntCharging;}

        private int cntOpen;
        public int getCntOpen() {return cntOpen;}
        public void setCntOpen(int cntOpen) {this.cntOpen = cntOpen;}

        public EvChargerItem(Parcel in) {
            statNm = in.readString();statId = in.readString();chgerId = in.readString();
            chgerType = in.readString();powerType = in.readString();
            zcode = in.readString(); addr = in.readString();kind = in.readString();kindDetail = in.readString();
            location = in.readString(); lat = in.readDouble(); lng = in.readDouble();
            busiId = in.readString(); bnm = in.readString(); busiNm = in.readString();busiCall = in.readString();
            useTime = in.readString();stat = in.readInt(); statUpdDt = in.readString(); nowTsdt = in.readString();
            output = in.readString(); method = in.readString(); parkingFree = in.readByte() != 0;
            note = in.readString(); limitYn = in.readByte() != 0; limitDetail = in.readString();
            lastTsdt = in.readString(); lastTedt = in.readString();
            delYn = in.readByte() != 0; delDetail = in.readString();
        }


        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(@NonNull Parcel out, int flags) {
            out.writeString(statNm); out.writeString(statId);out.writeString(chgerId);
            out.writeString(chgerType);out.writeString(powerType);
            out.writeString(zcode);out.writeString(addr);out.writeString(kind); out.writeString(kindDetail);
            out.writeString(location);out.writeDouble(lat); out.writeDouble(lng);
            out.writeString(busiId); out.writeString(bnm); out.writeString(busiNm);out.writeString(busiCall);
            out.writeString(useTime);out.writeInt(stat); out.writeString(statUpdDt); out.writeString(nowTsdt);
            out.writeString(output); out.writeString(method); out.writeByte((byte)(parkingFree?1:0));
            out.writeString(note); out.writeByte((byte)(limitYn?1:0)); out.writeString(limitDetail);
            out.writeString(lastTsdt); out.writeString(lastTedt);
            out.writeByte((byte)(delYn?1:0)); out.writeString(delDetail);


        }

        public static final Parcelable.Creator<EvChargerItem> CREATOR = new Parcelable.Creator<>() {
            @Override
            public EvChargerItem createFromParcel(Parcel in) {
                return new EvChargerItem(in);
            }

            @Override
            public EvChargerItem[] newArray(int size) {
                return new EvChargerItem[size];
            }
        };
    }

    private static String convChargerType(String code) {
        return switch (code) {
            case "01" -> "DC차 데모";
            case "02" -> "AC 완속";
            case "03" -> "DC차데모+AC3상";
            case "04" -> "DC콤보";
            case "05" -> "DC차데모+DC콤보";
            case "06" -> "DC차데모+AC3상+DC콤보";
            case "07" -> "AC3상";
            case "89" -> "H2";
            default -> "N/A";
        };
    }

    private static String convStationType(String code) {
        return switch (code) {
            case "A0" -> "공공시설";
            case "B0" -> "주차시설";
            case "C0" -> "휴게시설";
            case "D0" -> "관광시설";
            case "E0" -> "상업시설";
            case "F0" -> "차량정비시설";
            case "G0" -> "기타시설";
            case "H0" -> "공동주택시설";
            case "I0" -> "근린생활시설";
            case "J0" -> "교육문화시설";
            default -> "정보없음";
        };
    }

    private static String convStationTypeDetail(String code) {
        return switch (code) {
            case "A001" -> "관공서";
            case "A002" -> "주민센터";
            case "A003" -> "공공기관";
            case "A004" -> "지자체시설";
            case "B001" -> "공영주차장";
            case "B002" -> "공원주차장";
            case "B003" -> "환승주차장";
            case "B004" -> "일반주차장";
            case "C001" -> "고속도로 휴게소";
            case "C002" -> "지방도로 휴게소";
            case "C003" -> "쉼터";
            case "D001" -> "공원";
            case "D002" -> "전시관";
            case "D003" -> "민속마을";
            case "D004" -> "생태공원";
            case "D005" -> "홍보관";
            case "D006" -> "관광안내소";
            case "D007" -> "관광지";
            case "D008" -> "박물관";
            case "D009" -> "유족지";
            case "E001" -> "마트(쇼핑몰)";
            case "E002" -> "백화점";
            case "E003" -> "숙박시설";
            case "E004" -> "골프장";
            case "E005" -> "카페";
            case "E006" -> "음식점";
            case "E007" -> "주유소";
            case "E008" -> "영화관";
            case "F001" -> "서비스센터";
            case "F002" -> "정비소";
            case "G001" -> "군부대";
            case "G002" -> "야영장";
            case "G003" -> "공중전화부스";
            case "G004" -> "기타";
            case "G005" -> "오피스텔";
            case "G006" -> "단독주택";
            case "H001" -> "아파트";
            case "H002" -> "빌라";
            case "H003" -> "사업장(사옥)";
            case "H004" -> "기숙사";
            case "H005" -> "연립주택";
            case "I001" -> "병원";
            case "I002" -> "종교시설";
            case "I003" -> "보건소";
            case "I004" -> "경찰서";
            case "I005" -> "도서관";
            case "I006" -> "복지관";
            case "I007" -> "수련원";
            case "I008" -> "금융기관";
            case "J001" -> "학교";
            case "J002" -> "교육원";
            case "J003" -> "학원";
            case "J004" -> "공연장";
            case "J005" -> "관람장";
            case "J006" -> "동식물원";
            case "J007" -> "경기장";
            default -> "정보없음";
        };

    }
}
