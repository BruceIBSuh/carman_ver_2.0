package com.silverback.carman.views;

import static com.silverback.carman.SettingActivity.PREF_GEOFENCE_NOTI;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.TypedArray;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.TypedArrayUtils;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import org.checkerframework.checker.nullness.qual.NonNull;

public class CarmanSwitchPreference extends SwitchPreferenceCompat {

    private final static LoggingHelper log = LoggingHelperFactory.create(CarmanSwitchPreference.class);

    private Context context;
    private SwitchCompat switchCompat;
    private TextView switchSummary;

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
//        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.MainStatusView);
//        try {
//            String bg = typedArray.getString(R.styleable.CarmanSwitchPreference_bgLocation);
//            String fine = typedArray.getString(R.styleable.CarmanSwitchPreference_fineLocation);
//            String noti = typedArray.getString(R.styleable.CarmanSwitchPreference_notification);
//            log.i("Attributes: %s, %s, %s", bg, fine, noti);
//        } finally {typedArray.recycle();}
    }

    @Override
    public void onBindViewHolder(@androidx.annotation.NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View switchView = holder.itemView.findViewById(R.id.switchCompat);
        View summaryView = holder.itemView.findViewById(R.id.tv_switch_summary);
        View titleView = holder.itemView.findViewById(R.id.tv_switch_title);

        if(switchView instanceof SwitchCompat) switchCompat = (SwitchCompat) switchView;
        if(summaryView instanceof TextView) switchSummary = (TextView) summaryView;
        if(titleView instanceof TextView) ((TextView)titleView).setText(getTitle());
        switchCompat.setChecked(isChecked());

        if(getKey().equals(PREF_GEOFENCE_NOTI)) setSummaryByPermission();
        else switchSummary.setText((isChecked())? getSummaryOn() : getSummaryOff());

        // EventHandler for clicking holder.itemView, which makes the switch reset and calls
        // setOnCheckedChangeListener.
        holder.itemView.setOnClickListener(v -> switchCompat.setChecked(!isChecked()));

        switchCompat.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if(getKey().equals(PREF_GEOFENCE_NOTI)) setSummaryByPermission();
            else switchSummary.setText((isChecked)? getSummaryOn() : getSummaryOff());

            CarmanSwitchPreference.this.setChecked(isChecked);
            persistBoolean(isChecked);
        });


    }

    private void setSummaryByPermission() {
        final String fineLocation = Manifest.permission.ACCESS_FINE_LOCATION;
        final int deny = PackageManager.PERMISSION_DENIED;

        if(ContextCompat.checkSelfPermission(context, fineLocation) == deny) {
            log.i("fine location permm denied");
            switchSummary.setText(context.getString(R.string.perm_fine_location));

        } else {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                log.i("bg location perm check");
                String bgLocation = Manifest.permission.ACCESS_BACKGROUND_LOCATION;
                if (ContextCompat.checkSelfPermission(context, bgLocation) == deny) {
                    log.i("bg location perm denied");
                    switchSummary.setText(context.getString(R.string.perm_bg_location));

                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        log.i("post noti perm check");
                        final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
                        if (ContextCompat.checkSelfPermission(context, notiPerm) == deny) {
                            switchSummary.setText(context.getString(R.string.rationale_notification));
                        } else switchSummary.setText(R.string.pref_summary_geofence);

                    } else switchSummary.setText(R.string.pref_summary_geofence);
                }
            }
        }
    }
}
