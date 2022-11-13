package com.silverback.carman.threads;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Process;
import android.view.animation.Animation;
import android.view.animation.Transformation;
import android.widget.ProgressBar;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.adapters.ExpenseSvcItemAdapter;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

class ServiceProgressRunnable implements Runnable {
    private static final LoggingHelper log = LoggingHelperFactory.create(ServiceProgressRunnable.class);

    private final ServiceProgressCallback callback;
    private final RecyclerView.ViewHolder viewHolder;
    private final int safeColor;
    private final int warningColor;

    public interface ServiceProgressCallback {
      void setServiceProgressThread(Thread thread);
      int getMax();
      int getLapse();
    }

    public ServiceProgressRunnable(RecyclerView.ViewHolder holder, ServiceProgressCallback callback) {
        this.callback = callback;
        this.viewHolder = holder;
        safeColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.pbSafe);
        warningColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.pbWarning);
    }


    @Override
    public void run() {
        callback.setServiceProgressThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        try {
            if(Thread.interrupted()) throw new InterruptedException();
            final int max = callback.getMax();
            final int lapse = callback.getLapse();
            final ProgressBar progbar = ((ExpenseSvcItemAdapter.ViewHolder)viewHolder).getServiceProgressBar();

            progbar.post(() -> {
                //progbar.setMax(max);
                //progbar.setProgress(lapse);
                setServiceProgressBar(progbar, lapse, max);
            });
        } catch(InterruptedException e) { e.printStackTrace(); }
    }

    private void setServiceProgressBar(ProgressBar progbar, int lapse, int maxValue) {
        log.i("setServiceProgressBar");
        int progColor = (lapse > maxValue * 0.5)? warningColor : safeColor;
        Drawable progressDrawable = ((LayerDrawable)progbar.getProgressDrawable()).getDrawable(1);
        progressDrawable.setColorFilter(progColor, PorterDuff.Mode.SRC_IN);

        // Animate the progress
        ProgressBarAnimation pbAnim = new ProgressBarAnimation(progbar, 0, lapse);
        pbAnim.setDuration(500);
        progbar.setMax(maxValue);
        progbar.startAnimation(pbAnim);
        //progbar.setProgress(lapse);
    }


    // ProgressBar Animation class referenced from StackOverflow
    private static class ProgressBarAnimation extends Animation {
        private final ProgressBar progbar;
        private final float from;
        private final float to;

        //ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
        ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
            super();
            this.progbar = progressBar;
            this.from = from;
            this.to = to;
        }

        @Override
        protected void applyTransformation(float interpolatedTime, Transformation t) {
            super.applyTransformation(interpolatedTime, t);
            float value = from + (to - from) * interpolatedTime;
            progbar.setProgress((int)value);
        }
    }
}
