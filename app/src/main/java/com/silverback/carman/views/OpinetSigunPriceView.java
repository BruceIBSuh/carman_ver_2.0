package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewSigunPriceBinding;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.utils.Constants;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.Objects;

public class OpinetSigunPriceView extends OpinetPriceView {

    private ViewSigunPriceBinding sigunBinding;

    public OpinetSigunPriceView(Context context) {
        super(context);
    }
    public OpinetSigunPriceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }
    public OpinetSigunPriceView(Context context, AttributeSet attrs, int defaultStyle) {
        super(context, attrs, defaultStyle);
        getAttributes(context, attrs);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        sigunBinding = ViewSigunPriceBinding.inflate(LayoutInflater.from(context), this, true);

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.OpinetSigunPriceView);
        try {
            priceUpColor = typedArray.getColor(R.styleable.OpinetSigunPriceView_sigunPriceUp, 0);
            priceDownColor = typedArray.getColor(R.styleable.OpinetSigunPriceView_sigunPriceDown, 0);
        } finally { typedArray.recycle(); }

    }

    public void addPriceView(String fuelCode) {
        File sigunFile = new File(getContext().getCacheDir(), Constants.SIGUN_PRICE);
        Uri sigunUri = Uri.fromFile(sigunFile);
        try(InputStream is = getContext().getContentResolver().openInputStream(sigunUri);
            ObjectInputStream ois = new ObjectInputStream(is)) {
            Object object = ois.readObject();
            Iterable<?> itr = (Iterable<?>)object;
            for(Object obj : itr) {
                GasPriceRunnable.SigunPrice sigunPrice = (GasPriceRunnable.SigunPrice) obj;
                if(sigunPrice.prodCd.matches(fuelCode)) {
                    String sigunName = sigunPrice.sigunName.split("\\s+")[1];
                    float price = Float.parseFloat(sigunPrice.price);
                    float diff = Float.parseFloat(sigunPrice.diff);
                    sigunBinding.tvSigunName.setText(sigunName);
                    setColoredTextView(sigunBinding.tvSigunPrice, price, diff);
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
