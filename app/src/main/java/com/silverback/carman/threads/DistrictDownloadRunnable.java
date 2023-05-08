package com.silverback.carman.threads;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import androidx.annotation.NonNull;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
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

/*
 * This class is to get the Sigun codes based on the Sido code defined in the string-array from the
 * Opinet. Once downloading the Sigun codes completes, it will be saved in the internal storage.
 */
public class DistrictDownloadRunnable implements Runnable {

    // Logging
    private final LoggingHelper log = LoggingHelperFactory.create(DistrictDownloadRunnable.class);
    static final int TASK_COMPLETE = 1;
    static final int TASK_FAIL = -1;

    final String opinetKey = "F186170711";
    // Constants. API 29 and higher requires http to be https.
    private static final String BASE_URL = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ? "https://www.opinet.co.kr/api/"
            : "http://www.opinet.co.kr/api/";

    // Objects
    private final Context context;
    private final OpinetDistCodeMethods mTask;
    private int index;

    // Interface
    public interface OpinetDistCodeMethods {
        void setDistCodeDownloadThread(Thread currentThread);
        void hasDistCodeSaved(boolean b);
        void handleDistCodeTask(int state);
    }

    // Retrofit API.
    public interface RetrofitApi {
        @GET("areaCode.do")
        Call<AreaCodeModel> getAreaCodeModel (
                @Query("code") String code,
                @Query("area") String area,
                @Query("out") String out
        );
    }

    // Constructor
    DistrictDownloadRunnable(Context context, OpinetDistCodeMethods task) {
        this.context = context;
        mTask = task;
    }

    @Override
    public void run() {
        mTask.setDistCodeDownloadThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        final String[] arrSido = context.getResources().getStringArray(R.array.sido_code);
        List<Area> areaList = new ArrayList<>();
        index = 0;

        for(String sidocode : arrSido) {
            Call<AreaCodeModel> call = RetrofitClient.getIntance()
                    .getRetrofitApi()
                    .getAreaCodeModel(opinetKey, sidocode, "json");

            call.enqueue(new Callback<AreaCodeModel>() {
                @Override
                public void onResponse(@NonNull Call<AreaCodeModel> call,
                                       @NonNull Response<AreaCodeModel> response) {
                   AreaCodeModel model = response.body();
                   assert model != null;
                   areaList.addAll(model.result.areaList);
                   /*
                   if(index == arrSido.length - 1) {
                       boolean isSaved = saveDistCode(areaList);
                       mTask.hasDistCodeSaved(isSaved);
                       mTask.handleDistCodeTask(TASK_COMPLETE);
                   }
                   index++;

                    */
                }

                @Override
                public void onFailure(@NonNull Call<AreaCodeModel> call, @NonNull Throwable t) {
                    t.printStackTrace();
                    mTask.handleDistCodeTask(TASK_FAIL);
                    Thread.currentThread().interrupt();
                }
            });
        }

        if(areaList.size() > 0) {
            boolean isSaved = saveDistCode(areaList);
            mTask.hasDistCodeSaved(isSaved);
            mTask.handleDistCodeTask(TASK_COMPLETE);
        } else {
            mTask.hasDistCodeSaved(false);
            mTask.handleDistCodeTask(TASK_FAIL);
        }
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder().setLenient().create(); //make it less strict
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }
        // Bill-Pugh Singleton instance
        private static class LazyHolder { private static final RetrofitClient sInstance = new RetrofitClient();}
        public static RetrofitClient getIntance() {
            return RetrofitClient.LazyHolder.sInstance;
        }
        public RetrofitApi getRetrofitApi() {
            return retrofitApi;
        }
    }

    private static class AreaCodeModel {
        @SerializedName("RESULT")
        public Result result;
    }

    private static class Result implements Serializable {
        @SerializedName("OIL")
        public List<Area> areaList;
    }

    public static class Area implements Serializable {
        @SerializedName("AREA_CD")
        public String areaCd;
        @SerializedName("AREA_NM")
        public String areaName;

        public String getAreaCd() {
            return areaCd;
        }
        public String getAreaName() {
            return areaName;
        }
    }
    // Method to save the district code downloaded from the Opinet in the internal storage
    private boolean saveDistCode(List<Area> list) {
        File file = new File(context.getFilesDir(), Constants.FILE_DISTRICT_CODE);
        try(FileOutputStream fos = new FileOutputStream(file);
            ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(list);
            return true;

        } catch (IOException e) { e.printStackTrace();}

        return false;
    }

}
