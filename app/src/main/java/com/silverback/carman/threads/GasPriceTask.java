package com.silverback.carman.threads;

import android.content.Context;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.OpinetViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ths class is to retrieve the gas prices respectively by average, sido, sigun and the first
 * favorite gas station.
 */

public class GasPriceTask extends ThreadTask implements GasPriceRunnable.OpinetPriceListMethods {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(GasPriceTask.class);

    static final int TASK_COMPLETE = 1;
    static final int TASK_FAIL = -1;

    private OpinetViewModel viewModel;
    private final Runnable mAvgPriceRunnable, mSidoPriceRunnable, mSigunPriceRunnable;
    private List<String> errMessageList;
    private String distCode;
    private int index = 0;

    GasPriceTask(Context context) {
        super();
        mAvgPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.AVG);
        mSidoPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIDO);
        mSigunPriceRunnable = new GasPriceRunnable(context, this, GasPriceRunnable.SIGUN);

        errMessageList = new ArrayList<>();
    }

    void initPriceTask(OpinetViewModel viewModel, String distCode) {
        this.viewModel = viewModel;
        this.distCode = distCode;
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
    public void setErrorMessage(String errorMsg) {
        errMessageList.add(errorMsg);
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
        log.i("price index: %s", index);
        if(index == 3) {
            switch (state) {
                case TASK_COMPLETE:
                    outstate = sThreadManager.TASK_COMPLETE;
                    isSaved = true;
                    break;

                case TASK_FAIL:
                    outstate = sThreadManager.TASK_FAIL;
                    isSaved = false;
                    break;

                default: isSaved = true;break;
            }

            // Send a boolean value of whether the opinet prices are safely saved in the cache.
            // Otherwise, post error messages to the caller.
            log.i("GasPriceTask: %s", isSaved);
            viewModel.districtPriceDone().postValue(isSaved);
            if(!isSaved && errMessageList.size() > 0) {
                viewModel.distGasPriceError().postValue(errMessageList);
            }
            sThreadManager.handleState(this, outstate);
        }
    }

    public void recycle(){
        index = 0;
    }
}
