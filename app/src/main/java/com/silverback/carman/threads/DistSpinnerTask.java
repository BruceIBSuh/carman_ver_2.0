package com.silverback.carman.threads;

import android.content.Context;

import com.silverback.carman.viewmodels.OpinetViewModel;

import java.util.List;

public class DistSpinnerTask extends ThreadTask implements
        DistSpinnerRunnable.DistCodeMethods {

    private OpinetViewModel model;
    private final DistSpinnerRunnable distSpinnerRunnable;
    private int sidoCode;

    DistSpinnerTask(Context context) {
        distSpinnerRunnable = new DistSpinnerRunnable(context, this);
    }

    void initSpinnerDistCodeTask(OpinetViewModel model, int sidoCode) {
        this.sidoCode = sidoCode;
        this.model = model;
    }

    Runnable getDistCodeSpinnerRunnable() {
        return distSpinnerRunnable;
    }

    public void recycle() {
        sidoCode = -1;
    }

    @Override
    public void setSpinnerDistCodeThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }

    @Override
    public int getSidoCode() {
        return sidoCode;
    }

    @Override
    public void setSigunCode(List<DistrictDownloadRunnable.Area> distCode) {
        model.getSpinnerDataList().postValue(distCode);
    }

    @Override
    public void handleDistCodeSpinnerTask(int outstate) {
        sThreadManager.handleState(this, outstate);
    }

}
