package com.silverback.carman.views;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewProgressButtonBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class StationProgressButton extends LinearLayout {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationProgressButton.class);

    private enum MultiButton { GAS, SERVICE, EV, HYDRO }

    private SharedPreferences mSettings;
    private ViewProgressButtonBinding binding;
    private Context context;
    private int pbColorRef;
    private int btnId;
    private boolean isProgress;

    public StationProgressButton(Context context) {
        super(context);
    }

    public StationProgressButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttribute(context, attrs);
    }

    public StationProgressButton(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        getAttribute(context, attrs);
    }

    private void getAttribute(Context context, AttributeSet attrs) {
        binding = ViewProgressButtonBinding.inflate(LayoutInflater.from(context), this, true);
        this.context = context;
        this.isProgress = false;
        mSettings = PreferenceManager.getDefaultSharedPreferences(context);

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.StationProgressButton);
        Drawable imgRef;
        try {
            pbColorRef = typedArray.getColor(R.styleable.StationProgressButton_pbColor, 0);
            imgRef = typedArray.getDrawable(R.styleable.StationProgressButton_imgRef);
            btnId = typedArray.getInt(R.styleable.StationProgressButton_btnId, -1);
        } finally { typedArray.recycle();}

        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.imgview.setBackground(imgRef);

        // Check if the button is active first. Active button invokes the method defined in MainActivity.
        // Otherwise, show the message.
        binding.getRoot().setOnClickListener(button -> {
            boolean isActive = true;
            String msg = null;
            MultiButton btn = MultiButton.values()[btnId];
            switch(btn) {
                // Temporarily, the service button is disabled.
                case SERVICE:
                    isActive = false;
                    msg = context.getString(R.string.main_msg_btn_svc);
                    break;
                case EV:
                    isActive = mSettings.getBoolean("carman_btn_ev", true);
                    String evName = context.getString(R.string.main_btn_ev);
                    msg = String.format(context.getString(R.string.main_msg_btn_disabled), evName);
                    break;
                case HYDRO:
                    isActive = mSettings.getBoolean("carman_btn_hydro", true);
                    String hydroName = context.getString(R.string.main_btn_hydro);
                    msg = String.format(context.getString(R.string.main_msg_btn_disabled), hydroName);
                    break;
            }

            if(isActive) ((MainActivity)context).onStationProgressButtonClick(btnId);
            else Toast.makeText(binding.getRoot().getContext(), msg, Toast.LENGTH_SHORT).show();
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

        ((MainActivity)context).onStationProgressButtonClick(type);
    }

}
