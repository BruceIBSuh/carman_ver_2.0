package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.TextView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewSigunPriceBinding;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.Opinet;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;

public class OpinetSigunPriceView extends OpinetPriceView {

    // Logging
    //private static final LoggingHelper log = LoggingHelperFactory.create(OpinetSidoPriceView.class);
    // Objects
    private ViewSigunPriceBinding sigunBinding;
    private TextView tvSigunName, tvSigunPrice;
    private float price, diff;
    private String sigunName;

    // Constructors of 3 different types. Here, it mainly uses the second one.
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

    //@SuppressWarnings("ConstantConditions")
    protected void getAttributes(Context context, AttributeSet attrs) {
        //LayoutInflater.from(context).inflate(R.layout.view_sigun_price, this, true);
        sigunBinding = ViewSigunPriceBinding.inflate(LayoutInflater.from(context), this, true);
        //tvSigunName = findViewById(R.id.tv_sigun_name);
        //tvSigunPrice = findViewById(R.id.tv_sigun_price);

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.OpinetSigunPriceView);
        try {
            priceUpColor = typedArray.getColor(R.styleable.OpinetSigunPriceView_sigunPriceUp, 0);
            priceDownColor = typedArray.getColor(R.styleable.OpinetSigunPriceView_sigunPriceDown, 0);
        } finally {
            typedArray.recycle();
        }

    }

    public void addPriceView(String fuelCode) {
        File sigunFile = new File(getContext().getCacheDir(), Constants.FILE_CACHED_SIGUN_PRICE);
        Uri sigunUri = Uri.fromFile(sigunFile);
        try(InputStream is = getContext().getContentResolver().openInputStream(sigunUri);
            ObjectInputStream ois = new ObjectInputStream(is)) {
            Object object = ois.readObject();
            Iterable<?> itr = (Iterable<?>)object;
            for(Object obj : itr) {
                GasPriceRunnable.SigunPrice sigunPrice = (GasPriceRunnable.SigunPrice) obj;
                if(sigunPrice.prodCd.matches(fuelCode)) {
                    sigunName = sigunPrice.sigunName.split("\\s+")[1];
                    price = Float.parseFloat(sigunPrice.price);
                    diff = Float.parseFloat(sigunPrice.diff);
                    sigunBinding.tvSigunName.setText(sigunName);
                    setColoredTextView(sigunBinding.tvSigunPrice, price, diff);
                }
            }
        } catch(IOException | ClassNotFoundException e) { e.printStackTrace();}
    }

    /*
    public float[] getSigunPrice() {
        return new float[]{this.price, this.diff};
    }
    public String getSigunName() {
        return this.sigunName;
    }

     */

}
