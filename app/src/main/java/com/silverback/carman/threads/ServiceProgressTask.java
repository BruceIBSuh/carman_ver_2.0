package com.silverback.carman.threads;

import android.content.Context;
import android.widget.ProgressBar;

import androidx.recyclerview.widget.RecyclerView;

public class ServiceProgressTask extends ThreadTask implements
        ServiceProgressRunnable.ServiceProgressCallback {

    private final int lapse;
    private final int max;
    private final Runnable runnable;

    public ServiceProgressTask(RecyclerView.ViewHolder holder, int lapse, int max) {
        this.max = max;
        this.lapse = lapse;
        runnable = new ServiceProgressRunnable(holder, this);
    }

    public Runnable getSvcProgressRunnable() {
        return runnable;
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
