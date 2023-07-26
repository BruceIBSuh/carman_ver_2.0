package com.silverback.carman.utils;

import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.dialogs.PermBottomSheetDialog;
import java.util.ArrayList;
import java.util.List;

public class PermissionCheckUtil {

    private ActivityResultLauncher<String[]> multiLauncher;
    private ActivityResultLauncher<String> singleLauncher;
    private PermBottomSheetDialog bottomSheetDialog;

    public interface PermissionCallback {
        void performAction();
    }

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
            bottomSheetDialog = new PermBottomSheetDialog(rationale);
            FragmentManager fragmentManager = activity.getSupportFragmentManager();
            fragmentManager.setFragmentResultListener("permission", activity, (req, res) -> {
                if(!req.matches("permission")) return;

                if(res.getBoolean("isGranted")) singleLauncher.launch(perm);
                else {
                    if(activity instanceof SettingActivity) {
                        ((SettingActivity)activity).cancelBackgroundLocationPerm();
                    }
                }
            });

            bottomSheetDialog.show(fragmentManager, bottomSheetDialog.getTag());

        } else singleLauncher.launch(perm);
    }

    @RequiresApi(api=Build.VERSION_CODES.S)
    public void checkRuntimeMultiPerm(FragmentActivity activity, String[] perms, String rationale,
                                      PermissionCallback callback) {
        List<String> permList = new ArrayList<>();
        for(String perm : perms) {
            if(ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_DENIED) {
                permList.add(perm);
            }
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

}
