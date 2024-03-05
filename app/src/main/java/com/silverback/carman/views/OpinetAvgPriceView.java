package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;

import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewAvgPriceBinding;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.utils.Constants;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.List;
import java.util.Objects;

public class OpinetAvgPriceView extends OpinetPriceView {

    private ViewAvgPriceBinding avgBinding;
    private float price;
    private float diff;

    public OpinetAvgPriceView(Context context) {
        super(context);
    }
    public OpinetAvgPriceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }
    public OpinetAvgPriceView(Context context, AttributeSet attrs, int defaultStyle) {
        super(context, attrs, defaultStyle);
        getAttributes(context, attrs);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        avgBinding = ViewAvgPriceBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.OpinetAvgPriceView);
        try {
            priceUpColor = typedArray.getColor(R.styleable.OpinetAvgPriceView_avgPriceUp, 0);
            priceDownColor = typedArray.getColor(R.styleable.OpinetAvgPriceView_avgPriceDown, 0);
        } finally { typedArray.recycle(); }
    }

    public void addPriceView(String gasCode){
        File avgFile = new File(getContext().getCacheDir(), Constants.AVG_PRICE);
        Uri avgUri = Uri.fromFile(avgFile);
        try(InputStream is = getContext().getContentResolver().openInputStream(avgUri);
            ObjectInputStream ois = new ObjectInputStream(is)){
            List<?> avgPriceList = (List<?>)ois.readObject();
            for(Object avg : avgPriceList) {
                if(((GasPriceRunnable.AvgPrice)avg).prodCd.matches(gasCode)) {
                    this.price = Float.parseFloat(((GasPriceRunnable.AvgPrice)avg).price);
                    this.diff = Float.parseFloat(((GasPriceRunnable.AvgPrice)avg).diff);
                    setColoredTextView(avgBinding.tvAvgPrice, price, diff);
                    break;
                }
            }
        } catch(IOException | ClassNotFoundException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
    }

    public float getAvgGasPrice() {
        return this.price;
    }
    public float getAvgGasDiff() {
        return this.diff;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
    }
}