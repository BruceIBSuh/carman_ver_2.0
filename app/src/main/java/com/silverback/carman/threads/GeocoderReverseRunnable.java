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

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class GeocoderReverseRunnable implements Runnable {

    private final Context context;
    private final GeocoderMethods geocoderTask;
    private List<Address> addrsList;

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
        Geocoder geocoder = new Geocoder(context, Locale.KOREAN);

        try {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 3, addrs -> {
                    this.addrsList = addrs;
                    setAddressByLocation(addrs);
                });

            } else {
                addrsList = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 3);
                setAddressByLocation(addrsList);
            }

        } catch(IOException  | IllegalArgumentException e) {
            geocoderTask.setExceptionMsg(e.getMessage());
            geocoderTask.handleGeocoderReverseTask(GEOCODER_REVERSE_FAIL);
        }

    }

    private void setAddressByLocation(List<Address> addrsList) {
        if(addrsList == null || addrsList.isEmpty()) return;
        for(Address addrs : addrsList) {
            Log.d("AddressList", String.valueOf(addrs));
            if(addrs != null) {
                String address = addrs.getAddressLine(0).substring(5);
                Log.d("Address", addrs.getAdminArea());
                geocoderTask.setAddress(address);
                geocoderTask.handleGeocoderReverseTask(GEOCODER_REVERSE_SUCCESS);
                break;
            }
        }
    }
}
