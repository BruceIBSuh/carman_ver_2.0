package com.silverback.carman;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Rect;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.silverback.carman.backgrounds.NetworkBroadcastReceiver;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;

public abstract class BaseActivity extends AppCompatActivity {

    protected String[] perms = new String[]{
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    protected Context context;
    protected ConnectivityManager connManager;
    protected PendingIntent pendingIntent;
    protected PermissionCheckUtil permCheckUtil;
    protected SharedPreferences mSettings;
    protected CarmanDatabase mRoom;
    protected NetworkBroadcastReceiver.NetworkViewModel networkViewModel;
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

        this.context = getApplicationContext();
        mSettings = PreferenceManager.getDefaultSharedPreferences(this);
        networkViewModel = new ViewModelProvider(this).get(NetworkBroadcastReceiver.NetworkViewModel.class);
        mRoom = CarmanDatabase.getDatabaseInstance(this);
        permCheckUtil = PermissionCheckUtil.getInstance();

        userId = getUserIdFromStorage(this);
        autoId = mSettings.getInt("autoId", 0);
        isNetworkConnected = checkNetworkConnected(this);
        checkNetworkState(context);
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        connManager.unregisterNetworkCallback(pendingIntent);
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

    public void checkNetworkState(Context context) {
        NetworkBroadcastReceiver receiver = new NetworkBroadcastReceiver(networkViewModel);
        IntentFilter filter = new IntentFilter();
        filter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED);
        getApplicationContext().registerReceiver(receiver, filter);

        connManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkRequest networkRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build();

        pendingIntent = PendingIntent.getBroadcast(
                getApplicationContext(),
                receiver.hashCode(),
                new Intent(this, NetworkBroadcastReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        connManager.registerNetworkCallback(networkRequest, pendingIntent);

        networkViewModel.getNetworkLiveData().observe(this, isDisconnected ->
                isNetworkConnected = !isDisconnected
        );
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
            e.printStackTrace();
            return null;
        }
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

        } catch(IOException e) {e.printStackTrace();
        } finally {userId = sb.toString();}

        return userId;
    }

    public String getFileFromStorage(File file) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = new FileInputStream(file.getPath());
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            e.printStackTrace();
            return getString(R.string.err_download);
        }
    }

}
