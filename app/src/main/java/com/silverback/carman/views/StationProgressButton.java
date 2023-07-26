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
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewProgressButtonBinding;

public class StationProgressButton extends LinearLayout {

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
        binding.getRoot().setOnClickListener(button -> {
            boolean isActive = true;
            String msg = null;
            MultiButton btn = MultiButton.values()[btnId];
            switch(btn) {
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

    public void setProgress() {
        binding.progressBar.setIndeterminate(true);
        binding.progressBar.setScaleY(4f);
        this.isProgress = true;
    }

    public void stopProgress() {
        binding.progressBar.setIndeterminate(false);
        pbColorRef = ContextCompat.getColor(context, android.R.color.holo_red_light);
        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.progressBar.setScaleY(1f);
        isProgress = false;
    }

    public void resetProgress(){
        binding.progressBar.setIndeterminate(false);
        pbColorRef = ContextCompat.getColor(context, android.R.color.white);
        binding.progressBar.setBackgroundColor(pbColorRef);
        binding.progressBar.setScaleY(1f);
        isProgress = false;
    }

}
