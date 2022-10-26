package com.silverback.carman.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import org.apache.poi.ss.formula.functions.T;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/*
 * On Android 12 (API level 31) or higher, users can request that your app retrieve only approximate
 * location information, even when your app requests the ACCESS_FINE_LOCATION runtime permission.
 *
 * To handle this potential user behavior, don't request the ACCESS_FINE_LOCATION permission by itself.
 * Instead, request both the ACCESS_FINE_LOCATION permission and the ACCESS_COARSE_LOCATION permission
 * in a single runtime request. If you try to request only ACCESS_FINE_LOCATION, the system ignores the
 * request on some releases of Android 12. If your app targets Android 12 or higher, the system logs
 * the following error message in Logcat:
 * ACCESS_FINE_LOCATION must be requested with ACCESS_COARSE_LOCATION.
 *
 */

public class PermissionCheckUtil extends AppCompatActivity {

    private static final LoggingHelper log = LoggingHelperFactory.create(PermissionCheckUtil.class);

    private ActivityResultLauncher<String[]> reqMultiPermLauncher;
    private ActivityResultLauncher<String> reqSinglePermLauncher;

    public interface PermissionCallback {
        void performAction();
    }

    public PermissionCheckUtil(ActivityResultLauncher<String> singleLauncher,
                               ActivityResultLauncher<String[]> multiLauncher) {

        if(singleLauncher != null) this.reqSinglePermLauncher = singleLauncher;
        if(multiLauncher != null) this.reqMultiPermLauncher = multiLauncher;
    }


    public void checkRuntimePermission(View rootView, String perm, String rationale,
                                       PermissionCallback callback){
        if(ContextCompat.checkSelfPermission(rootView.getContext(), perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)rootView.getContext(), perm)) {
            Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction("OK", v -> reqSinglePermLauncher.launch(perm)).show();
        } else reqSinglePermLauncher.launch(perm);
    }

    @RequiresApi(api=Build.VERSION_CODES.S)
    public void checkRuntimePermission(View rootView, String[] perms, String rationale,
                                       PermissionCallback callback) {
        Context context = rootView.getContext();
        List<String> permList = new ArrayList<>();
        int result;
        for(String perm : perms) {
            result = ContextCompat.checkSelfPermission(context, perm);
            if(result != PackageManager.PERMISSION_GRANTED) permList.add(perm);
        }

        if(permList.isEmpty()) callback.performAction();
        else {
            log.i("show rationale");
            for(String perm : permList) {
                if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)rootView.getContext(), perm)) {
                    Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                            .setAction("OK", v -> reqMultiPermLauncher.launch(perms))
                            .show();
                } else {
                    log.i("move to the setting page");

                    //reqMultiPermLauncher.launch(perms);
                }

                break;
            }
        }
    }

    /*
    private void requestPermCallback(boolean result) {
        this.isGranted = result;
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    private void requestPermCallback(Map<String, Boolean> result) {

    }

     */


}
