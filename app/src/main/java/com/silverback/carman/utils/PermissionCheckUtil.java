package com.silverback.carman.utils;

import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.silverback.carman.dialogs.PermBottomSheetDialog;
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

public class PermissionCheckUtil extends AppCompatActivity {

    private static final LoggingHelper log = LoggingHelperFactory.create(PermissionCheckUtil.class);

    private ActivityResultLauncher<String[]> multiLauncher;
    private ActivityResultLauncher<String> singleLauncher;
    private PermBottomSheetDialog bottomSheetDialog;


    private final ActivityResultLauncher<String> launcher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), result -> requestPermCallback());

    public interface PermissionCallback {
        void performAction();
    }

    // Thread-safe Singleton Instance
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

    public void checkRuntimeSinglePerm(FragmentActivity activity, String perm, String rationale,
                                       PermissionCallback callback){
        if(ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();

        } else if(ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
            if(bottomSheetDialog == null) bottomSheetDialog = new PermBottomSheetDialog(rationale);

            FragmentManager fragmentManager = activity.getSupportFragmentManager();
            fragmentManager.setFragmentResultListener("permission", activity, (req, res) -> {
                if(!req.matches("permission")) return;
                if(res.getBoolean("isGranted")) singleLauncher.launch(perm);
            });

            bottomSheetDialog.show(fragmentManager, bottomSheetDialog.getTag());

        } else singleLauncher.launch(perm);
    }

    @RequiresApi(api=Build.VERSION_CODES.S)
    public void checkRuntimeMultiPerm(FragmentActivity activity, String[] perms, String rationale,
                                      PermissionCallback callback) {
        List<String> permList = new ArrayList<>();
        for(String perm : perms) {
            if(ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_DENIED)
                permList.add(perm);
        }

        if(permList.isEmpty()) callback.performAction();
        else {
            for(String perm : permList) {
                if(ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
                    if(bottomSheetDialog == null) bottomSheetDialog = new PermBottomSheetDialog(rationale);

                    FragmentManager fragmentManager = activity.getSupportFragmentManager();
                    fragmentManager.setFragmentResultListener("permission", activity, (req, res) -> {
                        if(!req.matches("permission")) return;
                        if(res.getBoolean("isGranted")) singleLauncher.launch(perm);
                    });
                    bottomSheetDialog.show(fragmentManager, bottomSheetDialog.getTag());
                } else multiLauncher.launch(perms);

                break;
            }
        }
    }


    private void requestPermCallback() {

    }

    private void requestMultiPermCallback() {

    }
}
