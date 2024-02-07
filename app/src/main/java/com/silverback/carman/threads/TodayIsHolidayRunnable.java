package com.silverback.carman.threads;

import static com.silverback.carman.threads.TodayIsHolidayTask.HOLIDAY_TASK_FAIL;
import static com.silverback.carman.threads.TodayIsHolidayTask.HOLIDAY_TASK_SUCCESS;

import android.os.Process;

import androidx.annotation.NonNull;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.tickaroo.tikxml.TikXml;
import com.tickaroo.tikxml.annotation.Element;
import com.tickaroo.tikxml.annotation.PropertyElement;
import com.tickaroo.tikxml.annotation.Xml;
import com.tickaroo.tikxml.retrofit.TikXmlConverterFactory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class TodayIsHolidayRunnable implements Runnable {
    private static final LoggingHelper log = LoggingHelperFactory.create(TodayIsHolidayRunnable.class);

    private static final String baseUrl = "http://apis.data.go.kr/B090041/openapi/service/SpcdeInfoService/";
    private static final String apiKey = "Wd%2FkK0BbiWJlv1Rj9oR0Q7WA0aQ0UO3%2FY11uMkriK57e25VBUaNk1hQxQWv0svLZln5raxjA%2BFuCXzqm8pWu%2FQ%3D%3D";

    private final HolidayCallback callback;
    private final String year;
    private final String month;
    private final String today;

    public interface HolidayCallback {
        void setHolidayTaskThread(Thread thread);
        void notifyTodayIsHoliday(String holiday);
        void handleTaskState(int state);
    }

    public interface RetrofitApi {
        @GET("getRestDeInfo")
        Call<HolidayModel> getHolidayData(
                @Query("solYear") String year,
                @Query("solMonth") String month,
                @Query(value="ServiceKey", encoded=true) String apiKey,
                @Query("_type") String type,
                @Query("pageNo") int pageNo,
                @Query("numOfRows") int numOfRows
        );

    }

    public TodayIsHolidayRunnable(TodayIsHolidayRunnable.HolidayCallback callback) {
        this.callback = callback;
        Calendar cal = Calendar.getInstance();
        this.year = String.valueOf(cal.get(Calendar.YEAR));
        this.month = String.valueOf(cal.get(Calendar.MONTH) + 1);
        this.today = String.valueOf(cal.get(Calendar.DATE));
    }

    @Override
    public void run() {
        callback.setHolidayTaskThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        Call<HolidayModel> call = RetrofitClient.getIntance()
                .getRetrofitApi()
                .getHolidayData(year, month, apiKey, "xml", 1, 20);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<HolidayModel> call,
                                   @NonNull Response<HolidayModel> response) {
                if (response.isSuccessful() && response.body() != null) {
                    HolidayModel model = response.body();
                    log.i("HolidayModel: %s", model);

                    try {
                        List<Item> itemList = model.body.items.itemList;
                        log.i("Item List: %s", itemList.size());
                        outerloop:
                        for (Item item : itemList) {
                            if (today.equals(item.locDate.trim().substring(6, 8))) {
                                if (item.isHoliday.equals("Y")) {
                                    callback.notifyTodayIsHoliday(item.dateName);
                                    callback.handleTaskState(HOLIDAY_TASK_SUCCESS);
                                    break outerloop;
                                }
                            }
                        }
                    } catch(NullPointerException e) {
                        e.printStackTrace();
                        callback.handleTaskState(HOLIDAY_TASK_FAIL);
                    }

                }
            }

            @Override
            public void onFailure(@NonNull Call<HolidayModel> call, @NonNull Throwable t) {
                Thread.currentThread().interrupt();
                callback.handleTaskState(HOLIDAY_TASK_FAIL);
            }
        });
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            TikXml parser = new TikXml.Builder().exceptionOnUnreadXml(false).build();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(TikXmlConverterFactory.create(parser))
                    .build();
            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        private static class LazyHolder { static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() { return RetrofitClient.LazyHolder.sInstance;}
        public RetrofitApi getRetrofitApi() { return retrofitApi; }
    }

    @Xml(name="response")
    static class HolidayModel {
        @Element(name="header")
        public Header header;
        @Element(name="body")
        public Body body;
    }

    @Xml(name="header")
    static class Header {
        @PropertyElement(name="resultCode")
        public String resultCode;
        @PropertyElement(name="resultMsg")
        public String resultMsg;
    }

    @Xml(name="body")
    static class Body {
        @Element(name="items")
        public Items items;
        @PropertyElement(name="numOfRows")
        public int numOfRows;
        @PropertyElement(name="pageNo")
        public int pageIndex;
        @PropertyElement(name="totalCount")
        public int totalCount;
    }

    @Xml(name="items")
    static class Items {
        @Element(name = "item")
        public List<Item> itemList;
    }

    @Xml(name="item")
    static class Item {
        @PropertyElement(name="dateKind")
        public String dateKind;
        @PropertyElement(name="dateName")
        public String dateName;
        @PropertyElement(name="isHoliday")
        public String isHoliday;
        @PropertyElement(name="locdate")
        public String locDate;
        @PropertyElement(name="seq")
        public int seq;
    }
}
