package com.silverback.carman.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;

import com.silverback.carman.R;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.databinding.ViewStationPriceBinding;
import com.silverback.carman.threads.StationFavRunnable;

import java.util.List;

public class OpinetStationPriceView extends OpinetPriceView {

    private ViewStationPriceBinding binding;
    private List<StationFavRunnable.OilPrice> savedPriceList;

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
        binding = ViewStationPriceBinding.inflate(LayoutInflater.from(context), this, true);

        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.OpinetStationPriceView);
        try {
            priceUpColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceUp, 0);
            priceDownColor = ta.getColor(R.styleable.OpinetStationPriceView_stnPriceDown, 0);
        } finally { ta.recycle(); }

    }

    public void addPriceView(String oilCode, FavProviderDao.FirstSetFavorite firstFav) {
        if(firstFav != null) {
            binding.tvFavName.setText(firstFav.favoriteName);
            List<StationFavRunnable.OilPrice> curList = firstFav.convJsonToList(firstFav.oilPrices);
            List<StationFavRunnable.OilPrice> prevList = firstFav.convJsonToList(firstFav.prevPrices);

            for(StationFavRunnable.OilPrice curPrice : curList){
                if(curPrice.getOilCode().matches(oilCode)) {
                    if(prevList == null) {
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

