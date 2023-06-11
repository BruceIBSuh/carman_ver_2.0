package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Checkable;
import android.widget.CompoundButton;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;

import com.silverback.carman.R;
import com.silverback.carman.databinding.WidgetSwitchCompatBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import org.checkerframework.checker.nullness.qual.NonNull;

public class CarmanSwitchPreference extends SwitchPreferenceCompat {

    private final static LoggingHelper log = LoggingHelperFactory.create(CarmanSwitchPreference.class);

    private WidgetSwitchCompatBinding binding;
    private Context context;
    private SwitchCompat switchCompat;
    private String switchOnText, switchOffText;
    private boolean isChecked;

    public CarmanSwitchPreference(@NonNull Context context) {
        super(context);
    }

    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet)  {
        super(context, attributeSet);
        getAttributes(context, attributeSet);
    }

    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet,
                                  int defStyleAttr)  {
        super(context, attributeSet, defStyleAttr);
        getAttributes(context, attributeSet);
    }

    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet,
                                  int defStyleAttr, int defStyleRes)  {
        super(context, attributeSet, defStyleAttr, defStyleRes);
        getAttributes(context, attributeSet);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        this.context = context;
        LayoutInflater inflater = LayoutInflater.from(context);
        binding = WidgetSwitchCompatBinding.inflate(inflater);

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.MainStatusView);

        try {
          switchOnText = typedArray.getString(R.styleable.CarmanSwitchPreference_switchOn);
          switchOffText = typedArray.getString(R.styleable.CarmanSwitchPreference_switchOff);
          log.i("textOn and Off: %s, %s", switchOnText, switchOffText);
        } finally {typedArray.recycle();}
    }

    @Override
    public void onBindViewHolder(@androidx.annotation.NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View view = holder.itemView.findViewById(R.id.switchCompat);
        if(view instanceof SwitchCompat) {
            SwitchCompat switchCompat = (SwitchCompat)view;
            switchCompat.setTextOn("ButtonOn");
            switchCompat.setOnCheckedChangeListener((buttonView, isChecked) -> {
                this.isChecked = isChecked;
                CharSequence summary = (isChecked) ? switchOnText : switchOffText;
                setSummary(summary);
            });

            holder.itemView.setOnClickListener(v -> {
                log.i("switch clicked");
                switchCompat.setChecked(!isChecked);
            });
        }


    }

    private void syncSwitchView(View view) {
        //if (view instanceof SwitchCompat) {
            final SwitchCompat switchView = (SwitchCompat) view;
            switchView.setOnCheckedChangeListener(null);
        //}

        //if (view instanceof SwitchCompat) {
            switchView.setTextOn("Button ON");
            switchView.setTextOff("Button OFF");
            //switchView.setOnCheckedChangeListener(mListener);
        //}
    }

}
