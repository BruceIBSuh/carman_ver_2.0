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

    private Context context;
    private final ServiceProgressCallback callback;
    private final RecyclerView.ViewHolder viewHolder;
    private ProgressBar progbar;
    private final int safeColor;
    private final int warningColor;

    public interface ServiceProgressCallback {
      void setServiceProgressThread(Thread thread);
      int getMax();
      int getLapse();
    }

    public ServiceProgressRunnable(RecyclerView.ViewHolder viewHolder, ServiceProgressCallback callback) {
        this.callback = callback;
        this.viewHolder = viewHolder;
        this.context = viewHolder.itemView.getContext();
        this.progbar = ((ExpenseSvcItemAdapter.ViewHolder)viewHolder).getServiceProgressBar();
        safeColor = ContextCompat.getColor(context, R.color.pbSafe);
        warningColor = ContextCompat.getColor(context, R.color.pbWarning);
    }


    @Override
    public void run() {
        callback.setServiceProgressThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        log.i("service progressbar thread:%s", Thread.currentThread());

        final int max = callback.getMax();
        final int lapse = callback.getLapse();

        progbar.post(() -> setServiceProgressBar(lapse, max));

    }

    private void setServiceProgressBar(int lapse, int maxValue) {
        int progressColor = (lapse >= (maxValue * 0.8))? warningColor : safeColor;

        Drawable progressDrawable = ((LayerDrawable)progbar.getProgressDrawable()).getDrawable(1);
        progressDrawable.setColorFilter(progressColor, PorterDuff.Mode.SRC_IN);

        // Animate the progress
        ProgressBarAnimation pbAnim = new ProgressBarAnimation(progbar, 0, lapse);
        pbAnim.setDuration(500);
        progbar.setMax(maxValue);
    }


    // ProgressBar Animation class referenced from StackOverflow
    private static class ProgressBarAnimation extends Animation {
        private final ProgressBar progressBar;
        private final float from;
        private final float to;

        //ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
        ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
            super();
            this.from = from;
            this.to = to;
            this.progressBar = progressBar;
        }

        @Override
        protected void applyTransformation(float interpolatedTime, Transformation t) {
            super.applyTransformation(interpolatedTime, t);
            float value = from + (to - from) * interpolatedTime;
            progressBar.setProgress((int)value);
        }
    }
}
