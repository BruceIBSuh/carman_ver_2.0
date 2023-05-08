package com.silverback.carman.threads;

import static com.silverback.carman.threads.GasPriceTask.TASK_COMPLETE;
import static com.silverback.carman.threads.GasPriceTask.TASK_FAIL;

import android.content.Context;
import android.os.Process;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.Opinet;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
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
import retrofit2.http.Query;

/*
 * This Runnable class is to retrieve the price data from the Opinet server and save the district
 * price data in the cache directory and the station data in the internal file directory.
 */
public class GasPriceRunnable implements Runnable {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(GasPriceRunnable.class);

    private static final String API_KEY = "F186170711";
    // API 29 and higher requires http to be https.
    private static final String BASE_URL = "https://www.opinet.co.kr/api/";


    static final int AVG = 0;
    static final int SIDO = 1;
    static final int SIGUN = 2;
    //static final int STATION = 3;

    // Objects
    private final Context context;
    //private final XmlPullParserHandler xmlHandler;
    private final OpinetPriceListMethods task;

    // Fields
    private final int category;

    /*
     * An interface that defines methods that ThreadTask implements. An instance of
     * ThreadTask passes itself to an GasPriceRunnable instance through the
     * GasPriceRunnable constructor, after which the two instances can access each other's
     * variables.
     */
    public interface OpinetPriceListMethods {
        void setGasPriceThread(Thread currentThread);
        //void setFavStationInfo(FavoriteInfo info);
        void setErrorMessage(String error);
        void handlePriceTaskState(int state);
        String getDistrictCode();
    }

    // Retrofit API.
    public interface RetrofitApi {
        @GET("avgAllPrice.do")
        Call<AvgPriceModel> getAvgPriceModel (
                @Query("code") String code,
                @Query("out") String out
        );

        @GET("avgSidoPrice.do")
        Call<SidoPriceModel> getSidoPriceModel(
                @Query("code") String code,
                @Query("out") String out,
                @Query("sido") String sido
        );

        @GET("avgSigunPrice.do")
        Call<SigunPriceModel> getSigunPriceModel(
                @Query("code") String code,
                @Query("out") String out,
                @Query("sido") String sido,
                @Query("sigun") String sigun
        );
    }


    // Constructor
    GasPriceRunnable(Context context, OpinetPriceListMethods task, int category) {
        this.context = context;
        this.category = category;
        this.task = task;

        //CarmanDatabase mRoom = CarmanDatabase.getDatabaseInstance(context);
        //xmlHandler = new XmlPullParserHandler();
    }

    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private static class RetrofitClient {
        private final RetrofitApi retrofitApi;
        private RetrofitClient() {
            Gson gson = new GsonBuilder()/*.setLenient()*/.create(); //make it less strict
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();

            retrofitApi = retrofit.create(RetrofitApi.class);
        }

        // Cosntructor: Bill-Pugh thread-safte Singleton instance
        private static class LazyHolder { private static final RetrofitClient sInstance = new RetrofitClient(); }
        public static RetrofitClient getIntance() { return RetrofitClient.LazyHolder.sInstance; }
        public RetrofitApi getRetrofitApi() { return retrofitApi;}
    }

    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        //String stnId = task.getStationId();
        try {
            switch(category) {
                case AVG:
                    task.setGasPriceThread(Thread.currentThread());
                    log.i("avg thread:%s", Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();

                    Call<AvgPriceModel> avgCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getAvgPriceModel(API_KEY, "json");

                    avgCall.enqueue(new Callback<AvgPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<AvgPriceModel> call,
                                               @NonNull Response<AvgPriceModel> response) {
                            AvgPriceModel avgModel = response.body();
                            assert avgModel != null;
                            List<AvgPrice> avgPriceList = new ArrayList<>(avgModel.result.avgPriceList);
                            log.i("avg price list: %s", avgPriceList.size());
                            if(!avgPriceList.isEmpty()) {
                                avgPriceList.remove(avgPriceList.get(3)); // Exclude Kerotene
                                savePriceInfo(avgPriceList, Constants.FILE_CACHED_AVG_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);
                                //Thread.currentThread().interrupt();
                            }

                        }

                        @Override
                        public void onFailure(@NonNull Call<AvgPriceModel> call, @NonNull Throwable t) {
                            log.e("Average price retrofit failed: %s", t.toString());
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                            //Thread.currentThread().interrupt();
                        }
                    });

                    /*
                    URL avgURL = new URL(URLavg);
                    HttpURLConnection avgConn = (HttpURLConnection)avgURL.openConnection();

                    try(InputStream avgIn = avgConn.getInputStream()) {
                        List<Opinet.OilPrice> avgList = xmlHandler.parseOilPrice(avgIn);
                        if (!avgList.isEmpty()) {
                            avgList.remove(avgList.get(3)); // Exclude Kerotene
                            savePriceInfo(avgList, Constants.FILE_CACHED_AVG_PRICE);
                            task.handlePriceTaskState(DOWNLOAD_PRICE_COMPLETE);
                        } else task.handlePriceTaskState(DOWNLOAD_PRICE_FAILED);
                    } finally {avgConn.disconnect();}
                    */
                    break;

                case SIDO:
                    task.setGasPriceThread(Thread.currentThread());
                    log.i("sido thread: %s", Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();
                    final String sidoCode = task.getDistrictCode().substring(0, 2);
                    Call<SidoPriceModel> sidoCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getSidoPriceModel(API_KEY, "json", sidoCode);

                    sidoCall.enqueue(new Callback<SidoPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<SidoPriceModel> call,
                                               @NonNull Response<SidoPriceModel> response) {
                            SidoPriceModel sidoModel = response.body();
                            assert sidoModel != null;
                            List<SidoPrice> sidoPriceList = new ArrayList<>(sidoModel.result.sidoPriceList);
                            log.i("sido pricelist: %s", sidoPriceList.size());
                            if(!sidoPriceList.isEmpty()) {
                                log.i("sidoPriceList is not empty");
                                savePriceInfo(sidoPriceList, Constants.FILE_CACHED_SIDO_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);
                                //Thread.currentThread().interrupt();

                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<SidoPriceModel> call, @NonNull Throwable t) {
                            log.e("SidoPrice reftrofit failed: %s", t);
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                            //Thread.currentThread().interrupt();
                        }
                    });
                    /*
                    URL sidoURL = new URL(URLsido + sidoCode);
                    HttpURLConnection sidoConn = (HttpURLConnection)sidoURL.openConnection();

                    try(InputStream sidoIn = sidoConn.getInputStream()) {
                        List<Opinet.SidoPrice> sidoList = xmlHandler.parseSidoPrice(sidoIn);
                        if (sidoList.size() > 0) {
                            savePriceInfo(sidoList, Constants.FILE_CACHED_SIDO_PRICE);
                            task.handlePriceTaskState(DOWNLOAD_PRICE_COMPLETE);
                        } else task.handlePriceTaskState(DOWNLOAD_PRICE_FAILED);
                    } finally {sidoConn.disconnect();}
                    */
                    break;

                case SIGUN:
                    task.setGasPriceThread(Thread.currentThread());
                    log.i("sigun thread: %s", Thread.currentThread());
                    if(Thread.interrupted()) throw new InterruptedException();

                    final String sigunCode = task.getDistrictCode();
                    Call<SigunPriceModel> sigunCall = RetrofitClient.getIntance()
                            .getRetrofitApi()
                            .getSigunPriceModel(API_KEY, "json", sigunCode.substring(0, 2), sigunCode);

                    sigunCall.enqueue(new Callback<SigunPriceModel>() {
                        @Override
                        public void onResponse(@NonNull Call<SigunPriceModel> call,
                                               @NonNull Response<SigunPriceModel> response) {
                            SigunPriceModel sigunModel = response.body();
                            assert sigunModel != null;
                            List<SigunPrice> sigunPriceList = new ArrayList<>(sigunModel.result.sigunPriceList);
                            log.i("sigun pricelist: %s", sigunPriceList.size());
                            if(!sigunPriceList.isEmpty()) {
                                savePriceInfo(sigunPriceList, Constants.FILE_CACHED_SIGUN_PRICE);
                                task.handlePriceTaskState(TASK_COMPLETE);
                            } else {
                                task.setErrorMessage("empty list");
                                task.handlePriceTaskState(TASK_FAIL);
                                //Thread.currentThread().interrupt();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<SigunPriceModel> call, @NonNull Throwable t) {
                            log.e("sigun price retrofit failed: %s", t);
                            task.setErrorMessage(t.toString());
                            task.handlePriceTaskState(TASK_FAIL);
                            //Thread.currentThread().interrupt();
                        }
                    });
                    break;
            }

        } catch (InterruptedException e) {
            e.printStackTrace();
            task.setErrorMessage(e.getMessage());
            task.handlePriceTaskState(TASK_FAIL);
        }
    }

    private static class AvgPriceModel {
        @SerializedName("RESULT")
        public AvgResult result;
    }
    private static class AvgResult implements Serializable {
        @SerializedName("OIL")
        public List<AvgPrice> avgPriceList;

    }

    public static class AvgPrice implements Serializable {
        @SerializedName("TRADE_DT")
        public String tradeDt;
        @SerializedName("PRODCD")
        public String prodCd;
        @SerializedName("PRODNM")
        public String prodNm;
        @SerializedName("PRICE")
        public String price;
        @SerializedName("DIFF")
        public String diff;
    }

    private static class SidoPriceModel {
        @SerializedName("RESULT")
        public SidoResult result;
    }

    private static class SidoResult implements Serializable {
        @SerializedName("OIL")
        public List<SidoPrice> sidoPriceList;
    }

    public static class SidoPrice implements Serializable{
        @SerializedName("SIDOCD")
        public String sidoCd;
        @SerializedName("SIDONM")
        public String sidoName;
        @SerializedName("PRODCD")
        public String prodCd;
        @SerializedName("PRICE")
        public String price;
        @SerializedName("DIFF")
        public String diff;
    }

    private static class SigunPriceModel {
        @SerializedName("RESULT")
        public SigunResult result;
    }

    private static class SigunResult implements Serializable {
        @SerializedName("OIL")
        public List<SigunPrice> sigunPriceList;
    }

    public static class SigunPrice implements Serializable {
        @SerializedName("SIGUNCD")
        public String sigunCd;
        @SerializedName("SIGUNNM")
        public String sigunName;
        @SerializedName("PRODCD")
        public String prodCd;
        @SerializedName("PRICE")
        public String price;
        @SerializedName("DIFF")
        public String diff;

    }

    // Save the district price data in the cache directory to avoid frequent access to the Optinet
    // server, which should be deleted when leaving the app.
    private synchronized void savePriceInfo(Object obj, String fName) {
        File file = new File(context.getCacheDir(), fName);
        try (FileOutputStream fos = new FileOutputStream(file);
             ObjectOutputStream oos = new ObjectOutputStream(fos)){
            oos.writeObject(obj);
        } catch (IOException e) { e.printStackTrace();}
    }

    // As with the first-placeholder favorite station, compare the current station id with the id
    // from saved in the internal file storage to check whether it has unchanged.
    // If it remains unchanged, calculate the difference b/w the current and the previously saved price
    // and pass it to setPriceDiff() in Opinet.StationPrice, then save the object. Otherwise, jgasust
    // save the object the same as the other prices.
    private void saveStationPriceDiff(Opinet.StationPrice stnPrice) {
        final String fileName = Constants.FILE_FAVORITE_PRICE;
        //final File stnFile = new File(context.getFilesDir(), fileName);
        try(FileInputStream fis = context.openFileInput(fileName);
            ObjectInputStream ois = new ObjectInputStream(fis)) {
            Opinet.StationPrice savedStn = (Opinet.StationPrice)ois.readObject();
            // The first favorite station has not changed.
            if(stnPrice.getStnId().equalsIgnoreCase(savedStn.getStnId())) {
                log.i("Same favorite station");
                Map<String, Float> current = stnPrice.getStnPrice();
                Map<String, Float> prev = savedStn.getStnPrice();
                Map<String, Float> diffPrice = new HashMap<>();
                // Calculate the price differences based on the fuel codes.
                for (String key : current.keySet()) {
                    Float currentValue = current.get(key);
                    Float prevValue = prev.get(key);
                    // Throw the exception if the price is null.
                    if(currentValue == null) throw new NullPointerException();
                    if(prevValue == null) throw new NullPointerException();
                    // Get the price difference of both prices.
                    diffPrice.put(key, currentValue - prevValue);
                    stnPrice.setPriceDiff(diffPrice);
                }
            }

        // If no file initially exists, throws IOException, then create new filew.
        } catch(IOException | ClassNotFoundException | NullPointerException e) {e.printStackTrace();}

        // Once getting the price difference b/w the current and previous price, save Opinet.StationPrice
        // in the internal storage to display the price view in the viewpager of GeneralFragment.
        try(FileOutputStream fos = context.openFileOutput(fileName, Context.MODE_PRIVATE);
            ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(stnPrice);
        } catch(IOException e){e.printStackTrace();}

    }


}
