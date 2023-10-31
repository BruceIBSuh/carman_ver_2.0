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
    private String[] gasDefaults;
    private String evStnArea;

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
            this.evStnArea = getArguments().getString("evStnArea");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentMainEmptyBinding.inflate(inflater, container, false);

        switch(fuelStation) {
            case GAS:
                SpannableString message = getNoGasStationMessage();
                binding.tvEmptyView.setText(message);
                binding.tvEmptyView.setMovementMethod(LinkMovementMethod.getInstance());
                binding.tvEmptyView.setHighlightColor(Color.TRANSPARENT);
                break;
            case EV:
                String msg = String.format(getString(R.string.main_no_ev_station), evStnArea);
                binding.tvEmptyView.setText(msg);
                break;
            case HYDRO:
                break;
        }

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private SpannableString getNoGasStationMessage() {
        SpannableString spannableString;
        if(isNetworkConnected) {
            String msg;
            switch(gasDefaults[0]) {
                case "K015": msg = getString(R.string.main_gas_no_lpg);break;
                case "B034": msg = getString(R.string.main_gas_no_premium);break;
                default: msg = getString(R.string.main_no_station_fetched);break;
            }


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
                }
            }, start, end, Spanned.SPAN_INCLUSIVE_INCLUSIVE);

        } else {
            String message = getString(R.string.errror_no_network);
            spannableString = new SpannableString(message);

            String spanned = getString(R.string.error_index_retry);
            int start = message.indexOf(spanned);
            int end = start + spanned.length();

            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {}
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return spannableString;
    }

}
