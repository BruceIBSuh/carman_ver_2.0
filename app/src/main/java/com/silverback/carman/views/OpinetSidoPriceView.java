package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;

import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewSidoPriceBinding;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.utils.Constants;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.Objects;

public class OpinetSidoPriceView extends OpinetPriceView {

    private ViewSidoPriceBinding sidoBinding;

    public OpinetSidoPriceView(Context context) {
        super(context);
    }
    public OpinetSidoPriceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }
    public OpinetSidoPriceView(Context context, AttributeSet attrs, int defaultStyle) {
        super(context, attrs, defaultStyle);
        getAttributes(context, attrs);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        sidoBinding = ViewSidoPriceBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.OpinetSidoPriceView);
        try {
            priceUpColor = typedArray.getColor(R.styleable.OpinetSidoPriceView_sidoPriceUp, 0);
            priceDownColor = typedArray.getColor(R.styleable.OpinetSidoPriceView_sidoPriceDown, 0);

        } finally { typedArray.recycle(); }
    }

    public void addPriceView(String fuelCode) {
        File sidoFile = new File(getContext().getCacheDir(), Constants.SIDO_PRICE);
        Uri uriSido = Uri.fromFile(sidoFile);
        try(InputStream is = getContext().getContentResolver().openInputStream(uriSido);
            ObjectInputStream ois = new ObjectInputStream(is)){
            Object obj = ois.readObject();
            Iterable<?> itr = (Iterable<?>)obj;
            for(Object sido : itr) {
                GasPriceRunnable.SidoPrice sidoPrice = (GasPriceRunnable.SidoPrice) sido;
                String sidoName = sidoPrice.sidoName;
                sidoBinding.tvSidoName.setText(sidoName);
                if(sidoPrice.prodCd.matches(fuelCode)) {
                    float price = Float.parseFloat(sidoPrice.price);
                    float diff = Float.parseFloat(sidoPrice.diff);
                    setColoredTextView(sidoBinding.tvSidoPrice, price, diff);
                }
            }
        } catch(IOException | ClassNotFoundException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }
}
