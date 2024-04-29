package com.silverback.carman.fragments;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.FragmentMainEmptyBinding;
import com.silverback.carman.utils.Constants;

import java.util.Objects;

public class MainEmptyFragment extends Fragment {

    private final MainEmptyCallback callback;
    private FragmentMainEmptyBinding binding;
    private MainActivity.FuelStation fuelStation;
    private boolean isNetworkConnected;
    private String[] gasDefaults, evDefaults;
    private String hydroRadius;
    private String srchRadius;
    private String srchArea;


    public interface MainEmptyCallback {
        void onEmptySpanClick(int requestCode, String preference);
    }

    public MainEmptyFragment(MainEmptyCallback callback) {
        this.callback = callback;
    }

    //@SuppressWarnings("deprecation")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.fuelStation = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)?
                    getArguments().getSerializable("fuelStation", MainActivity.FuelStation.class) :
                    (MainActivity.FuelStation)getArguments().getSerializable("fuelStation");

//            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//                this.fuelStation = getArguments().getSerializable("fuelStation",
//                        MainActivity.FuelStation.class);
//            } else {
//                this.fuelStation = (MainActivity.FuelStation)getArguments()
//                        .getSerializable("fuelStation");
//            }

            this.isNetworkConnected = getArguments().getBoolean("network", true);
            this.gasDefaults = getArguments().getStringArray("gasDefaults");
            this.evDefaults = getArguments().getStringArray("evDefaults");
            this.hydroRadius = getArguments().getString("hydroRadius");
        }

        srchRadius = getString(R.string.main_srch_radius);
        srchArea = getString(R.string.main_ev_area);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentMainEmptyBinding.inflate(inflater, container, false);
        switch (fuelStation) {
            case GAS -> binding.tvEmptyView.setText(getNoGasStationMessage());
            case EV -> binding.tvEmptyView.setText(getNoEvStationMessage());
            case HYDRO -> binding.tvEmptyView.setText(getNoHydroStationMsg());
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
        spannableString.setSpan(new ForegroundColorSpan(Color.RED), 0, gasDefaults[1].length(),
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);


        int start = String.format(msg, gasDefaults[1]).indexOf(srchRadius);
        int end = start + srchRadius.length();
        spannableString.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View view) {
                callback.onEmptySpanClick(Constants.REQ_MAIN_SETTING_GAS, Constants.GAS_SEARCH_RADIUS);
            }
        }, start, end, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        return spannableString;
    }

    private SpannableString getNoEvStationMessage() {
        if(!isNetworkConnected) return getNoNetworkMessage();

        String msg = String.format(getString(R.string.main_no_ev_station), evDefaults[0], srchRadius, srchArea);
        SpannableString ss = new SpannableString(msg);
        ss.setSpan(new ForegroundColorSpan(Color.RED), 0, evDefaults[0].length() + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

        int radiusStart = msg.indexOf(srchRadius);
        int radiusEnd = radiusStart + srchRadius.length();

        int areaStart = msg.indexOf(srchArea);
        int areaEnd = areaStart + srchArea.length();

        try {
            ss.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View view) {
                    callback.onEmptySpanClick(Constants.REQ_MAIN_SETTING_EV, Constants.EV_SEARCH_RADIUS);
                }
            }, radiusStart, radiusEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

            ss.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View view) {
                    callback.onEmptySpanClick(Constants.REQ_MAIN_SETTING_EV, Constants.EV_STN_AREA);
                }
            }, areaStart, areaEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        } catch(IndexOutOfBoundsException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        return ss;
    }

    private SpannableString getNoHydroStationMsg() {
        String radius = String.valueOf(Integer.parseInt(hydroRadius) / 1000);
        String msg = String.format(getString(R.string.main_no_hydro_station), radius, srchRadius);
        SpannableString ss = new SpannableString(msg);
        ss.setSpan(new ForegroundColorSpan(Color.RED), 0, radius.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

        int radiusStart = msg.indexOf(srchRadius);
        int radiusEnd = radiusStart + srchRadius.length();

        ss.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View view) {
                callback.onEmptySpanClick(Constants.REQ_MAIN_SETTING_HYDRO, Constants.HYDRO_SEARCH_RADIUS);

            }
        }, radiusStart, radiusEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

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
