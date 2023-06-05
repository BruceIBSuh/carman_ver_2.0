package com.silverback.carman.fragments;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.databinding.FragmentMainEmptyBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.Objects;

public class MainEmptyFragment extends Fragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainEmptyFragment.class);

    private MainEmptyCallback callback;
    private boolean isNetworkConnected;
    private String[] gasDefaults;
    private int stationId;

    public interface MainEmptyCallback {
        void onSpanClick();
    }

    public MainEmptyFragment(MainEmptyCallback callback) {
        this.callback = callback;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.isNetworkConnected = getArguments().getBoolean("network", true);
            this.gasDefaults = getArguments().getStringArray("gasDefaults");
            this.stationId = getArguments().getInt("stationId", 0);
            log.i("args: %s, %s, %s", isNetworkConnected, gasDefaults, stationId);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        FragmentMainEmptyBinding binding = FragmentMainEmptyBinding.inflate(inflater, container, false);

        SpannableString message = getNoStationMessage();
        binding.tvEmptyView.setText(message);
        binding.tvEmptyView.setMovementMethod(LinkMovementMethod.getInstance());
        binding.tvEmptyView.setHighlightColor(Color.TRANSPARENT);

        return binding.getRoot();

    }

    private SpannableString getNoStationMessage() {
        SpannableString spannableString;
        if(isNetworkConnected) {
            String msg;
            switch(gasDefaults[0]) {
                case "K015": msg = getString(R.string.main_gas_no_lpg);break;
                case "B034": msg = getString(R.string.main_gas_no_premium);break;
                default: msg = getString(R.string.main_no_station_fetched);break;
            }


            // In case the radius is already set to the maximum value(5000m), no need to change the value.
            if(gasDefaults[1].matches("5000")) {
                msg = msg.substring(0, msg.indexOf("\n"));
                return new SpannableString(String.format(msg, gasDefaults[1]));
            }

            spannableString = new SpannableString(String.format(msg, gasDefaults[1]));
            spannableString.setSpan(new ForegroundColorSpan(Color.RED), 0,
                    Objects.requireNonNull(gasDefaults[1]).length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

            String spanned = getString(R.string.main_index_reset);
            int start = String.format(msg, gasDefaults[1]).indexOf(spanned);
            int end = start + spanned.length();
            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View view) {
                    callback.onSpanClick();
                    /*
                    int requestCode = Constants.REQUEST_MAIN_SETTING_RADIUS;
                    Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
                    settingIntent.putExtra("caller", requestCode);
                    activityResultLauncher.launch(settingIntent);

                     */
                }
            }, start, end, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        } else {
            String message = getString(R.string.errror_no_network);
            spannableString = new SpannableString(message);
            // Set the ClickableSpan range.
            String spanned = getString(R.string.error_index_retry);
            int start = message.indexOf(spanned);
            int end = start + spanned.length();

            // Refactor required: move to network setting to check if it turns on.
            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    /*
                    Intent networkIntent = new Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS);
                    activityResultLauncher.launch(networkIntent);

                     */
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return spannableString;

    }

}
