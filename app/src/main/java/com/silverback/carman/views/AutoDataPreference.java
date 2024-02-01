package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.preference.Preference;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class AutoDataPreference extends Preference {

    private static final LoggingHelper log = LoggingHelperFactory.create(AutoDataPreference.class);

    public AutoDataPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.AutoDataPreference, 0, 0);
        try {
//          int titleColor = ta.getColor(R.styleable.AutoDataPreference_textColor, -1);
//          int titleStyle = ta.getInt(R.styleable.AutoDataPreference_textStyle, -1);
//          log.i("title : %s, %s", titleColor, titleStyle);

        } finally { ta.recycle();}
    }

    public void showProgressBar(boolean isVisible) {
        this.setEnabled(!isVisible);
        setWidgetLayoutResource(isVisible? R.layout.view_setting_autodata : 0);
        notifyChanged();
    }
}
