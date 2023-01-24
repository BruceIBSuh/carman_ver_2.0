package com.silverback.carman.utils;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.dialogfragments.PermBottomSheetDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.List;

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

public class PermissionCheckUtil /*extends AppCompatActivity*/ {

    private static final LoggingHelper log = LoggingHelperFactory.create(PermissionCheckUtil.class);

    private ActivityResultLauncher<String[]> multiLauncher;
    private ActivityResultLauncher<String> singleLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private Uri photoUri;

    public interface PermissionCallback {
        void performAction();
    }

    // Singleton
    private PermissionCheckUtil() {}
    private static class LazyHolder {
        private static final PermissionCheckUtil sInstance = new PermissionCheckUtil();
    }
    public static PermissionCheckUtil getInstance() {
        return LazyHolder.sInstance;
    }

    public void setPermissionLauncher(@Nullable ActivityResultLauncher<String> singleLauncher,
                              @Nullable ActivityResultLauncher<String[]> multiLauncher) {

        if (singleLauncher != null) this.singleLauncher = singleLauncher;
        if (multiLauncher != null) this.multiLauncher = multiLauncher;
    }

    public void checkRuntimeSinglePerm(FragmentActivity context, String perm, String rationale,
                                       PermissionCallback callback){

        if(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale(context, perm)) {
            /*
            Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction("OK", v -> singleLauncher.launch(perm)).show();
            */
            PermBottomSheetDialog notiDialog = new PermBottomSheetDialog(rationale);
            FragmentManager fragmentManager = context.getSupportFragmentManager();
            fragmentManager.setFragmentResultListener("permission", context, (req, res) -> {
                if(!req.matches("permission")) return;
                if(res.getBoolean("isGranted")) singleLauncher.launch(perm);
            });
            notiDialog.show(fragmentManager, notiDialog.getTag());

        } else singleLauncher.launch(perm);
    }

    @RequiresApi(api=Build.VERSION_CODES.S)
    public void checkRuntimePerm(View rootView, String[] perms, String rationale,
                                 PermissionCallback callback) {
        final Context context = rootView.getContext();
        List<String> permList = new ArrayList<>();

        for(String perm : perms) {
            if(ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED)
                permList.add(perm);
        }

        if(permList.isEmpty()) callback.performAction();
        else {
            for(String perm : permList) {
                if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)context, perm)) {
                    Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                            .setAction("OK", v -> multiLauncher.launch(perms))
                            .show();
                } else {
                    multiLauncher.launch(perms);
                }

                break;
            }
        }
    }
}
