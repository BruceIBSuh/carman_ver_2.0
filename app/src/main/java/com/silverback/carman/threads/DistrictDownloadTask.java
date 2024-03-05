package com.silverback.carman.threads;

import android.content.Context;
import com.silverback.carman.viewmodels.OpinetViewModel;

public class DistrictDownloadTask extends ThreadTask implements DistrictDownloadRunnable.OpinetDistCodeMethods {

    private final OpinetViewModel model;
    private final Runnable opinetDistCodeRunnable;

    public DistrictDownloadTask(Context context, OpinetViewModel model) {
        super();
        this.model = model;
        opinetDistCodeRunnable = new DistrictDownloadRunnable(context, this);
    }

    Runnable getOpinetDistCodeRunnable() {
        return opinetDistCodeRunnable;
    }

    protected void recycle() {}

    @Override
    public void setDistCodeDownloadThread(Thread currentThread) {
        setCurrentThread(currentThread);
    }

    @Override
    public void hasDistCodeSaved(boolean b) {
        model.distCodeComplete().postValue(b);
    }

    @Override
    public void handleDistCodeTask(int state) {
        int outstate = switch (state) {
            case DistrictDownloadRunnable.TASK_COMPLETE -> sThreadManager.TASK_COMPLETE;
            case DistrictDownloadRunnable.TASK_FAIL -> sThreadManager.TASK_FAIL;
            default -> 0;
        };

        sThreadManager.handleState(this, outstate);
    }
}
