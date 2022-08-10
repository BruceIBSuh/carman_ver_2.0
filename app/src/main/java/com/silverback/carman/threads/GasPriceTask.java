package com.silverback.carman.threads;

import android.content.Context;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.OpinetViewModel;

/**
 * Ths class is to retrieve the gas prices respectively by average, sido, sigun and the first
 * favorite gas station.
 */

public class GasPriceTask extends ThreadTask implements GasPriceRunnable.OpinetPriceListMethods {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(GasPriceTask.class);

    private OpinetViewModel viewModel;
    private final Runnable mAvgPriceRunnable, mSidoPriceRunnable, mSigunPriceRunnable;
    private final Runnable mFavStationRunnable;
    private String distCode, stnId;
    private int index = 0;

    GasPriceTask(Context context) {
        super();
        mAvgPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.AVG);
        mSidoPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIDO);
        mSigunPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIGUN);
        mFavStationRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.STATION);

    }

    // Initialize args
    void initPriceTask(OpinetViewModel viewModel, String stnId, String distCode) {
        this.distCode = distCode;
        this.stnId = stnId;
        this.viewModel = viewModel;
        //this.weakModelReference = new WeakReference<>(viewModel);
    }

    // Getter for the Runnable invoked by startGasPriceTask() in ThreadManager
    Runnable getAvgPriceRunnable() {
        return mAvgPriceRunnable;
    }
    Runnable getSidoPriceRunnable() {
        return mSidoPriceRunnable;
    }
    Runnable getSigunPriceRunnable(){
        return mSigunPriceRunnable;
    }
    Runnable getFavStationRunnable() { return mFavStationRunnable; }

    // Callback methods defined in GasPriceRunnable.OpinentPriceListMethods
    @Override
    public void setGasPriceThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }


    @Override
    public String getDistrictCode() {
        return distCode;
    }

    @Override
    public String getStationId() {
        return stnId;
    }

    @Override
    public void setFavStationInfo(GasPriceRunnable.FavoriteInfo info) {
        viewModel.getFavStationInfo().postValue(info);
    }


    // Separate the gas price by category and handle it with corresponding viewmodel
    @Override
    public void handlePriceTaskState(int state) {
        int outstate = -1;
        index++;
        if(index == 4) {
            log.i("post value");
            viewModel.districtPriceDone().postValue(true);

            switch (state) {
                case GasPriceRunnable.DOWNLOAD_PRICE_COMPLETE:
                    outstate = sThreadManager.TASK_COMPLETE;
                    break;
                case GasPriceRunnable.DOWNLOAD_PRICE_FAILED:
                    outstate = sThreadManager.TASK_FAIL;
                    break;
            }

            sThreadManager.handleState(this, outstate);
        }
    }

    public void recycle(){
        index = 0;
    }
}
