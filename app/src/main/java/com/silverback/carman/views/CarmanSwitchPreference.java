package com.silverback.carman.views;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;

import com.silverback.carman.R;
import com.silverback.carman.utils.Constants;

import org.checkerframework.checker.nullness.qual.NonNull;

public class CarmanSwitchPreference extends SwitchPreferenceCompat {

    private final Context context;
    private SwitchCompat switchCompat;
    private TextView switchSummary;

    public CarmanSwitchPreference(@NonNull Context context, @Nullable AttributeSet attributeSet)  {
        super(context, attributeSet);
        this.context = context;
    }

    @Override
    public void onBindViewHolder(@androidx.annotation.NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View switchView = holder.itemView.findViewById(R.id.switchCompat);
        View summaryView = holder.itemView.findViewById(R.id.tv_switch_summary);
        View titleView = holder.itemView.findViewById(R.id.tv_switch_title);

        if(switchView instanceof SwitchCompat) switchCompat = (SwitchCompat) switchView;
        if(summaryView instanceof TextView) switchSummary = (TextView) summaryView;
        if(titleView instanceof TextView) {
            ((TextView)titleView).setTypeface(null, Typeface.NORMAL);
            ((TextView)titleView).setTextColor(Color.BLACK);
            ((TextView)titleView).setText(getTitle());
        }
        switchCompat.setChecked(isChecked());

        if(getKey().equals(Constants.GEOFENCE_SWITCH)) setSummaryByPermission();
        else switchSummary.setText((isChecked())? getSummaryOn() : getSummaryOff());

        holder.itemView.setOnClickListener(v -> switchCompat.setChecked(!isChecked()));

        switchCompat.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if(getKey().equals(Constants.GEOFENCE_SWITCH)) setSummaryByPermission();
            else switchSummary.setText((isChecked)? getSummaryOn() : getSummaryOff());

            CarmanSwitchPreference.this.setChecked(isChecked);
            persistBoolean(isChecked);
        });


    }

    private void setSummaryByPermission() {
        final String fineLocation = Manifest.permission.ACCESS_FINE_LOCATION;
        final int deny = PackageManager.PERMISSION_DENIED;

        if(ContextCompat.checkSelfPermission(context, fineLocation) == deny) {
            switchSummary.setText(context.getString(R.string.perm_fine_location));

        } else {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                String bgLocation = Manifest.permission.ACCESS_BACKGROUND_LOCATION;
                if (ContextCompat.checkSelfPermission(context, bgLocation) == deny) {
                    switchSummary.setText(context.getString(R.string.perm_bg_location));
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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
