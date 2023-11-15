package com.silverback.carman.viewmodels;

import android.location.Location;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.gms.location.FusedLocationProviderClient;

public class LocationViewModel extends ViewModel {

    private MutableLiveData<Location> location;
    private MutableLiveData<String> address;
    private MutableLiveData<Location> geocoderLocation;
    private MutableLiveData<String> locationException;
    private MutableLiveData<String> geocoderException;

    public MutableLiveData<Location> getLocation() {
        if(location == null) location = new MutableLiveData<>();
        return location;
    }

    public MutableLiveData<String> getLocationException() {
        if(locationException == null) locationException = new MutableLiveData<>();
        return locationException;
    }

    public MutableLiveData<String> getAddress() {
        if(address == null) address = new MutableLiveData<>();
        return address;
    }

    public MutableLiveData<Location> getGeocoderLocation() {
        if(geocoderLocation == null) geocoderLocation = new MutableLiveData<>();
        return geocoderLocation;
    }

    public MutableLiveData<String> getGeocoderException() {
        if(geocoderException == null) geocoderException = new MutableLiveData<>();
        return geocoderException;
    }
}
