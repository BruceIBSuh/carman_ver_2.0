package com.silverback.carman.threads;

import static com.silverback.carman.threads.TodayIsHolidayTask.HOLIDAY_TASK_FAIL;
import static com.silverback.carman.threads.TodayIsHolidayTask.HOLIDAY_TASK_SUCCESS;

import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import java.util.Calendar;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import okhttp3.Headers;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public class TodayIsHolidayRunnable implements Runnable {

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

    private interface RetrofitApi {
        @GET("getHoliDeInfo")
        Call<HolidayModel> getHolidayData(
                @Query("solYear") String year,
                @Query("solMonth") String month,
                @Query(value="ServiceKey", encoded=true) String apiKey,
                @Query("_type") String type,
                //@Query("pageNo") int pageNo,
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
                //.getHolidayData(year, month, apiKey, "json", 1, 20);
                .getHolidayData(year, month, apiKey, "json", 20);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<HolidayModel> call,
                                   @NonNull Response<HolidayModel> response) {
                if (response.isSuccessful()) {
                    final HolidayModel model = response.body();
                    if(model == null) {
                        Thread.currentThread().interrupt();
                        callback.handleTaskState(HOLIDAY_TASK_FAIL);
                        return;
                    }

                    Log.d("total count:", model.totalCount + "," + model.numOfRows);

                    try {
                        return;
                        /*
                        for (Item item : itemList) {
                            if (today.equals(item.locDate.trim().substring(6, 8))) {
                                if (item.isHoliday.equals("Y")) {
                                    callback.notifyTodayIsHoliday(item.dateName);
                                    callback.handleTaskState(HOLIDAY_TASK_SUCCESS);
                                    break;
                                }
                            }
                        }

                         */

                    } catch(NullPointerException e) {
                        Log.d("NullPointerException:", Objects.requireNonNull(e.getMessage()));
                        StackTraceElement[] elements = e.getStackTrace();
                        for(StackTraceElement element : elements) {
                            Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                        }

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

    static class HolidayModel {
        @SerializedName("items")
        Items items;
        @SerializedName("numOfRows")
        int numOfRows;
        @SerializedName("pageNo")
        int pageNo;
        @SerializedName("totalCount")
        int totalCount;
    }

    static class Items {
        @SerializedName("item")
        public List<Item> itemList;
    }

    static class Item {
        @SerializedName("dateName")
        public String dateName;
        @SerializedName("isHoliday")
        public String isHoliday;
        @SerializedName("locdate")
        public String locDate;
    }
}
