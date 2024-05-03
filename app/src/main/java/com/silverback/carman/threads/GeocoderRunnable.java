package com.silverback.carman.threads;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class GeocoderRunnable implements Runnable {

    private final Context context;
    private final GeocoderMethods geocoderTask;
    private final Location geocoderLocation;

    interface GeocoderMethods {
        void setGeocoderThread(Thread thread);
        void setGeocoderLocation(Location location);
        void setGeocoderException(String msg);
        String getGeocoderAddress();
    }

    GeocoderRunnable(Context context, GeocoderMethods geocoderTask) {
       this.context = context;
       this.geocoderTask = geocoderTask;
       geocoderLocation = new Location("geocoderLocation");
    }

    @SuppressWarnings("deprecation")
    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        geocoderTask.setGeocoderThread(Thread.currentThread());

        String locationName = geocoderTask.getGeocoderAddress();
        Log.d("GeocoderRunnable", locationName);
        Geocoder geocoder = new Geocoder(context, Locale.KOREAN);

        try {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocationName(locationName, 2,  new Geocoder.GeocodeListener(){
                    @Override
                    public void onGeocode(@NonNull List<Address> addresses) {
                        setLocationFromAddress(addresses);
                    }

                    @Override
                    public void onError(@Nullable String errorMessage) {
                        Geocoder.GeocodeListener.super.onError(errorMessage);
                        geocoderTask.setGeocoderException(errorMessage);
                    }
                });

            } else {
                List<Address> addrsList = geocoder.getFromLocationName(locationName, 2);
                setLocationFromAddress(addrsList);
            }

        } catch(IOException e) {
            geocoderTask.setGeocoderException(e.getMessage());
        }
    }

    private void setLocationFromAddress(List<Address> addrsList) {
        if(addrsList == null || addrsList.isEmpty()) return;
        for(Address addrs : addrsList) {
            if(addrs.hasLatitude() && addrs.hasLongitude()) {
                geocoderLocation.setLatitude(addrs.getLatitude());
                geocoderLocation.setLongitude(addrs.getLongitude());
                geocoderTask.setGeocoderLocation(geocoderLocation);
                break;
            }
        }
    }
}
