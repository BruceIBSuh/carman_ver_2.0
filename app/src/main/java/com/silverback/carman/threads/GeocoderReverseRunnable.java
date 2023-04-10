package com.silverback.carman.threads;

import static com.silverback.carman.threads.GeocoderReverseTask.GEOCODER_REVERSE_FAIL;
import static com.silverback.carman.threads.GeocoderReverseTask.GEOCODER_REVERSE_SUCCESS;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Process;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class GeocoderReverseRunnable implements Runnable {

    private static final LoggingHelper log = LoggingHelperFactory.create(GeocoderReverseRunnable.class);

    // Objects
    private final Context context;
    private final GeocoderMethods geocoderTask;

    interface GeocoderMethods {
        Location getLocation();
        void setGeocoderThread(Thread thread);
        void setAddress(String addrs);
        void setExceptionMsg(String msg);
        void handleGeocoderReverseTask(int state);
    }

    GeocoderReverseRunnable(Context context, GeocoderMethods methods) {
        this.context = context;
        geocoderTask = methods;
    }

    @Override
    public void run() {
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        geocoderTask.setGeocoderThread(Thread.currentThread());
        Location location = geocoderTask.getLocation();
        Geocoder geocoder = new Geocoder(context, Locale.KOREAN);
        List<Address> addressList;
        try {
            addressList = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 3);
            if(addressList == null || addressList.size() == 0) return;
            for(Address addrs : addressList) {
                log.i("reverse geocoder: %s", addrs);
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
