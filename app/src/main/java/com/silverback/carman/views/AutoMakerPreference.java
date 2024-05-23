package com.silverback.carman.views;

import android.content.Context;
import android.util.AttributeSet;
import androidx.preference.ListPreference;
import com.silverback.carman.R;

public class AutoMakerPreference extends ListPreference {

    public AutoMakerPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void showProgressBar(boolean isVisible) {
        this.setEnabled(!isVisible);
        setWidgetLayoutResource(isVisible? R.layout.view_setting_autodata : 0);
        notifyChanged();
    }
}

