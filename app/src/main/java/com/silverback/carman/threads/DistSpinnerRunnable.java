package com.silverback.carman.threads;

import android.content.Context;
import android.util.Log;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DistSpinnerRunnable implements Runnable {

    static final int SPINNER_DIST_CODE_COMPLETE = 1;
    static final int SPINNER_DIST_CODE_FAIL = -1;

    private final Context context;
    private final DistCodeMethods task;

    public interface DistCodeMethods {
        int getSidoCode();
        void setSigunCode(List<DistrictDownloadRunnable.Area> distCode);
        void setSpinnerDistCodeThread(Thread currentThread);
        void handleDistCodeSpinnerTask(int state);
    }

    DistSpinnerRunnable(Context context, DistCodeMethods task) {
        this.context = context;
        this.task = task;
    }

    @Override
    public void run() {
        task.setSpinnerDistCodeThread(Thread.currentThread());
        int code = task.getSidoCode();

        final String sidoCode = convertCode(code);
        List<DistrictDownloadRunnable.Area> distCodeList = new ArrayList<>();

        String fileName = FirebaseRemoteConfig.getInstance().getString("district_code");

        File file = new File(context.getFilesDir(), fileName);
        try (InputStream is = new FileInputStream(file);
             ObjectInputStream ois = new ObjectInputStream(is)) {

            Object objList = ois.readObject();
            if(objList instanceof ArrayList<?>) {
                for(Object distcode : (ArrayList<?>)objList) {
                    if(distcode instanceof DistrictDownloadRunnable.Area area) {
                        if(area.getAreaCd().substring(0, 2).equals(sidoCode)) distCodeList.add(area);
                    }
                }
            }

            task.setSigunCode(distCodeList);
            task.handleDistCodeSpinnerTask(SPINNER_DIST_CODE_COMPLETE);

        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
            task.handleDistCodeSpinnerTask(SPINNER_DIST_CODE_FAIL);
        }
    }

    private String convertCode(int code) {
        return switch (code) {
            case 1 -> "02";case 2 -> "03";case 3 -> "04";case 4 -> "05";case 5 -> "06";case 6 -> "07";
            case 7 -> "08";case 8 -> "09";case 9 -> "10";case 10 -> "11";case 11 -> "14";case 12 -> "15";
            case 13 -> "16";case 14 -> "17";case 15 -> "18";case 16 -> "19";default -> "01";
        };

    }
}
