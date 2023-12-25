package com.silverback.carman.threads;

import android.content.Context;
import android.location.Location;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.silverback.carman.viewmodels.ImageViewModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadManager {

    public final int TASK_COMPLETE = 1;
    public final int TASK_FAIL = -1;

    public final int DOWNLOAD_NEAR_STATIONS = 100;
    public final int DOWNLOAD_CURRENT_STATION = 101;
    public final int EV_ADDRS_SUCCESS = 102;
    public final int EV_ADDRS_FAIL = -102;

    public final int HYDRO_STN_SUCCESS = 103;
    public final int HYDRO_STN_FAIL = -103;

    private static final int CORE_POOL_SIZE = 4;
    private static final int MAXIMUM_POOL_SIZE = 8;
    private static final int KEEP_ALIVE_TIME = 1;
    private static final TimeUnit KEEP_ALIVE_TIME_UNIT = TimeUnit.SECONDS;

    private final BlockingQueue<Runnable> mWorkerThreadQueue;
    private final BlockingQueue<ThreadTask> mThreadTaskQueue;

    private final ThreadPoolExecutor threadPoolExecutor;
    private final Handler mMainHandler;

    private ThreadManager() {
        mWorkerThreadQueue = new LinkedBlockingQueue<>();
        mThreadTaskQueue = new LinkedBlockingQueue<>();

        threadPoolExecutor = new ThreadPoolExecutor(
                CORE_POOL_SIZE,
                MAXIMUM_POOL_SIZE,
                KEEP_ALIVE_TIME,
                KEEP_ALIVE_TIME_UNIT,
                mWorkerThreadQueue
        );

        mMainHandler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {}
        };
    }

    private static class InnerClazz {
        private static final ThreadManager sInstance = new ThreadManager();
    }

    public static ThreadManager getInstance() {
        return InnerClazz.sInstance;
    }

    void handleState(ThreadTask task, int state) {
        Message msg = mMainHandler.obtainMessage(state, task);
        switch(state) {
            case DOWNLOAD_CURRENT_STATION ->
                InnerClazz.sInstance.threadPoolExecutor.execute(
                        ((StationGasTask)task).getFavoriteRunnable());

            case DOWNLOAD_NEAR_STATIONS -> {
                StationGasTask gasTask = (StationGasTask)task;
                List<StationGasRunnable.GasStationItem> stationList = gasTask.getStationList();
                for(int i = 0; i < stationList.size(); i++) {
                    InnerClazz.sInstance.threadPoolExecutor.execute(gasTask.getStnInfoRunnable(i));
                }
            }

            case EV_ADDRS_SUCCESS -> {
                StationEvTask evTask = (StationEvTask) task;
                InnerClazz.sInstance.threadPoolExecutor.execute(evTask.getEvStnListRunnable());
            }

            case EV_ADDRS_FAIL -> {}

            case HYDRO_STN_SUCCESS -> {
                StationHydroTask hydroTask = (StationHydroTask)task;
                List<StationHydroStnRunnable.HydroStationModel> hydroList = hydroTask.getHydroList();
                InnerClazz.sInstance.threadPoolExecutor.execute(hydroTask.getHydroInfoRunnable(hydroList));
            }

            case HYDRO_STN_FAIL -> {}

            case TASK_COMPLETE -> {
                if(task instanceof StationEvTask) {
                    Message evMessage = mMainHandler.obtainMessage(state, task);
                    evMessage.sendToTarget();

                } else if(task instanceof LocationTask) {
                    Message locationMessage = mMainHandler.obtainMessage(state, task);
                    locationMessage.sendToTarget();
                }
            }

            case TASK_FAIL -> {
                if(task instanceof StationEvTask) msg.sendToTarget();
                break;
            }

            default -> msg.sendToTarget();
        }
    }

    public synchronized void cancelAllThreads() {
        ThreadTask[] taskDownloadArray = new ThreadTask[InnerClazz.sInstance.mWorkerThreadQueue.size()];
        InnerClazz.sInstance.mWorkerThreadQueue.toArray(taskDownloadArray);

        int taskDownloadArrayLen = taskDownloadArray.length;
        for (int taskArrayIndex = 0; taskArrayIndex < taskDownloadArrayLen; taskArrayIndex++) {
            Thread thread = taskDownloadArray[taskArrayIndex].getCurrentThread();
            if (null != thread) {
                thread.interrupt();
            }
        }
    }

    public static TodayIsHolidayTask getHolidayTask(Context context, StationViewModel model)
    {
        TodayIsHolidayTask holidayTask = (TodayIsHolidayTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(holidayTask == null) holidayTask = new TodayIsHolidayTask(context, model);
        InnerClazz.sInstance.threadPoolExecutor.execute(holidayTask.getTodayIsHolidayRunnable());

        return holidayTask;
    }

    public static GasPriceTask startGasPriceTask(Context context, OpinetViewModel model, String distCode)
    {
        GasPriceTask gasPriceTask = (GasPriceTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(gasPriceTask == null) gasPriceTask = new GasPriceTask(context);
        gasPriceTask.initPriceTask(model, distCode);

        InnerClazz.sInstance.threadPoolExecutor.execute(gasPriceTask.getAvgPriceRunnable());
        InnerClazz.sInstance.threadPoolExecutor.execute(gasPriceTask.getSidoPriceRunnable());
        InnerClazz.sInstance.threadPoolExecutor.execute(gasPriceTask.getSigunPriceRunnable());

        return gasPriceTask;
    }


    public static DistrictDownloadTask saveDistrictCodeTask(Context context, OpinetViewModel model)
    {
        DistrictDownloadTask districtTask = (DistrictDownloadTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(districtTask == null) districtTask = new DistrictDownloadTask(context, model);
        InnerClazz.sInstance.threadPoolExecutor.execute(districtTask.getOpinetDistCodeRunnable());

        return districtTask;
    }

    public GeocoderTask startGeocoderTask(Context context, LocationViewModel model, String addrs)
    {
        GeocoderTask geocoderTask = (GeocoderTask) InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(geocoderTask == null) geocoderTask = new GeocoderTask(context);
        geocoderTask.initGeocoderTask(model, addrs);
        InnerClazz.sInstance.threadPoolExecutor.execute(geocoderTask.getGeocoderRunnable());

        return geocoderTask;
    }

    public static GeocoderReverseTask startReverseGeocoderTask (Context context, LocationViewModel model,
                                                                Location location)
    {
        GeocoderReverseTask geocoderReverseTask = (GeocoderReverseTask) InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(geocoderReverseTask == null) geocoderReverseTask = new GeocoderReverseTask(context);
        geocoderReverseTask.initGeocoderReverseTask(model, location);
        InnerClazz.sInstance.threadPoolExecutor.execute(geocoderReverseTask.getGeocoderRunnable());

        return geocoderReverseTask;
    }

    public static DistSpinnerTask loadDistSpinnerTask(Context context, OpinetViewModel model, int code)
    {
        DistSpinnerTask dispSpinnerTask = (DistSpinnerTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(dispSpinnerTask == null) dispSpinnerTask = new DistSpinnerTask(context);
        dispSpinnerTask.initSpinnerDistCodeTask(model, code);
        InnerClazz.sInstance.threadPoolExecutor.execute(dispSpinnerTask.getDistCodeSpinnerRunnable());

        return dispSpinnerTask;
    }


    public static StationFavTask startFavTask(@Nullable String stnId, @Nullable StationViewModel model)
    {
        StationFavTask favStationTask = (StationFavTask) InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(favStationTask == null) favStationTask = new StationFavTask();
        favStationTask.initTask(stnId, model);
        InnerClazz.sInstance.threadPoolExecutor.execute(favStationTask.getPriceRunnableStation());

        return favStationTask;
    }


    public static LocationTask fetchLocationTask(Context context, LocationViewModel model)
    {
        LocationTask locationTask = (LocationTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(locationTask == null) locationTask = new LocationTask(context, model);
        InnerClazz.sInstance.threadPoolExecutor.execute(locationTask.getLocationRunnable());

        return locationTask;
    }

    public static StationGasTask startGasStationTask(StationViewModel model, Location location,
                                                     String[] params)
    {
        StationGasTask stationGasTask = (StationGasTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(stationGasTask == null) stationGasTask = new StationGasTask();
        stationGasTask.initStationTask(model, location, params);
        InnerClazz.sInstance.threadPoolExecutor.execute(stationGasTask.getStnListRunnable());

        return stationGasTask;
    }

    public static StationEvTask startEVStationTask(Context context, StationViewModel model,
                                                   Location location)
    {
        StationEvTask stationEvTask = (StationEvTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(stationEvTask == null) stationEvTask = new StationEvTask(context, model, location);
        InnerClazz.sInstance.threadPoolExecutor.execute(stationEvTask.getStationAddrsRunnable());

        return stationEvTask;
    }

    public static StationHydroTask startHydroStationTask(Context context, StationViewModel model,
                                                         Location location)
    {
        StationHydroTask hydroStationsTask = (StationHydroTask)InnerClazz.sInstance.mThreadTaskQueue.poll();
        if(hydroStationsTask == null) hydroStationsTask = new StationHydroTask(context, model, location);
        InnerClazz.sInstance.threadPoolExecutor.execute(hydroStationsTask.getHydroListRunnable());

        return hydroStationsTask;
    }

    public static UploadBitmapTask uploadBitmapTask(Context context, final Uri uriImage,
                                                    final int position, ImageViewModel model)
    {
        UploadBitmapTask uploadBitmapTask = (UploadBitmapTask) InnerClazz.sInstance.mThreadTaskQueue.poll();
        if (uploadBitmapTask == null) uploadBitmapTask = new UploadBitmapTask(context);
        uploadBitmapTask.initBitmapTask(uriImage, position, model);
        InnerClazz.sInstance.threadPoolExecutor.execute(uploadBitmapTask.getBitmapUploadRunnable());

        return uploadBitmapTask;
    }

}