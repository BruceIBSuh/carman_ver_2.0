package com.silverback.carman;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Rect;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;
import java.util.Objects;

public abstract class BaseActivity extends AppCompatActivity {

    protected String[] perms = new String[]{
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    protected ConnectivityManager connManager;
    //protected PendingIntent pendingIntent;
    protected PermissionCheckUtil permCheckUtil;
    protected SharedPreferences mSettings;
    protected CarmanDatabase mRoom;
    //protected NetworkBroadcastReceiver.NetworkViewModel networkViewModel;
    protected ConnectivityManager.NetworkCallback networkCallback;
    protected static DecimalFormat df;

    protected String userId;
    protected int autoId;
    protected boolean isNetworkConnected;

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(Build.VERSION.SDK_INT != Build.VERSION_CODES.O_MR1)
            super.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else super.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        mSettings = PreferenceManager.getDefaultSharedPreferences(this);
        //networkViewModel = new ViewModelProvider(this).get(NetworkBroadcastReceiver.NetworkViewModel.class);
        mRoom = CarmanDatabase.getDatabaseInstance(this);
        permCheckUtil = PermissionCheckUtil.getInstance();

        userId = getUserIdFromStorage(this);
        autoId = mSettings.getInt("autoId", 0);

        checkNetworkState();
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        connManager.unregisterNetworkCallback(networkCallback);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            View view = getCurrentFocus();
            if (view instanceof EditText) {
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) event.getRawX(), (int) event.getRawY())) {
                    view.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                }
            }
        }

        return super.dispatchTouchEvent(event);
    }

    public void checkNetworkState() {
        connManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkRequest networkRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build();

//        Intent networkIntent = new Intent(this, NetworkBroadcastReceiver.class);
//        pendingIntent = PendingIntent.getBroadcast(
//                context, 0, networkIntent,
//                PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);


        networkCallback = new ConnectivityManager.NetworkCallback(){
            @Override
            public void onAvailable(@NonNull Network network) {
                super.onAvailable(network);
                isNetworkConnected = true;
            }

            @Override
            public void onLost(@NonNull Network network) {
                super.onLost(network);
                isNetworkConnected = false;
            }
        };

        connManager.registerNetworkCallback(networkRequest, networkCallback);
    }


    public boolean checkNetworkConnected(Context context) {
        ConnectivityManager connManager = (ConnectivityManager)context
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        Network network = connManager.getActiveNetwork();
        if (network == null) return false;

        NetworkCapabilities networkCapa = connManager.getNetworkCapabilities(network);
        return networkCapa != null && (
                networkCapa.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || networkCapa.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                || networkCapa.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                || networkCapa.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)
        );
    }

    public JSONArray getDefaultDistrict() {
        try {
            return new JSONArray(
                    mSettings.getString(Constants.DISTRICT,
                    Arrays.asList(getResources().getStringArray(R.array.default_district)).toString())
            );
        } catch(JSONException e) {
            e.getLocalizedMessage();
            return null;
        }
    }

    public static DecimalFormat getDecimalFormatInstance() {
        if(df == null) {
            df = (DecimalFormat) NumberFormat.getInstance(Locale.KOREAN);
            df.applyPattern("#,###");
            df.setDecimalSeparatorAlwaysShown(false);
        }
        return df;
    }


    public static String formatMilliseconds(String format, long milliseconds) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTimeInMillis(milliseconds);
        SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.getDefault());
        return sdf.format(calendar.getTime());

    }

    public float getActionbarHeight() {
        TypedValue typedValue = new TypedValue();
        if(getTheme().resolveAttribute(android.R.attr.actionBarSize, typedValue, true)) {
            return TypedValue.complexToDimension(typedValue.data, getResources().getDisplayMetrics());
        }
        return -1;
    }

    public String getUserIdFromStorage(Context context) {
        StringBuilder sb = new StringBuilder();
        try (FileInputStream fis = context.openFileInput("userId");
             InputStreamReader isr = new InputStreamReader(fis, StandardCharsets.UTF_8);
             BufferedReader br = new BufferedReader(isr)) {

            String line = br.readLine();
            while (line != null) {
                sb.append(line);
                line = br.readLine();
            }

        } catch(IOException e) {
            e.getLocalizedMessage();
        } finally {userId = sb.toString();}

        return userId;
    }

    public void handleTryCatchError(Exception e) {
        StackTraceElement[] elements = e.getStackTrace();
        for(StackTraceElement element : elements) {
            Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
        }
    }
}
