package com.silverback.carman.threads;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.ContextCompat;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.utils.Constants;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.List;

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

        File extFileDir;
        String fileName = FirebaseRemoteConfig.getInstance().getString("district_code");
        File[] externalFilesDirs = ContextCompat.getExternalFilesDirs(context.getApplicationContext(), null);

        if(externalFilesDirs.length > 0) extFileDir = externalFilesDirs[0];
        else extFileDir = context.getExternalFilesDir(null);

        File file = new File(extFileDir, fileName);
        Uri uri = Uri.fromFile(file);
        try(//InputStream is = context.getContentResolver().openInputStream(uri);
            InputStream is = new FileInputStream(file);
            ObjectInputStream ois = new ObjectInputStream(is)) {
            Object objList = ois.readObject();
            if(objList instanceof ArrayList<?>) {
                for(Object distcode : (ArrayList<?>)objList) {
                    if(distcode instanceof DistrictDownloadRunnable.Area) {
                        DistrictDownloadRunnable.Area area = (DistrictDownloadRunnable.Area)distcode;
                        if(area.getAreaCd().substring(0, 2).equals(sidoCode)) distCodeList.add(area);
                    }
                }
            }

            task.setSigunCode(distCodeList);
            task.handleDistCodeSpinnerTask(SPINNER_DIST_CODE_COMPLETE);

        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            e.printStackTrace();
            task.handleDistCodeSpinnerTask(SPINNER_DIST_CODE_FAIL);
        }
    }

    private String convertCode(int code) {
        String sidoCode = "01";
        switch(code) {
            case 0: sidoCode = "01"; break; case 1: sidoCode = "02"; break;
            case 2: sidoCode = "03"; break; case 3: sidoCode = "04"; break;
            case 4: sidoCode = "05"; break; case 5: sidoCode = "06"; break;
            case 6: sidoCode = "07"; break; case 7: sidoCode = "08"; break;
            case 8: sidoCode = "09"; break; case 9: sidoCode = "10"; break;
            case 10: sidoCode = "11"; break; case 11: sidoCode = "14"; break;
            case 12: sidoCode = "15"; break; case 13: sidoCode = "16"; break;
            case 14: sidoCode = "17"; break; case 15: sidoCode = "18"; break;
            case 16: sidoCode = "19"; break;
        }

        return sidoCode;
    }
}
