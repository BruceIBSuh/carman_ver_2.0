package com.silverback.carman.threads;

import android.content.Context;
import com.silverback.carman.viewmodels.OpinetViewModel;

public class GasPriceTask extends ThreadTask implements GasPriceRunnable.OpinetPriceListMethods {

    static final int TASK_COMPLETE = 1;
    static final int TASK_FAIL = -1;

    private OpinetViewModel viewModel;
    private final Runnable mAvgPriceRunnable, mSidoPriceRunnable, mSigunPriceRunnable;
    private String distCode;
    private int index = 0;

    GasPriceTask(Context context) {
        super();
        mAvgPriceRunnable = new GasPriceRunnable(context, GasPriceRunnable.AVG, this);
        mSidoPriceRunnable = new GasPriceRunnable(context, GasPriceRunnable.SIDO, this);
        mSigunPriceRunnable = new GasPriceRunnable(context, GasPriceRunnable.SIGUN, this);
    }

    void initPriceTask(OpinetViewModel viewModel, String distCode) {
        this.viewModel = viewModel;
        this.distCode = distCode;
    }

    Runnable getAvgPriceRunnable() {
        return mAvgPriceRunnable;
    }
    Runnable getSidoPriceRunnable() {
        return mSidoPriceRunnable;
    }
    Runnable getSigunPriceRunnable(){
        return mSigunPriceRunnable;
    }

    @Override
    public void setGasPriceThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }

    @Override
    public void setErrorMessage(String errorMsg) {}

    @Override
    public String getDistrictCode() {
        return distCode;
    }

    @Override
    public void handlePriceTaskState(int state) {
        int outstate = 0;
        boolean isSaved;
        index++;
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

                default:
                    isSaved = true;
                    break;
            }

            viewModel.districtPriceDone().postValue(isSaved);
            sThreadManager.handleState(this, outstate);
        }
    }

    public void recycle(){
        index = 0;
    }
}
