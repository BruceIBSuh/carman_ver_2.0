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
import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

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
    private ActivityResultCallback<String[]> activityResultCallback;
    private PermissionCallback permissionCallback;

    private Activity activity;
    private View rootView;
    private Snackbar snackbar;


    private final String[] perms = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
    };

    public interface PermissionCallback {
        void performAction();
    }


    public PermissionCheckUtil(Activity activity) {
        this.activity = activity;

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            log.i("build version N and above");
            reqMultiPermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    this::getPermissionResult
            );
        } else {
            log.i("build version M and below");
            reqSinglePermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    this::getPermissionResult
            );
        }
    }

    public void checkRuntimePermission(View rootView, String perm, String rationale,
                                       PermissionCallback callback){
        this.rootView = rootView;
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            checkMultiPermissions(rationale, callback);
        } else {
            checkSinglePermission(perm, rationale, callback);
        }
    }


    public void checkSinglePermission(String perm, String rationale,
                                      PermissionCallback callback){
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale(this, perm)) {
            log.i("snackbar shows rationale");
            Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction("OK", v -> reqSinglePermLauncher.launch(perm)).show();
        } else reqSinglePermLauncher.launch(perm);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void checkMultiPermissions(String rationale,
                                      PermissionCallback callback) {
        String[] perms = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };

        if(ContextCompat.checkSelfPermission(this, perms[0]) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale(this, perms[0])) {
            Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction("OK", v -> reqMultiPermLauncher.launch(perms)).show();
        } else reqMultiPermLauncher.launch(perms);

    }

    protected void getPermissionResult(Boolean isPermitted){
        if(isPermitted) return;
        String rationale = getString(R.string.perm_fine_location_detail);
        confirmRationale(rationale);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void getPermissionResult(Map<String, Boolean> result) {
        Boolean isFineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
        Boolean isCoarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
        assert isFineGranted != null;
        assert isCoarseGranted != null;

        if(isFineGranted && isCoarseGranted) return;
        String rationale = getString(R.string.perm_fine_location_detail);
        confirmRationale(rationale);
    }

    private void confirmRationale(String rationale) {
        Snackbar.make(rootView, rationale, Snackbar.LENGTH_LONG).setAction(R.string.confirm, view -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            Uri uri = Uri.fromParts("package", getPackageName(), null);
            intent.setData(uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            //intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            //intent.addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            startActivity(intent);
        }).show();
    }
}
