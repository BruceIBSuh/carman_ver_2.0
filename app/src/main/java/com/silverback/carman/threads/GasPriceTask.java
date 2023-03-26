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
    static final int GAS_PRICE_COMPLETE = 100;
    static final int GAS_PRICE_FAIL = -100;
    static final int INTERRUPTED = -101;

    private OpinetViewModel viewModel;
    private final Runnable mAvgPriceRunnable, mSidoPriceRunnable, mSigunPriceRunnable;
    private String distCode, stnId;
    private int index = 0;

    GasPriceTask(Context context) {
        super();
        mAvgPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.AVG);
        mSidoPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIDO);
        mSigunPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIGUN);
    }

    void initPriceTask(OpinetViewModel viewModel, String distCode) {
        this.distCode = distCode;
        this.viewModel = viewModel;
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

    // Callback methods defined in GasPriceRunnable.OpinentPriceListMethods
    @Override
    public void setGasPriceThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }

    @Override
    public String getDistrictCode() {
        return distCode;
    }

    // Separate the gas price by category and handle it with corresponding viewmodel
    @Override
    public void handlePriceTaskState(int state) {
        int outstate = 0;
        boolean isSaved;
        index++;
        if(index == 3) {
            switch (state) {
                case GAS_PRICE_COMPLETE:
                    outstate = sThreadManager.TASK_COMPLETE;
                    isSaved = true;
                    break;

                case GAS_PRICE_FAIL:
                    outstate = sThreadManager.TASK_FAIL;
                    isSaved = false;
                    break;

                default: isSaved = true; break;
            }

            viewModel.districtPriceDone().postValue(isSaved);
            sThreadManager.handleState(this, outstate);
        }
    }

    public void recycle(){
        index = 0;
    }
}
