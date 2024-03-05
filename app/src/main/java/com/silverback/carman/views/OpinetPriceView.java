package com.silverback.carman.views;

import android.content.Context;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import android.widget.TextView;
import androidx.constraintlayout.widget.ConstraintLayout;

public abstract class OpinetPriceView extends ConstraintLayout {

    protected int priceUpColor, priceDownColor;
    public OpinetPriceView(Context context) {
        super(context);
    }
    public OpinetPriceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }
    public OpinetPriceView(Context context, AttributeSet attrs, int defaultStyle) {
        super(context, attrs, defaultStyle);
        getAttributes(context, attrs);
    }

    abstract void getAttributes(Context context, AttributeSet attrs);

    void setColoredTextView(TextView textView, float price, float diff) {
        int colorDiff = (diff > 0)? priceUpColor : priceDownColor;
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        ssb.append(Float.toString(price)).append("(");
        int start = ssb.length();
        ssb.append(Float.toString(diff));
        ssb.setSpan(new ForegroundColorSpan(colorDiff), start, ssb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(")");

        textView.setText(ssb);
    }
}
