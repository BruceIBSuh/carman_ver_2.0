package com.silverback.carman.viewmodels;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.silverback.carman.threads.DistrictDownloadRunnable;
import java.util.List;

public class OpinetViewModel extends ViewModel {

    private MutableLiveData<Boolean> distCode;
    private MutableLiveData<Boolean> districtPrice;
    private MutableLiveData<List<DistrictDownloadRunnable.Area>> spinnerList;

    public MutableLiveData<Boolean> distCodeComplete() {
        if(distCode == null) distCode = new MutableLiveData<>();
        return distCode;
    }

    public MutableLiveData<Boolean> districtPriceDone() {
        if(districtPrice == null) districtPrice = new MutableLiveData<>();
        return districtPrice;
    }

    public MutableLiveData<List<DistrictDownloadRunnable.Area>> getSpinnerDataList() {
        if(spinnerList == null) spinnerList = new MutableLiveData<>();
        return spinnerList;
    }
}
