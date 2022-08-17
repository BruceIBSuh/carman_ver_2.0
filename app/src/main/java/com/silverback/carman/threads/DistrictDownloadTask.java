package com.silverback.carman.threads;

import android.content.Context;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.OpinetViewModel;

public class DistrictDownloadTask extends ThreadTask
        implements DistrictDownloadRunnable.OpinetDistCodeMethods {

    // Logging
    private final LoggingHelper log = LoggingHelperFactory.create(DistrictDownloadTask.class);

    // Objects
    private final OpinetViewModel model;
    private final Runnable opinetDistCodeRunnable;

    // Constructor
    public DistrictDownloadTask(Context context, OpinetViewModel model) {
        super(); // ThreadTask
        this.model = model;
        opinetDistCodeRunnable = new DistrictDownloadRunnable(context, this);
    }

    // Getter for the Runnable invoked by startGasPriceTask() in ThreadManager
    Runnable getOpinetDistCodeRunnable() {
        return opinetDistCodeRunnable;
    }

    protected void recycle() {
        log.i("override recycler method in child task");
    }

    @Override
    public void setDistCodeDownloadThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }

    @Override
    public void hasDistCodeSaved(boolean b) {
        log.i("DistrictDownloadTask done: %s", b);
        model.distCodeComplete().postValue(b);
    }

    @Override
    public void handleDistCodeTask(int state) {
        int outstate = -1;
        switch(state) {
            case DistrictDownloadRunnable.TASK_COMPLETE:
                outstate = ThreadManager2.DISTCODE_COMPLETED;
                break;

            case DistrictDownloadRunnable.TASK_FAIL:
                outstate = ThreadManager2.DISTCODE_FAILED;
                break;
        }

        sThreadManager.handleState(this, outstate);
    }
}
