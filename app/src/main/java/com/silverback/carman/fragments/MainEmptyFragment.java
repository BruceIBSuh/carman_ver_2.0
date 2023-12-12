package com.silverback.carman.fragments;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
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
import com.silverback.carman.databinding.FragmentMainEmptyBinding;

import java.util.Objects;
import java.util.Set;

public class MainEmptyFragment extends Fragment {

    private final MainEmptyCallback callback;
    private FragmentMainEmptyBinding binding;

    private MainActivity.FuelStation fuelStation;
    private boolean isNetworkConnected;
    private int stationId;
    private String[] gasDefaults, evDefaults;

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
            this.fuelStation = (MainActivity.FuelStation)getArguments().getSerializable("fuelStation");
            this.isNetworkConnected = getArguments().getBoolean("network", true);
            this.stationId = getArguments().getInt("stationId");
            this.gasDefaults = getArguments().getStringArray("gasDefaults");
            this.evDefaults = getArguments().getStringArray("evDefaults");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentMainEmptyBinding.inflate(inflater, container, false);

        switch(fuelStation) {
            case GAS:
                binding.tvEmptyView.setText(getNoGasStationMessage());

                break;
            case EV:
                binding.tvEmptyView.setText(getNoEvStationMessage());
                break;
            case HYDRO:
                binding.tvEmptyView.setText("No Hydro");
                break;
        }

        binding.tvEmptyView.setMovementMethod(LinkMovementMethod.getInstance());
        binding.tvEmptyView.setHighlightColor(Color.TRANSPARENT);

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private SpannableString getNoGasStationMessage() {
        if(!isNetworkConnected) return getNoNetworkMessage();

        String msg = switch (gasDefaults[0]) {
            case "K015" -> getString(R.string.main_gas_no_lpg);
            case "B034" -> getString(R.string.main_gas_no_premium);
            default -> getString(R.string.main_no_station_fetched);
        };

        if(gasDefaults[1].matches("5000")) {
            msg = msg.substring(0, msg.indexOf("\n"));
            return new SpannableString(String.format(msg, gasDefaults[1]));
        }

        SpannableString spannableString = new SpannableString(String.format(msg, gasDefaults[1]));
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
            }
        }, start, end, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        return spannableString;
    }

    private SpannableString getNoEvStationMessage() {
        if(!isNetworkConnected) return getNoNetworkMessage();
        String msg = String.format(getString(R.string.main_no_ev_station), evDefaults[0]);
        SpannableString ss = new SpannableString(msg);
        ss.setSpan(new ForegroundColorSpan(Color.RED), 0,
                Objects.requireNonNull(evDefaults[0]).length() + 1,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        String spannedRadius = getString(R.string.main_index_reset);
        String spannedArea = getString(R.string.main_ev_area);

        int radiusStart = msg.indexOf(spannedRadius);
        int radiusEnd = radiusStart + spannedRadius.length();

        int areaStart = msg.indexOf(spannedArea);
        int areaEnd = areaStart + spannedArea.length();

        ss.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View view) {
                callback.onSpanClick();
            }
        }, radiusStart, radiusEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        ss.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View view) {
                callback.onSpanClick();
            }
        }, areaStart, areaEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        return ss;
    }


    private SpannableString getNoNetworkMessage() {
        String message = getString(R.string.errror_no_network);
        SpannableString spannableString = new SpannableString(message);

        String spanned = getString(R.string.error_index_retry);
        int start = message.indexOf(spanned);
        int end = start + spanned.length();

        spannableString.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {}
        }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        return spannableString;
    }

}
