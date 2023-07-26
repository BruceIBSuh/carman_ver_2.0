package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.preference.Preference;

import com.silverback.carman.R;

public class AutoDataPreference extends Preference {

    public AutoDataPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);

    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.AutoDataPreference, 0, 0);
        try {}
        finally { ta.recycle();}
    }

    public void showProgressBar(boolean isVisible) {
        this.setEnabled(!isVisible);
        setWidgetLayoutResource(isVisible? R.layout.view_setting_autodata : 0);
        notifyChanged();
    }
}
