package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;

import com.silverback.carman.R;
import com.silverback.carman.databinding.ViewAvgPriceBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.utils.Constants;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.List;

public class OpinetAvgPriceView extends OpinetPriceView {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(OpinetAvgPriceView.class);

    // Objects
    private ViewAvgPriceBinding avgBinding;
    //private WeakReference<View> mThisView;
    private float price;
    private float diff;
    // Fields
    //private int priceUpColor, priceDownColor; //Inherited from OpinetPriceView

    // Constructors of 3 different types. Here, it mainly uses the second one.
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
        //LayoutInflater inflater = (LayoutInflater)getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        //linearLayout = (LinearLayout)inflater.inflate(R.layout.view_avg_price, this, true);
        //LayoutInflater.from(context).inflate(R.layout.view_avg_price, this, true);
        avgBinding = ViewAvgPriceBinding.inflate(LayoutInflater.from(context), this, true);

        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.OpinetAvgPriceView);
        try {
            priceUpColor = typedArray.getColor(R.styleable.OpinetAvgPriceView_avgPriceUp, 0);
            priceDownColor = typedArray.getColor(R.styleable.OpinetAvgPriceView_avgPriceDown, 0);
        } finally {
            typedArray.recycle();
        }
    }

    public void addPriceView(String gasCode){
        File avgFile = new File(getContext().getCacheDir(), Constants.FILE_CACHED_AVG_PRICE);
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
        } catch(IOException | ClassNotFoundException e) { e. printStackTrace();}
    }

    public void addEmptyView() {
        avgBinding.tvAvgPrice.setText("n/a");
    }

    @Override
    protected void onDraw(Canvas canvas) {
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
        /*
        if(mThisView != null) {
            mThisView.clear();
            mThisView = null;
        }

         */

        super.onDetachedFromWindow();
    }
}