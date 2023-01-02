package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationEvTask.EV_TASK_FAIL;
import static com.silverback.carman.threads.StationEvTask.EV_TASK_SUCCESS;

import android.content.Context;
import android.location.Location;
import android.os.Process;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
//import com.tickaroo.tikxml.TikXml;
//import com.tickaroo.tikxml.retrofit.TikXmlConverterFactory;

import java.util.ArrayList;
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
    private static final String serviceKey = "Wd%2FkK0BbiWJlv1Rj9oR0Q7WA0aQ0UO3%2FY11uMkriK57e25" +
            "VBUaNk1hQxQWv0svLZln5raxjA%2BFuCXzqm8pWu%2FQ%3D%3D";

    //private FirebaseFirestore mDB;
    private final Context context;
    private final ElecStationCallback callback;
    private List<Item> itemList;

    // Interface
    public interface ElecStationCallback {
        void setEvStationTaskThread(Thread thread);
        void setEvStationList(List<Item> evList);
        Location getEvStationLocation();
        //String getSigunCode();

        StationAddrsRunnable.EvStationRequest getEvStationRequest();

        void handleTaskState(int state);
        void notifyEvStationError(Exception e);
    }

    public StationEvRunnable(Context context, ElecStationCallback callback) {
        this.context = context;
        this.callback = callback;
        itemList = new ArrayList<>();
    }

    @Override
    public void run() {
        callback.setEvStationTaskThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Location location = callback.getEvStationLocation();
        // Get the sido code based on the current location using reverse Geocoding to narrow the
        // querying scope.
        try {
            if(Thread.interrupted()) throw new InterruptedException();

            StationAddrsRunnable.EvStationRequest evRequest = callback.getEvStationRequest();
            String sigunCode = evRequest.getSigunCode();
            int maxNum = (evRequest.getMaxNumber() > 0)? evRequest.getMaxNumber() : 3000;
            int radius = (evRequest.getSearchRadius() > 0)?evRequest.getSearchRadius() : 1000;

            Call<EvStationModel> call = RetrofitClient.getIntance()
                    .getRetrofitApi()
                    .reqeustEvStation(serviceKey, 1, sigunCode, maxNum, 5,  "JSON");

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

                    // Exclude items which is out of the radius.
                    itemList.clear();
                    itemList = model.items.itemList;
                    log.i("Raw Items: %s, %s, %s", evRequest.sigunName, sigunCode, itemList.size());
                    log.i("request: %s, %s", maxNum, radius);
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

                        log.i("item list within the radius: %s", itemList.size());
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
        //@Headers({"Accept:application/json"})
        Call<EvStationModel> reqeustEvStation(
                @Query(value="serviceKey", encoded=true) String serviceKey,
                @Query(value="pageNo", encoded=true) int page,
                @Query(value="zscode", encoded=true) String sigunCode,
                @Query(value="numOfRows", encoded=true) int rows,
                @Query(value="period", encoded=true) int period, //charger state refresh rate
                //@Query(value="zcode", encoded=true) String sidoCode
                @Query(value="dataType") String dataType

        );
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(5000, TimeUnit.MILLISECONDS)
            .readTimeout(5000, TimeUnit.MILLISECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(endPoint)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    //.addCallAdapterFactory(RxJava2CallAdapterFactory.create())
                    //.addConverterFactory(TikXmlConverterFactory.create(new TikXml.Builder().exceptionOnUnreadXml(false).build()))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        // Bill-Pugh thread-safe Singleton instance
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
        public List<Item> itemList;
    }

    public static class Item {
        @SerializedName("statNm") public String statNm;
        @SerializedName("statId") public String statId;
        @SerializedName("chgerId") public String chgerId;
        @SerializedName("chgerType") public String chgerType;
        @SerializedName("addr") public String addr;
        @SerializedName("location") public String location;
        @SerializedName("lat") public double lat;
        @SerializedName("lng") public double lng;
        @SerializedName("useTime") public String useTime;
        //@SerializedName("busiId") public String busiId;
        //@SerializedName("bnm") public String bnm;
        @SerializedName("busiNm") public String busiNm;
        @SerializedName("busiCall") public String busiCall;
        @SerializedName("stat") public int stat;
        @SerializedName("statUpdDt") public String statUpdDt;
        //@SerializedName("lastTsdt") public String lastTsdt;
        //@SerializedName("lastTedt") public String lastTedt;
        @SerializedName("nowTsdt") public String nowTsdt;
        //@SerializedName("powerType") public String powerType;
        @SerializedName("output") public String output;
        @SerializedName("method") public String method;
        //@SerializedName("zcode") public String zcode;
        @SerializedName("parkingFree") public boolean parkingFree;
        @SerializedName("note") public String note;
        @SerializedName("limitYn") public boolean limitYn;
        @SerializedName("limitDetail") public String limitDetail;
        //@SerializedName("delYn") public boolean delYn;
        //@SerializedName("delDetail") public String delDetail;

        //@SerializedName("kind") public String kind;
        //@SerializedName("kindDetail") public String kindDetail;

        public String getChgrType() {return convChargerType(chgerType);}
        /*
        public String getStnType() { return convStationType(kind); }
        public String getStnTypeDetail() { return convStationTypeDetail(kindDetail); }
        */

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
    }


    // REFERENCE: XML DATA TYPE.
    /*
    @Xml(name="response")
    public static class EvStationModel {
        @Path("body/items")
        @Element
        List<Item> itemList;
    }
     */

    /*
    @Xml(name="response")
    public static class EvStationModel {
        @Element Header header;
        @Element Body body;
    }

    @Xml(name="header")
    static class Header {
        @PropertyElement String resultCode;
        @PropertyElement String resultMsg;
        @PropertyElement int totalCount;
        @PropertyElement int pageNo;
        @PropertyElement int numOfRows;
    }

    @Xml(name="body")
    static class Body {
        @Element(name="items")
        Items items;
    }
    */

    /*
    @Xml
    public static class Items {
        @Element(name="item")
        List<Item> itemList;
    }

    @Xml
    public static class Item { //implements Parcelable {
        @PropertyElement(name="statNm") public String statNm;
        @PropertyElement(name="statId") public String statId;
        @PropertyElement(name="chgerId") public String chgerId;
        @PropertyElement(name="chgerType") public String chgerType;
        @PropertyElement(name="addr") public String addr;
        @PropertyElement(name="location") public String location;
        @PropertyElement(name="lat") public double lat;
        @PropertyElement(name="lng") public double lng;
        @PropertyElement(name="useTime") public String useTime;
        @PropertyElement(name="busiId") public String busiId;
        @PropertyElement(name="bnm") public String bnm;
        @PropertyElement(name="busiNm") public String busiNm;
        @PropertyElement(name="busiCall") public String busiCall;
        @PropertyElement(name="stat") public int stat;
        @PropertyElement(name="statUpdDt") public String statUpdDt;
        @PropertyElement(name="lastTsdt") public String lastTsdt;
        @PropertyElement(name="lastTedt") public String lastTedt;
        @PropertyElement(name="nowTsdt") public String nowTsdt;
        @PropertyElement(name="powerType") public String powerType;
        @PropertyElement(name="output") public String output;
        @PropertyElement(name="method") public String method;
        @PropertyElement(name="zcode") public String zcode;
        @PropertyElement(name="parkingFree") public boolean parkingFree;
        @PropertyElement(name="note") public String note;
        @PropertyElement(name="limitYn") public boolean limitYn;
        @PropertyElement(name="limitDetail") public String limitDetail;
        @PropertyElement(name="delYn") public boolean delYn;
        @PropertyElement(name="delDetail") public String delDetail;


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
        */
        /*
        protected Item(Parcel in) {
            statId = in.readString();
            statNm = in.readString();
            addr = in.readString();
            bnm = in.readString();
            busiNm = in.readString();
            busiCall = in.readString();
            location = in.readString();
            distance = in.readInt();
            lat = in.readDouble();
            lng = in.readDouble();
            limitYn = in.readByte() != 0;
            limitDetail = in.readString();
        }

        public static final Creator<Item> CREATOR = new Creator<Item>() {
            @Override
            public Item createFromParcel(Parcel in) {
                return new Item(in);
            }

            @Override
            public Item[] newArray(int size) {
                return new Item[size];
            }
        };

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel parcel, int flags) {
            parcel.writeString(statId);
            parcel.writeString(statNm);
            parcel.writeString(addr);
            parcel.writeString(bnm);
            parcel.writeString(busiNm);
            parcel.writeString(busiCall);
            parcel.writeString(location);
            parcel.writeDouble(lat);
            parcel.writeDouble(lng);
            parcel.writeInt(distance);
            parcel.writeByte((byte)(limitYn?1:0));
            parcel.writeString(limitDetail);
        }

         */
    //}

    // Refactor required as of Android13(Tiramisu), which has added the listener for getting the
    // address done.
    /*
    private int getAddressfromLocation(double lat, double lng) {
        int sidoCode = -1;
        // Remove less than the third decimal place.
        //double lat = Math.round(latitude * 1000) / 1000.0;
        //double lng = Math.round(longitude * 1000) / 1000.0;
        //log.i("Geocoding: %s, %s, %s", lat, lng, sidoCode);

        try {
            List<Address> addressList = geocoder.getFromLocation(lat, lng, 1);
            //log.i("admin area: %s", addressList.get(0).getAdminArea());
            //String sido = addressList.get(0).getAdminArea();
            //sidoCode = convSidoCode(sido);
            //log.i("sido code: %s", sidoCode);

            for(Address addrs : addressList) {
                if(addrs != null) {
                    log.i("addrs: %s", addrs.getAdminArea());
                    String address = addrs.getAddressLine(0).substring(5);
                    String sido = address.substring(0, address.indexOf(" "));
                    sidoCode = convSidoCode(sido);
                    break;
                }
            }



        } catch(IOException e) { e.printStackTrace(); }

        return sidoCode;
    }

    private int convSidoCode(String sido) {
        switch(sido) {
            case "서울특별시": return 11; case "부산광역시": return 26; case "대구광역시": return 27;
            case "인천광역시": return 28; case "광주광역시": return 29; case "대전광역시": return 30;
            case "울산광역시": return 31; case "세종특별자치시": return 36; case "경기도": return 41;
            case "강원도": return 42; case "충청북도": return 43; case "충청남도": return 44;
            case "전라북도": return 45; case "전라남도": return 46; case "경상북도": return 47;
            case "경상남도": return 48; case "제주특별자치도": return 50;
            default: return -1;
        }
    }

     */

    private static String convChargerType(String code) {
        switch(code) {
            case "01" : return "DC차 데모";
            case "02" : return "AC 완속";
            case "03" : return "DC차데모+AC3상";
            case "04" : return "DC콤보";
            case "05" : return "DC차데모+DC콤보";
            case "06" : return "DC차데모+AC3상+DC콤보";
            case "07" : return "AC3상";
            default : return "N/A";
        }
    }

    /*
    private static String convStationType(String code) {
        switch(code) {
            case "A0" : return "공공시설";
            case "B0" : return "주차시설";
            case "C0" : return "휴게시설";
            case "D0" : return "관광시설";
            case "E0" : return "상업시설";
            case "F0" : return "차량정비시설";
            case "G0" : return "기타시설";
            case "H0" : return "공동주택시설";
            case "I0" : return "근린생활시설";
            case "J0" : return "교육문화시설";
        }
        return "정보없음";
    }

    private static String convStationTypeDetail(String code) {
        switch(code) {
            case "A001":return "관공서";case "A002":return "주민센터";case "A003":return "공공기관";
            case "A004":return "지자체시설";

            case "B001":return "공영주차장";case "B002":return "공원주차장";case "B003":return "환승주차장";
            case "B004":return "일반주차장";

            case "C001":return "고속도로 휴게소";case "C002":return "지방도로 휴게소";case "C003":return "쉼터";

            case "D001":return "공원";case "D002":return "전시관";case "D003":return "민속마을";
            case "D004": return "생태공원"; case "D005" : return "홍보관"; case "D006" : return "관광안내소";
            case "D007": return "관광지"; case "D008" : return "박물관"; case "D009" : return "유족지";

            case "E001": return "마트(쇼핑몰)"; case "E002": return "백화점"; case "E003" : return "숙박시설";
            case "E004": return "골프장"; case "E005" : return "카페"; case "E006" : return "음식점";
            case "E007": return "주유소"; case "E008" : return "영화관";

            case "F001": return "서비스센터"; case "F002" : return "정비소";

            case "G001": return "군부대"; case "G002" : return "야영장"; case "G003" : return "공중전화부스";
            case "G004": return "기타"; case "G005" : return "오피스텔"; case "G006" : return "단독주택";

            case "H001":return "아파트"; case "H002" : return "빌라"; case "H003" : return "사업장(사옥)";
            case "H004":return "기숙사"; case "H005" : return "연립주택";

            case "I001":return "병원"; case "I002" : return "종교시설"; case "I003" : return "보건소";
            case "I004": return "경찰서"; case "I005" : return "도서관"; case "I006" : return "복지관";
            case "I007": return "수련원"; case "I008" : return "금융기관";

            case "J001":return "학교";case "J002":return "교육원"; case "J003" : return "학원";
            case "J004":return "공연장";case "J005":return "관람장"; case "J006" : return "동식물원";
            case "J007":return "경기장";
        }

        return "정보없음" ;
    }

     */
}
