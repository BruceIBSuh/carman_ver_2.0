package com.silverback.carman.threads;

import android.widget.ProgressBar;

import androidx.recyclerview.widget.RecyclerView;

public class ServiceProgressTask extends ThreadTask implements
        ServiceProgressRunnable.ServiceProgressCallback {


    private RecyclerView.ViewHolder viewHolder;
    private final int lapse;
    private final int max;

    private final Runnable svcProgressRunnable;

    public ServiceProgressTask(RecyclerView.ViewHolder viewHolder, int lapse, int max) {
        this.viewHolder = viewHolder;
        this.max = max;
        this.lapse = lapse;
        svcProgressRunnable = new ServiceProgressRunnable(viewHolder, this);
    }

    Runnable getSvcProgressRunnable() {
        return svcProgressRunnable;
    }

    @Override
    public void setServiceProgressThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public int getMax() {
        return max;
    }

    @Override
    public int getLapse() {
        return lapse;
    }


}
