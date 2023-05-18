package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class NetworkBroadcastReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(NetworkBroadcastReceiver.class);

    @Override
    public void onReceive(Context context, Intent intent) {
        log.i("NetworkBroadcastReceiver");
        final String action = intent.getAction();
        boolean isDisConnected = intent.getBooleanExtra(ConnectivityManager.EXTRA_NO_CONNECTIVITY, false);
        log.i("Network Receiver: %s, %s", action, isDisConnected);

        Data data = new Data.Builder()
                .putBoolean("isDisconnected", isDisConnected)
                .build();

        OneTimeWorkRequest networkReq = new OneTimeWorkRequest.Builder(NetworkStateCheck.class)
                .setInputData(data)
                .build();
        WorkManager.getInstance(context).enqueue(networkReq);
    }

    public static class NetworkStateCheck extends Worker {

        private Context context;
        private boolean isConnected;

        public NetworkStateCheck(@NonNull Context context, @NonNull WorkerParameters params) {
            super(context, params);
            this.context = context;
        }

        @NonNull
        @Override
        public Result doWork() {
            boolean isDisconnected = getInputData().getBoolean("isDisconnected", true);
            log.i("WorkManager connection state: %s", isDisconnected);
            this.isConnected = !isDisconnected;
            return Result.success();
        }

        // Consider to use LiveData to pass the data to BaseActivity
        public boolean getNetworkConnection() {
            return isConnected;
        }
    }
}
