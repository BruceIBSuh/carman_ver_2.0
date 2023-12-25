package com.silverback.carman.viewmodels;

import android.util.SparseArray;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationFavRunnable;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationHydroInfoRunnable;
import com.silverback.carman.threads.StationHydroStnRunnable;
import com.silverback.carman.threads.StationGasInfoRunnable;

import java.util.List;

public class StationViewModel extends ViewModel {

    private MutableLiveData<List<StationGasRunnable.GasStationItem>> stnList;
    private MutableLiveData<SparseArray<StationGasInfoRunnable.Info>> stationInfoList;
    private MutableLiveData<StationFavRunnable.Info> favStationInfo;
    private MutableLiveData<StationGasRunnable.GasStationItem> currentStation;
    private MutableLiveData<List<StationEvRunnable.EvChargerItem>> evStationList;
    private MutableLiveData<List<StationHydroStnRunnable.HydroStationModel>> hydroStationList;
    private MutableLiveData<SparseArray<StationHydroInfoRunnable.HydroInfoModel>> hydroInfoArray;
    private MutableLiveData<String> holidayInfo;
    private MutableLiveData<String> gasExceptionMsg;
    private MutableLiveData<String> evExceptionMsg;
    private MutableLiveData<String> hydroExceptionMsg;

    public MutableLiveData<List<StationGasRunnable.GasStationItem>> getNearStationList() {
        if(stnList == null) stnList = new MutableLiveData<>();
        return stnList;
    }

    public MutableLiveData<StationGasRunnable.GasStationItem> getCurrentStation() {
        if(currentStation == null) {
            currentStation = new MutableLiveData<>();
        }
        return currentStation;
    }

    public MutableLiveData<SparseArray<StationGasInfoRunnable.Info>> getStationInfoArray() {
        if(stationInfoList == null) stationInfoList = new MutableLiveData<>();
        return stationInfoList;
    }

    public MutableLiveData<StationFavRunnable.Info> getFavStationInfo() {
        if(favStationInfo ==  null) favStationInfo = new MutableLiveData<>();
        return favStationInfo;
    }

    public MutableLiveData<List<StationEvRunnable.EvChargerItem>> getEvStationList() {
        if(evStationList == null) evStationList = new MutableLiveData<>();
        return evStationList;
    }

    public MutableLiveData<List<StationHydroStnRunnable.HydroStationModel>> getHydroStationList() {
        if(hydroStationList == null) hydroStationList = new MutableLiveData<>();
        return hydroStationList;
    }

    public MutableLiveData<SparseArray<StationHydroInfoRunnable.HydroInfoModel>> getHydroInfo() {
        if(hydroInfoArray == null) hydroInfoArray = new MutableLiveData<>();
        return hydroInfoArray;
    }

    public MutableLiveData<String> notifyHoliday() {
        if(holidayInfo == null) holidayInfo = new MutableLiveData<>();
        return holidayInfo;
    }

    public MutableLiveData<String> getEvExceptionMessage() {
        if(evExceptionMsg == null) evExceptionMsg = new MutableLiveData<>();
        return evExceptionMsg;
    }

    public MutableLiveData<String> getGasExceptionMessage() {
        if(gasExceptionMsg == null) gasExceptionMsg = new MutableLiveData<>();
        return gasExceptionMsg;
    }

    public MutableLiveData<String> getHydroExceptionMessage() {
        if(hydroExceptionMsg == null) hydroExceptionMsg = new MutableLiveData<>();
        return hydroExceptionMsg;
    }
}
