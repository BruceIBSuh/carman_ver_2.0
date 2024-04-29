package com.silverback.carman.threads;

import static com.silverback.carman.threads.GeocoderReverseTask.GEOCODER_REVERSE_FAIL;
import static com.silverback.carman.threads.GeocoderReverseTask.GEOCODER_REVERSE_SUCCESS;
import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class GeocoderReverseRunnable implements Runnable {

    private final Context context;
    private final GeocoderMethods geocoderTask;
    private List<Address> addressList;

    interface GeocoderMethods {
        Location getLocation();
        void setGeocoderThread(Thread thread);
        void setAddress(String addrs);
        void setExceptionMsg(String msg);
        void handleGeocoderReverseTask(int state);
    }

    GeocoderReverseRunnable(Context context, GeocoderMethods geocoderTask) {
        this.context = context;
        this.geocoderTask = geocoderTask;
    }

    //@SuppressWarnings("deprecation")
    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        geocoderTask.setGeocoderThread(Thread.currentThread());
        Location location = geocoderTask.getLocation();
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());

        try {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                new Geocoder.GeocodeListener() {
                    @Override
                    public void onGeocode(@NonNull List<Address> list) {
                        Log.d("GeocoderReverse", list.toString());
                        addressList = list;
                        geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 3, this);
                    }
                };
            } else addressList = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 3);

            if(addressList == null || addressList.isEmpty()) return;

            for(Address addrs : addressList) {
                if(addrs != null) {
                    String address = addrs.getAddressLine(0).substring(5);
                    geocoderTask.setAddress(address);
                    geocoderTask.handleGeocoderReverseTask(GEOCODER_REVERSE_SUCCESS);
                    break;
                }
            }

        } catch(IOException  | IllegalArgumentException e) {
            geocoderTask.setExceptionMsg(e.getMessage());
            geocoderTask.handleGeocoderReverseTask(GEOCODER_REVERSE_FAIL);
        }

    }
}
