package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewProgressButtonBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class ProgressButton extends LinearLayout {

    private static final LoggingHelper log = LoggingHelperFactory.create(ProgressButton.class);

    private enum MultiButton { GAS, SERVICE, EV, HYDRO }

    private ViewProgressButtonBinding binding;
    private Context context;
    private int pbColorRef;
    private int btnId;
    private boolean isProgress;

    public ProgressButton(Context context) {
        super(context);
    }

    public ProgressButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttribute(context, attrs);
    }

    public ProgressButton(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        getAttribute(context, attrs);
    }

    private void getAttribute(Context context, AttributeSet attrs) {
        binding = ViewProgressButtonBinding.inflate(LayoutInflater.from(context), this, true);
        this.context = context;
        this.isProgress = false;

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.ProgressButton);
        Drawable imgRef;
        try {
            pbColorRef = typedArray.getColor(R.styleable.ProgressButton_pbColor, 0);
            imgRef = typedArray.getDrawable(R.styleable.ProgressButton_imgRef);
            btnId = typedArray.getInt(R.styleable.ProgressButton_btnId, -1);
        } finally { typedArray.recycle();}

        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.imgview.setBackground(imgRef);
        binding.getRoot().setOnClickListener(view -> {
        //binding.button.setOnClickListener(view -> {
            //if(!isStatus) {
            //temp code for excluding the svc station
            if(btnId == MultiButton.SERVICE.ordinal()) return;
            //if(!isStatus) setProgress();
            ((MainActivity)context).locateStations(btnId);
            //} else resetProgress();
        });

    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    // Refactor required. setScale should not be used. Instead, setIndeterminateDrawableDrawable
    // be used to increase the progress indicator height.
    public void setProgress() {
        binding.progressBar.setIndeterminate(true);
        binding.progressBar.setScaleY(4f);
        this.isProgress = true;
        //binding.button.setClickable(false);
    }

    public void stopProgress() {
        binding.progressBar.setIndeterminate(false);
        pbColorRef = ContextCompat.getColor(context, android.R.color.holo_red_light);
        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.progressBar.setScaleY(1f);
        //binding.button.setClickable(true);
        isProgress = false;
    }

    public void resetProgress(){
        binding.progressBar.setIndeterminate(false);
        pbColorRef = ContextCompat.getColor(context, android.R.color.white);
        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.progressBar.setScaleY(1f);
        //binding.button.setClickable(true);
        isProgress = false;
    }

    public boolean getIsProgress() {
        return isProgress;
    }

    private void setProgButtonEvent(int type){
        //exclude temporarily the service button
        if(type == 1) {
            String msg = context.getString(R.string.main_general_no_service);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return;
        }

        ((MainActivity)context).locateStations(type);
    }

}
