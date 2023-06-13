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
    //private String switchOnText, switchOffText;
    private boolean isSwitchChecked;
    private String permSummary;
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
        try {} finally {typedArray.recycle();}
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

        isSwitchChecked = this.isChecked();
        switchCompat.setChecked(isSwitchChecked);

        if(getKey().equals(PREF_GEOFENCE_NOTI)) checkGeofencePermState();
        else switchSummary.setText((isSwitchChecked)? getSummaryOn() : getSummaryOff());

        holder.itemView.setOnClickListener(v -> {
            this.isSwitchChecked = !isSwitchChecked;
            switchCompat.setChecked(isSwitchChecked);
        });

        switchCompat.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isSwitchChecked = isChecked;

            if(getKey().equals(PREF_GEOFENCE_NOTI)) checkGeofencePermState();
            else switchSummary.setText((isSwitchChecked)? getSummaryOn() : getSummaryOff());

            log.i("isChecked: %s", isSwitchChecked);
            switchCompat.setChecked(isSwitchChecked);
            CarmanSwitchPreference.this.setChecked(isSwitchChecked);
            persistBoolean(isChecked());
        });


    }

    private void checkGeofencePermState() {
        log.i("checkGeofencePermState");
        final String fineLocation = Manifest.permission.ACCESS_FINE_LOCATION;
        final int deny = PackageManager.PERMISSION_DENIED;

        if(ContextCompat.checkSelfPermission(context, fineLocation) == deny) {
            log.i("fine location permm denied");
            //isSwitchChecked = false;
            switchSummary.setText(context.getString(R.string.perm_fine_location));

        } else {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                log.i("bg location perm check");
                String bgLocation = Manifest.permission.ACCESS_BACKGROUND_LOCATION;
                if(ContextCompat.checkSelfPermission(context, bgLocation) == deny) {
                    log.i("bg location perm denied");
                    //switchCompat.setChecked(false);
                    //isSwitchChecked = false;
                    switchSummary.setText(context.getString(R.string.perm_bg_location));

                } else {
                    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        log.i("post noti perm check");
                        final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
                        if(ContextCompat.checkSelfPermission(context, notiPerm) == deny) {
                            //switchCompat.setChecked(false);
                            //isSwitchChecked = false;
                            switchSummary.setText(context.getString(R.string.rationale_notification));

                        } else {
                            //switchCompat.setChecked(true);
                            //isSwitchChecked = true;
                            switchSummary.setText(R.string.pref_summary_geofence);
                        }

                    } else {
                        //isSwitchChecked = true;
                        switchSummary.setText(R.string.pref_summary_geofence);

                    }
                }

            } else {
                //switchSummary.setText(R.string.pref_summary_geofence);
                //isSwitchChecked = true;
                //permSummary = context.getString(R.string.pref_summary_geofence);
                switchSummary.setText(context.getString(R.string.pref_summary_geofence));
            }

            //switchCompat.setChecked(isSwitchChecked);
            //CarmanSwitchPreference.this.setChecked(isSwitchChecked);
            //persistBoolean(isChecked());
        }
    }
}
