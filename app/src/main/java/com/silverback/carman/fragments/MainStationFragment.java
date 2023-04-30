package com.silverback.carman.fragments;

import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;

import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.os.Build;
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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.MainPricePagerAdapter;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.adapters.StationHydroAdapter;
import com.silverback.carman.databinding.FragmentMainStationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationEvTask;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.threads.StationHydroRunnable;
import com.silverback.carman.threads.StationHydroTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.ImageViewModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;
import com.silverback.carman.views.ProgressButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MainStationFragment extends Fragment implements
        StationGasAdapter.OnGasItemClickCallback,
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainStationFragment.class);
    public final String regexEvName = "\\d*\\([\\w\\s]*\\)";

    private FragmentMainStationBinding binding;
    private LocationViewModel locationModel;
    private StationViewModel stationModel;
    private OpinetViewModel opinetModel;
    private ImageViewModel imgModel;

    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;
    private MainPricePagerAdapter mainPricePagerAdapter;

    private Observer<Location> locationObserver;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;

    private List<ProgressButton> progbtnList;
    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evFullList;
    private List<StationHydroRunnable.HydroStationObj> hydroList;
    private List<MainActivity.MultiTypeEvItem> evSimpleList;

    private Location mLastLocation;
    private String[] defaultParams;
    private int progbtnId;
    private String gasCode;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            this.progbtnId = getArguments().getInt("progbtnId");
            this.gasCode = getArguments().getString("gasCode");
            this.defaultParams = getArguments().getStringArray("defaultParams");
            log.i("gas code and params: %s, %s, %s", progbtnId, gasCode, defaultParams);
        }

        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        stationModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);

        gasStationList = new ArrayList<>();
        evFullList = new ArrayList<>();
        evSimpleList = new ArrayList<>();
        hydroList = new ArrayList<>();

        setPermissionLocaiton(progbtnId);

    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentMainStationBinding.inflate(inflater, container, false);

        final int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider2 = new RecyclerItemDecoUtil(Constants.DIV_MAIN_STN_HEIGT, 0, divColor);

        binding.recyclerStation.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.addItemDecoration(divider2);
        binding.recyclerStation.setItemAnimator(new DefaultItemAnimator());


        return binding.getRoot();
    }

    @Override
    public void onEvExpandIconClicked(String name, int position, int count) {

    }

    @Override
    public void onEvItemClicked(int position) {

    }

    @Override
    public void onGasItemClicked(int pos) {

    }

    @Override
    public void onHydroItemClicked(int position) {

    }


    private void setPermissionLocaiton(int buttonId) {
        //progbtnList.get(buttonId).setProgress();

        if(locationTask == null) {
            locationTask = ThreadManager.fetchLocationTask(getContext(), locationModel);
        }

        locationObserver = location -> {
            final MainActivity.FuelStation station = MainActivity.FuelStation.values()[buttonId];
            switch(station) {
                case GAS: locateGasStations(location);break;
                case SERVICE: locateSvcStations(location); break;
                case EV: locateEvStations(location); break;
                case HYDRO: locateHydroStations(location); break;
            }
        };

        locationModel.getLocation().observe(this, locationObserver);
        locationModel.getLocationException().observe(this, exception -> {
            String msg = getString(R.string.general_no_location);
            SpannableString spannableString = new SpannableString(msg);
            binding.tvEmptyview.setText(spannableString.toString());
            //binding.viewFlipper.setDisplayedChild(2);
        });
    }

    private void locateGasStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        gasListAdapter = new StationGasAdapter(this);
        defaultParams[0] = gasCode;

        if(stnGasTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnGasTask = ThreadManager.startGasStationTask(stationModel, location, defaultParams);
            mLastLocation = location;
        }

        stationModel.getNearStationList().observe(this, stnList -> {

            //progbtnList.get(MainActivity.FuelStation.GAS.ordinal()).stopProgress();
            if (stnList != null && stnList.size() > 0) {
                //binding.viewFlipper.setDisplayedChild(1);
                gasStationList = stnList;
                gasListAdapter.setStationList(stnList);
                log.i("gas stations: %s", gasStationList.size());

                //binding.appbar.setExpanded(true, true);
                //binding.fab.setVisibility(View.VISIBLE);
                //infoBoard = 0;
                binding.recyclerStation.setAdapter(gasListAdapter);

            } else {
                log.i("station list null");
                //binding.viewFlipper.setDisplayedChild(2);
                SpannableString spannableMsg = ((MainActivity)requireContext()).getNoStationMessage();
                binding.tvEmptyview.setText(spannableMsg);
                binding.tvEmptyview.setMovementMethod(LinkMovementMethod.getInstance());
                binding.tvEmptyview.setHighlightColor(Color.TRANSPARENT);
                stnGasTask = null;
            }

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId);
        });

        stationModel.getStationInfoArray().observe(this, sparseInfoArray ->
                gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray)
        );

        stationModel.getGasExceptionMessage().observe(this, err -> {
            log.i("near station failed:%s", err);
            stnGasTask = null;
            binding.tvEmptyview.setText(err);
            //binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(MainActivity.FuelStation.GAS.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.GAS.ordinal()).resetProgress();
        });
    }

    private void locateEvStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        //binding.fab.setVisibility(View.GONE);

        evListAdapter = new StationEvAdapter(this);
        if(stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnEvTask = ThreadManager.startEVStationTask(getContext(), stationModel, location);
            mLastLocation = location;
        }

        stationModel.getEvStationList().observe(this, evList -> {
            evFullList.clear();
            evSimpleList.clear();

            //binding.viewFlipper.setDisplayedChild(1);
            //binding.fab.setVisibility(View.VISIBLE);
            evFullList.addAll(evList);
            List<StationEvRunnable.Item> tempList = new ArrayList<>(evList);

            for(int m = 0; m < tempList.size(); m++) {
                log.i("ev station kinddetail: %s", tempList.get(m).kindDetail);
                if(tempList.get(m).kindDetail.matches("C001")) {
                    log.i("Expressway EV Charger: %s", tempList.get(m).busiNm);
                }

                String name = tempList.get(m).statNm.replaceAll(regexEvName, "");
                int cntSame = 1;
                int cntEmpty = 0;
                int cntCharging = 0;

                if(tempList.get(m).stat == 2) cntEmpty++;
                else if(tempList.get(m).stat == 3) cntCharging++;

                for(int n = tempList.size() - 1; n > m; n-- ) {
                    String name2 = tempList.get(n).statNm.replaceAll(regexEvName, "");
                    if(name.matches(name2)) {
                        cntSame++;

                        if(tempList.get(n).stat == 2) cntEmpty++;
                        else if(tempList.get(n).stat == 3) cntCharging++;

                        tempList.remove(n);
                    }
                }

                tempList.get(m).setCntCharger(cntSame);
                tempList.get(m).setCntOpen(cntEmpty);
                tempList.get(m).setCntCharging(cntCharging);
                evSimpleList.add(new MainActivity.MultiTypeEvItem(tempList.get(m), VIEW_COLLAPSED));


            }

            binding.recyclerStation.setHasFixedSize(true);
            binding.recyclerStation.setAdapter(evListAdapter);
            evListAdapter.submitEvList(evSimpleList);

            tempList.clear();

            //infoBoard = 1;
            //binding.appbar.setExpanded(true, true);
            //progbtnList.get(MainActivity.FuelStation.EV.ordinal()).stopProgress();


        });

        stationModel.getEvExceptionMessage().observe(this, err -> {
            stnEvTask = null;
            binding.tvEmptyview.setText(err);
            //binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(MainActivity.FuelStation.EV.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.EV.ordinal()).resetProgress();
        });
    }

    private void locateHydroStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        //if(binding.fab.getVisibility() == View.VISIBLE) binding.fab.setVisibility(View.GONE);

        if(stnHydroTask == null || mLastLocation.distanceTo(location) > 100) {
            stnHydroTask = ThreadManager.startHydroStationTask(getContext(), stationModel, location);
            mLastLocation = location;
        }

        stationModel.getHydroStationList().observe(this, hydro -> {
            if(hydro != null && hydro.size() > 0) {
                hydroList.addAll(hydro);
                hydroAdapter = new StationHydroAdapter(hydro, this);
                binding.recyclerStation.setAdapter(hydroAdapter);
                //binding.viewFlipper.setDisplayedChild(1);
            } //else binding.viewFlipper.setDisplayedChild(2);

            //infoBoard = 0;
            //binding.appbar.setExpanded(true, true);
            //progbtnList.get(MainActivity.FuelStation.HYDRO.ordinal()).stopProgress();
        });

        stationModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            binding.tvEmptyview.setText(err);
            //binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(MainActivity.FuelStation.HYDRO.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.HYDRO.ordinal()).resetProgress();
        });
    }

    private void locateSvcStations(Location location) {
        log.i("Service Stations: %s", location);
    }

    /*
    private SpannableString getNoStationMessage(){
        SpannableString spannableString;
        if(isNetworkConnected) {
            String msg;
            switch(gasCode) {
                case "K015": msg = getString(R.string.main_gas_no_lpg);break;
                case "B034": msg = getString(R.string.main_gas_no_premium);break;
                default: msg = getString(R.string.main_no_station_fetched);break;
            }

            final String radius = defaultParams[1];
            // In case the radius is already set to the maximum value(5000m), no need to change the value.
            if(radius != null && radius.matches("5000")) {
                msg = msg.substring(0, msg.indexOf("\n"));
                return new SpannableString(String.format(msg, radius));
            }

            spannableString = new SpannableString(String.format(msg, radius));
            spannableString.setSpan(new ForegroundColorSpan(Color.RED), 0,
                    Objects.requireNonNull(radius).length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

            String spanned = getString(R.string.main_index_reset);
            int start = String.format(msg, radius).indexOf(spanned);
            int end = start + spanned.length();
            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View view) {
                    int requestCode = Constants.REQUEST_MAIN_SETTING_RADIUS;
                    Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
                    settingIntent.putExtra("caller", requestCode);
                    activityResultLauncher.launch(settingIntent);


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
                    Intent networkIntent = new Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS);
                    activityResultLauncher.launch(networkIntent);
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        //return spannableString;
        return null;
    }

     */

}
