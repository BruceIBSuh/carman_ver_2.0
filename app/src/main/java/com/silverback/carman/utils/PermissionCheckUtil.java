package com.silverback.carman.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;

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


    private ActivityResultLauncher<String[]> reqMultiPermLauncher;
    private ActivityResultLauncher<String> reqSinglePermLauncher;
    private ActivityResultLauncher<?> requestPermLaunher;
    private ActivityResultCallback<String[]> activityResultCallback;
    private PermissionCallback permissionCallback;

    private View rootView;
    private boolean isGranted;


    public interface PermissionCallback {
        void performAction();
    }

    public PermissionCheckUtil(ActivityResultLauncher<String> singleLauncher,
                               ActivityResultLauncher<String[]> multiLauncher) {

        if(singleLauncher != null) this.reqSinglePermLauncher = singleLauncher;
        if(multiLauncher != null) this.reqMultiPermLauncher = multiLauncher;
        /*
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            reqMultiPermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);
        } else {
            reqSinglePermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(), this::requestPermCallback);
        }

         */
    }


    public void checkRuntimePermission(View rootView, String perm, String rationale,
                                       PermissionCallback callback){
        this.rootView = rootView;
        Context context = rootView.getContext();

        if(ContextCompat.checkSelfPermission(rootView.getContext(), perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)context, perm)) {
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
            /*
            for(String perm : permList) {
                if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)context, perm)) {
                    Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                            .setAction("OK", v -> reqSinglePermLauncher.launch(perm)).show();
                }
            }

             */

            reqMultiPermLauncher.launch(perms);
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

    public boolean isPermGranted() {
        return isGranted;
    }


}
