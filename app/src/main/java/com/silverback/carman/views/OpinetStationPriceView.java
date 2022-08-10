package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.silverback.carman.R;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.databinding.MainPagerViewStationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.threads.StationFavRunnable;
import com.silverback.carman.utils.Constants;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.List;

/**
 * Custom view extending OpinetPriceView which is an abstract class having setColoredTextView() as
 * an abstract method.
 */
public class OpinetStationPriceView extends OpinetPriceView {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(OpinetStationPriceView.class);

    // UIs
    private FavProviderDao.FirstSetFavorite  favInfo;
    private MainPagerViewStationBinding binding;
    private TextView tvStnName, tvStnPrice;
    private float currentPrice, priceDiff;
    private String stnName;
    private List<StationFavRunnable.OilPrice> savedPriceList;
    private List<StationFavRunnable.OilPrice> currentPriceList;

    // Constructors of 3 different types. Here, it mainly uses the second one.
    public OpinetStationPriceView(Context context) {
        super(context);
    }
    public OpinetStationPriceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
    }
    public OpinetStationPriceView(Context context, AttributeSet attrs, int defaultStyle) {
        super(context, attrs, defaultStyle);
        getAttributes(context, attrs);
    }

    protected void getAttributes(Context context, AttributeSet attrs) {
        LayoutInflater.from(context).inflate(R.layout.main_pager_view_station, this, true);
        //binding = MainPagerViewStationBinding.inflate(LayoutInflater.from(context), this, true);
        this.tvStnName = findViewById(R.id.tv_fav_name);
        this.tvStnPrice = findViewById(R.id.tv_fav_price);

        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.OpinetStationPriceView);
        try {
            priceUpColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceUp, 0);
            priceDownColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceDown, 0);
        } finally {
            ta.recycle();
        }

    }


    public void addPriceView(String fuelCode) {
        /*
        File favFile = new File(getContext().getCacheDir(), Constants.FILE_CACHED_FAV_PRICE);
        Uri uri = Uri.fromFile(favFile);
        try(InputStream is = getContext().getContentResolver().openInputStream(uri);
            ObjectInputStream ois = new ObjectInputStream(is)){
            Object object = ois.readObject();
            String stnName = ((GasPriceRunnable.FavoriteInfo)object).stationName;
            log.i("fav station name: %s", stnName);
            tvStnName.setText(stnName);

            List<GasPriceRunnable.OilPrice> oilPriceList = ((GasPriceRunnable.FavoriteInfo)object).oilPriceList;
            for(GasPriceRunnable.OilPrice oilPrice : oilPriceList) {
                if(oilPrice.oilCode.matches(fuelCode)) {
                    setColoredTextView(tvStnPrice, oilPrice.price, 0);
                    break;
                } else {
                    tvStnPrice.setText("N/A");
                }
            }



        } catch(IOException | ClassNotFoundException e) { e.printStackTrace();}

         */
    }

}

