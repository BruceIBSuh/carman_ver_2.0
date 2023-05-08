package com.silverback.carman.viewmodels;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.silverback.carman.threads.DistrictDownloadRunnable;

import java.util.List;
import java.util.Map;

/**
 * This viewmodel is designed to store and maange UI-related data from Opinet in a lifecycle-concious
 * way. The data will survive confiuguration changs such as screen rotations.
 */
public class OpinetViewModel extends ViewModel {

    private MutableLiveData<Boolean> distCode;
    private MutableLiveData<Boolean> districtPrice;
    private MutableLiveData<List<String>> distGasPriceError;
    private MutableLiveData<Boolean> favoritePrice;
    private MutableLiveData<Map<String, Float>> favoritePriceData;
    private MutableLiveData<List<DistrictDownloadRunnable.Area>> spinnerList;

    public MutableLiveData<Boolean> distCodeComplete() {
        if(distCode == null) distCode = new MutableLiveData<>();
        return distCode;
    }

    public MutableLiveData<Boolean> districtPriceDone() {
        if(districtPrice == null) districtPrice = new MutableLiveData<>();
        return districtPrice;
    }

    public MutableLiveData<List<String>> distGasPriceError() {
        if(distGasPriceError == null) distGasPriceError = new MutableLiveData<>();
        return distGasPriceError;
    }

    //
    public MutableLiveData<Boolean> favoritePriceComplete() {
        if(favoritePrice == null) favoritePrice = new MutableLiveData<>();
        return favoritePrice;
    }

    public MutableLiveData<Map<String, Float>> getFavoritePriceData() {
        if(favoritePriceData == null) favoritePriceData = new MutableLiveData<>();
        return favoritePriceData;
    }

    // DistSpinnerTask notifies ServiceRegisterDialog or SettingSpinnerDlgFragment of receiving
    // the district code list from the internal storage.
    public MutableLiveData<List<DistrictDownloadRunnable.Area>> getSpinnerDataList() {
        if(spinnerList == null) spinnerList = new MutableLiveData<>();
        return spinnerList;
    }
}
