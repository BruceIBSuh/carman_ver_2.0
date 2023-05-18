package com.silverback.carman.backgrounds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class NetworkBroadcastReceiver extends BroadcastReceiver {

    private static final LoggingHelper log = LoggingHelperFactory.create(NetworkBroadcastReceiver.class);

    private static NetworkViewModel networkViewModel;

    public NetworkBroadcastReceiver(NetworkViewModel viewModel) {
        networkViewModel = viewModel;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean isDisconnected = intent.getBooleanExtra(ConnectivityManager.EXTRA_NO_CONNECTIVITY, false);
        Data data = new Data.Builder().putBoolean("isDisconnected", isDisconnected).build();
        OneTimeWorkRequest networkRequest = new OneTimeWorkRequest.Builder(NetworkConnection.class)
                .setInputData(data).build();
        WorkManager.getInstance(context).enqueue(networkRequest);
    }


    public static class NetworkConnection extends Worker {
        public NetworkConnection(@NonNull Context context, @NonNull WorkerParameters params) {
            super(context, params);
        }

        @NonNull
        @Override
        public Result doWork() {
            boolean isDisconnected = getInputData().getBoolean("isDisconnected", false);
            networkViewModel.getNetworkLiveData().postValue(isDisconnected);
            return Result.success();
        }

    }

    public static class NetworkViewModel extends ViewModel {
        private MutableLiveData<Boolean> networkLiveData;
        public MutableLiveData<Boolean> getNetworkLiveData() {
            if(networkLiveData == null) networkLiveData = new MutableLiveData<>();
            return networkLiveData;
        }
    }


}
