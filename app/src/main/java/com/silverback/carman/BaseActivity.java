package com.silverback.carman;

/*
 * Copyright (c) 2020 UPILSA
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at*
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkRequest;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.backgrounds.NetworkStateWorker;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public abstract class BaseActivity extends AppCompatActivity {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(BaseActivity.class);

    private View rootView;
    protected String userId;
    protected SharedPreferences mSettings;
    protected static DecimalFormat df;

    // Fields
    protected String rationale;
    protected boolean isNetworkConnected;

    // Runtime Permission using RequestPermission contract
    protected ActivityResultLauncher<String> reqSinglePermLauncher;
    protected ActivityResultLauncher<String[]> regMultiPermLauncher;

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Set screen to portrait as indicated with "android:screenOrientation="portrait" in Manifest.xml
        // for each activity. android:screenOrientation is not allowed with Android O_MR1
        if(Build.VERSION.SDK_INT != Build.VERSION_CODES.O_MR1)
            super.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else super.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        // Runtime Permission using RequestPermission contract
        /*
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            regMultiPermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    this::getPermissionResult
            );
        } else {
            reqSinglePermLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    this::getPermissionResult
            );
        }

         */


        mSettings = PreferenceManager.getDefaultSharedPreferences(this);
        isNetworkConnected = isNetworkConnected(this);

        // Get the user id if it is saved in the internal file directory.
        userId = getUserIdFromStorage(this);
    }

    // Clear focus out of any EditText, no matter what is in any child fragments. MotionEvent.ACTION_
    // BUTTON_PRESS should be excluded for scrolling.
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        //if(event.getAction() != MotionEvent.ACTION_BUTTON_PRESS)
        if(event.getAction() == MotionEvent.ACTION_DOWN ){
            View view = getCurrentFocus();
            if(view instanceof EditText) {
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if(!outRect.contains((int)event.getRawX(), (int)event.getRawY())){
                    view.clearFocus();
                    InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }


    // Implemented by checkRuntimePermission callback to check a specific permission.
    public interface PermissionCallback {
        void performAction();
    }

    /*
    public void checkRuntimePermission(View rootView, String perm, String rationale,
                                       PermissionCallback callback){
        this.rootView = rootView;
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            callback.performAction();
        } else if(ActivityCompat.shouldShowRequestPermissionRationale(this, perm)) {
            Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction("OK", v -> reqSinglePermLauncher.launch(perm)).show();
        } else reqSinglePermLauncher.launch(perm);
    }

    public void checkMultiPermissions(View rootView, String[] perms, String rationale,
                                      PermissionCallback callback) {
        this.rootView = rootView;
        regMultiPermLauncher.launch(perms);
    }

    public void getPermissionResult(Boolean isPermitted){
        log.i("getPermissionResult: %s", isPermitted);
        if(isPermitted) return;
        String rationale = getString(R.string.perm_fine_location_detail);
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

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void getPermissionResult(Map<String, Boolean> result) {
        Boolean isFineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
        Boolean isCoarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
        if(isFineGranted != null && isFineGranted) {

        } else if(isCoarseGranted != null && isCoarseGranted){

        } else {

        }
    }

     */


    // Check a state of the network
    public static boolean isNetworkConnected(Context context) {
        ConnectivityManager connManager = (ConnectivityManager)context
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = connManager.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
        //return connManager.isActiveNetworkMetered
        // ();
    }

    public WorkRequest requestNetworkConnectedWork() {
        // WorkManager to check the network connectivity before querying posts from Firestore.
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        return new OneTimeWorkRequest.Builder(NetworkStateWorker.class)
                .setConstraints(constraints)
                .setBackoffCriteria(
                        BackoffPolicy.LINEAR, //BackoffPolicy.Exponential.
                        OneTimeWorkRequest.DEFAULT_BACKOFF_DELAY_MILLIS, // 10 seconds
                        TimeUnit.MILLISECONDS)
                .addTag("postingQuery")
                .build();
    }

    // Get the district name and code from SharedPreferences which saves them as type of JSONString
    // because it cannot contain any array generics.
    public JSONArray getDefaultDistrict() {
        try {
            return new JSONArray(mSettings.getString(Constants.DISTRICT,
                    Arrays.asList(getResources().getStringArray(R.array.default_district)).toString()));
        } catch(JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    // DefaultParams: fuelCode, radius to locate, sorting radius
    public final String[] getNearStationParams() {
        String[] defaultParams = new String[3];
        defaultParams[0] = mSettings.getString(Constants.FUEL, "B027");
        defaultParams[1] = mSettings.getString(Constants.SEARCHING_RADIUS, "2500");
        defaultParams[2] = mSettings.getString(Constants.ORDER, "2");

        return defaultParams;
    }

    public DecimalFormat getDecimalFormat() {
        DecimalFormat df = (DecimalFormat)NumberFormat.getInstance(Locale.getDefault());
        df.applyPattern("#,###");
        df.setDecimalSeparatorAlwaysShown(false);
        return df;
    }

    public static DecimalFormat getDecimalFormatInstance() {
        if(df == null) {
            df = (DecimalFormat) NumberFormat.getInstance(Locale.KOREAN);
            df.applyPattern("#,###");
            df.setDecimalSeparatorAlwaysShown(false);
        }
        return df;
    }


    // Formats date and time with milliseconds
    public static String formatMilliseconds(String format, long milliseconds) {
        //Date date = new Date(milliseconds);
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTimeInMillis(milliseconds);
        SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.getDefault());
        return sdf.format(calendar.getTime());

    }

    public static long parseDateTime(String format, String datetime) {
        SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.getDefault());
        try {
            Date date = sdf.parse(datetime);
            return date != null ? date.getTime() : 0;
        } catch(ParseException e) {
            e.printStackTrace();
        }
        return -1;
    }

    // Check the time interval between the current time and the last update time saved in
    // SharedPreferences under the name of "Constants.OPINET_UPDATE_TIME", and the extra boolean
    // value passed from SettingsActivity that is true when the DistCode has changed,
    // then decide whether to newly update for the opinet price list or not
    // Big Bug here
    public boolean checkPriceUpdate() {
        long currentTime = System.currentTimeMillis();
        long lastUpdate = mSettings.getLong(Constants.OPINET_LAST_UPDATE, 0L);
        log.i("opinet update: %s, %s, %s", currentTime, lastUpdate, currentTime - lastUpdate);
        //return (currentTime - lastUpdate) > Constants.OPINET_UPDATE_INTERVAL;
        return (currentTime - lastUpdate) > 1000;
    }

    // Measures the size of an android attribute based on ?attr/actionBarSize
    public float getActionbarHeight() {
        TypedValue typedValue = new TypedValue();
        if(getTheme().resolveAttribute(android.R.attr.actionBarSize, typedValue, true)) {
            return TypedValue.complexToDimension(typedValue.data, getResources().getDisplayMetrics());
        }
        return -1;
    }

    // Match the gas station with its logo image by the station code.
    public static int getGasStationImage(String name) {
        int resId = -1;
        switch(name) {
            case "SKE": resId = R.drawable.logo_sk; break;
            case "GSC": resId = R.drawable.logo_gs; break;
            case "HDO": resId = R.drawable.logo_hyundai; break;
            case "SOL": resId = R.drawable.logo_soil; break;
            case "RTO": resId = R.drawable.logo_pb; break;
            case "RTX": resId = R.drawable.logo_express; break;
            case "NHO": resId = R.drawable.logo_nonghyup; break;
            case "E1G": resId = R.drawable.logo_e1g; break;
            case "SKG": resId = R.drawable.logo_skg; break;
            case "ETC": resId = R.drawable.logo_anonym; break;
            default: break;
        }

        return resId;
    }


    // The document id with which user data is uploaded to Firestore is used as USER ID. The Firebase
    // Auth id is not used for a security reason. Open and close file is so expensive that BaseActivity
    // opens the file and assign it to "userId" variable which is inherited to other activities.
    // Keep it in mind that the API 7 and above supports file-based encryption(FBE) and Android 10
    // and higher, FBE is required so that the code should be refactored at some time.
    public String getUserIdFromStorage(Context context) {
        //String userId;
        StringBuilder sb = new StringBuilder();
        try (FileInputStream fis = context.openFileInput("userId");
             InputStreamReader isr = new InputStreamReader(fis, StandardCharsets.UTF_8);
             BufferedReader br = new BufferedReader(isr)) {

            String line = br.readLine();
            while (line != null) {
                sb.append(line);
                line = br.readLine();
            }

        } catch (IOException e) {
            e.printStackTrace();
            log.e("failed to read the user id in the storage: %s", e.getLocalizedMessage());
        } finally {
            userId = sb.toString();
        }

        return userId;
    }


    /*
    public class PermCheckUtil {
        public final ActivityResultLauncher<String> requestPermLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

        // Runtime Permission using RequestPermission contract
        private final Context context;
        private final View rootView;
        private final String perm;
        private final String rationale;
        private Snackbar snackbar;
        public boolean isPermitted;

        public PermCheckUtil(View rootView, String perm, String rationale) {
            this.context = rootView.getContext();
            this.rootView = rootView;
            this.perm = perm;
            this.rationale = rationale;
        }

        public void checkRuntimePermission(){
            if(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                log.i("permission granted");
                isPermitted = true;
            } else if(ActivityCompat.shouldShowRequestPermissionRationale((Activity)context, perm)) {
                snackbar = Snackbar.make(rootView, rationale, Snackbar.LENGTH_INDEFINITE);
                snackbar.setAction("OK", v -> requestPermLauncher.launch(perm)).show();
            } else requestPermLauncher.launch(perm);
        }

        private void requestPermCallback(boolean result) {
            if(!result) snackbar.dismiss();

            else {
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
        public boolean getPermissionResult() {
            return isPermitted;
        }
    }


    // To determine which permissions the system has granted to your app, check the return value of
    // your permissions request using Jetpack libraries.(alternatively, may use the platform library.
    @RequiresApi(api = Build.VERSION_CODES.N)
    public class MultiPermsCheckUtil {
        ActivityResultLauncher<String[]> locationPermissionRequest = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

        private Context context;
        private View rootView;
        private String[] perms;

        private Snackbar snackbar;
        public boolean isFineGranted, isCoarseGranted;

        public MultiPermsCheckUtil(View rootView, String[] perms) {
            this.rootView = rootView;
            this.perms = perms;
            //checkRuntimePermission();
        }

        public void checkRuntimePermission(){
            locationPermissionRequest.launch(perms);
        }

        private void requestPermCallback(Map<String, Boolean> result) {
            Boolean fineLocationGranted = result.getOrDefault(
                    Manifest.permission.ACCESS_FINE_LOCATION, false);
            Boolean coarseLocationGranted = result.getOrDefault(
                    Manifest.permission.ACCESS_COARSE_LOCATION, false);
            if (fineLocationGranted != null && fineLocationGranted) {
                isFineGranted = true;
                // Precise location access granted.
            } else if (coarseLocationGranted != null && coarseLocationGranted) {
                isCoarseGranted = true;
                // Only approximate location access granted.
            } else {
                isFineGranted = false;
                isCoarseGranted = false;
                // No location access granted.
            }
        }

        public boolean getPermissionResult() {
            boolean isGranted = isFineGranted && isCoarseGranted;
            log.i("both granted: %s", isGranted);
            return isGranted;
        }
    }
    */

}
