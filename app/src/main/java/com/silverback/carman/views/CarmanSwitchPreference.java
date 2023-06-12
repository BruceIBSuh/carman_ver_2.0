package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.AndroidResources;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreference;
import androidx.preference.SwitchPreferenceCompat;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import org.checkerframework.checker.nullness.qual.NonNull;

public class CarmanSwitchPreference extends SwitchPreferenceCompat {

    private final static LoggingHelper log = LoggingHelperFactory.create(CarmanSwitchPreference.class);

    private Context context;
    private SwitchCompat switchCompat;
    private String switchOnText, switchOffText;
    private boolean isChecked;
    private int testInt;

//    public CarmanSwitchPreference(@NonNull Context context) {
//        super(context);
//    }

    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet)  {
        super(context, attributeSet);
        getAttributes(context, attributeSet);
    }

//    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet,
//                                  int defStyleAttr)  {
//        super(context, attributeSet, defStyleAttr);
//        getAttributes(context, attributeSet);
//    }
//
//    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet,
//                                  int defStyleAttr, int defStyleRes)  {
//        super(context, attributeSet, defStyleAttr, defStyleRes);
//        log.i("style and res: %s", defStyleAttr, defStyleRes);
//        getAttributes(context, attributeSet);
//    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        this.context = context;
        //binding = WidgetSwitchCompatBinding.inflate(LayoutInflater.from(context));

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.MainStatusView);
        try {
            switchOnText = typedArray.getString(R.styleable.CarmanSwitchPreference_turnSummaryOn);
            switchOffText = typedArray.getString(R.styleable.CarmanSwitchPreference_turnSummaryOff);
            log.i("typed array: %s, %s", switchOnText, switchOffText);

        } finally {typedArray.recycle();}
    }

    @Override
    public void onBindViewHolder(@androidx.annotation.NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View view = holder.itemView.findViewById(R.id.switchCompat);
        TextView tvSummary = holder.itemView.findViewById(R.id.tv_switch_summary);

        if(view instanceof SwitchCompat) {
            SwitchCompat switchCompat = (SwitchCompat)view;
            switchCompat.setChecked(true);

            switchCompat.setOnCheckedChangeListener((buttonView, isChecked) -> {
                this.isChecked = isChecked;
                if(isChecked) tvSummary.setText(getSummaryOn());
                else tvSummary.setText(getSummaryOff());
            });

            holder.itemView.setOnClickListener(v -> {
                switchCompat.setChecked(!isChecked);
            });

            AccessibilityManager accessibilityManager = (AccessibilityManager)
                    getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (accessibilityManager.isEnabled()) {
                CarmanSwitchPreference.this.setChecked(isChecked);
            };
        }
    }


}
