package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.TextView;

import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.databinding.MainPagerViewStationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationFavRunnable;

import java.util.List;
import java.util.Map;

/**
 * Custom view extending OpinetPriceView which is an abstract class having setColoredTextView() as
 * an abstract method.
 */
public class OpinetStationPriceView extends OpinetPriceView {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(OpinetStationPriceView.class);

    private MainPagerViewStationBinding binding;
    private List<StationFavRunnable.OilPrice> savedPriceList;
    //private CarmanDatabase mRoom;
    //private FavProviderDao.FirstSetFavorite firstFav;
    //private TextView tvStnName, tvStnPrice;
    //private float currentPrice, priceDiff, prevPrice;
    //private String stnName;
    //private List<StationFavRunnable.OilPrice> prevPriceList;
    //private List<StationFavRunnable.OilPrice> curPriceList;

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
        //LayoutInflater.from(context).inflate(R.layout.main_pager_view_station, this, true);
        binding = MainPagerViewStationBinding.inflate(LayoutInflater.from(context), this, true);
        //this.tvStnName = findViewById(R.id.tv_fav_name);
        //this.tvStnPrice = findViewById(R.id.tv_fav_price);

        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.OpinetStationPriceView);
        try {
            priceUpColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceUp, 0);
            priceDownColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceDown, 0);
        } finally {
            ta.recycle();
        }

    }

    public void setSavedPriceList(List<StationFavRunnable.OilPrice> savedPriceList) {
        this.savedPriceList = savedPriceList;
    }

    public void addPriceView(String oilCode, FavProviderDao.FirstSetFavorite firstFav) {
        if(firstFav != null) {
            binding.tvFavName.setText(firstFav.favoriteName);

            List<StationFavRunnable.OilPrice> curList = firstFav.convJsonToPriceList(firstFav.oilPrices);
            List<StationFavRunnable.OilPrice> prevList = firstFav.convJsonToPriceList(firstFav.prevPrices);

            for(StationFavRunnable.OilPrice curPrice : curList){
                if(curPrice.getOilCode().matches(oilCode)) {
                    if(prevList == null) {
                        log.i("previous price list null");
                        setColoredTextView(binding.tvFavPrice, curPrice.getPrice(), 0);
                        break;
                    } else {
                        for(StationFavRunnable.OilPrice prev : prevList) {
                            if(prev.getOilCode().matches(oilCode)) {
                                final int diff = curPrice.getPrice() - prev.getPrice();
                                setColoredTextView(binding.tvFavPrice, curPrice.getPrice(), diff);
                                break;
                            }
                        }
                    }
                    break;
                } else binding.tvFavPrice.setText("N/A");
            }

        } else {
            binding.tvFavName.setText(R.string.main_pricepager_no_favorite);
            binding.tvFavPrice.setText("");
        }

    }

}

