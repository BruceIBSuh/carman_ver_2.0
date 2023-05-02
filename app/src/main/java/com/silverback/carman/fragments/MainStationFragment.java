package com.silverback.carman.fragments;

import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_EXPANDED;

import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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
import com.silverback.carman.StationMapActivity;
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
import com.silverback.carman.threads.StationInfoRunnable;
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
    public static final String regexEvName = "\\d*\\([\\w\\s]*\\)";

    public enum FuelStation { GAS, SERVICE, EV, HYDRO }
    public enum InfoBoard { GAS, EV }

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
    private List<MultiTypeEvItem> evSimpleList;

    private Location mLastLocation, location;
    private String[] defaultParams;
    private int progbtnId;
    private String gasCode;

    private int prevEvPos = -1;
    private int prevEvCount = -1;
    private boolean bStnOrder = false;

    private boolean isNetworkConnected;

    public static class MultiTypeEvItem {
        StationEvRunnable.Item item;
        int viewType;

        public MultiTypeEvItem(StationEvRunnable.Item item, int viewType) {
            this.item = item;
            this.viewType = viewType;
        }

        public int getViewType() { return viewType;}
        public StationEvRunnable.Item getItem() { return item;}
        public String getItemId() { return item.chgerId;}
        public String getStatId() { return item.statId;}
    }

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::settingActivityResult);

    // Empty constructor
    public MainStationFragment() {}

    public void setGasStationList(List<StationGasRunnable.Item> gasStationList, String gasCode, int btnId) {
        log.i("Gas Stations: %s, %s", gasStationList.size(), gasCode);
        this.gasStationList = gasStationList;
        this.gasCode = gasCode;
        this.progbtnId = btnId;
        gasListAdapter = new StationGasAdapter(this);
    }




    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            this.isNetworkConnected = getArguments().getBoolean("isNetworkConnected");
            this.progbtnId = getArguments().getInt("progbtnId");
            this.gasCode = getArguments().getString("gasCode");
            this.defaultParams = getArguments().getStringArray("defaultParams");
            log.i("gas code and params: %s, %s, %s, %s", isNetworkConnected, progbtnId, gasCode, defaultParams);
        }

        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        stationModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);

        //gasStationList = new ArrayList<>();
        evFullList = new ArrayList<>();
        evSimpleList = new ArrayList<>();
        hydroList = new ArrayList<>();

        //setStationLocation(progbtnId);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        log.i("onCreateView in MainStationFragment");
        binding = FragmentMainStationBinding.inflate(inflater, container, false);
        binding.recyclerStation.setVisibility(View.VISIBLE);

        final int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider2 = new RecyclerItemDecoUtil(Constants.DIV_MAIN_STN_HEIGT, 0, divColor);

        binding.recyclerStation.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.addItemDecoration(divider2);
        binding.recyclerStation.setItemAnimator(new DefaultItemAnimator());

        //binding.stationFab.setOnClickListener(this::onStationFabClick);
        final FuelStation station = FuelStation.values()[progbtnId];
        switch(station) {
            case GAS:
                gasListAdapter.setStationList(gasStationList);
                binding.recyclerStation.setAdapter(gasListAdapter);
                break;

            //case SERVICE: locateSvcStations(location); break;
            //case EV: locateEvStations(location); break;
            //case HYDRO: locateHydroStations(location); break;
            default:break;
        }

        return binding.getRoot();
    }


    // Implement RecyclerViewAdapter.OnRecyclerItemClickListener to indicate the current station
    // in MapActivity
    @Override
    public void onGasItemClicked(int pos) {
        Intent gasIntent = new Intent(getActivity(), StationMapActivity.class);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("gasInfo", gasStationList.get(pos));
        startActivity(gasIntent);
    }

    @Override
    public void onEvItemClicked(int position) {
        Intent evIntent = new Intent(getActivity(), StationMapActivity.class);
        evIntent.putExtra("station", FuelStation.EV.ordinal());

        Bundle evExtra = new Bundle();
        StationEvRunnable.Item evItem = evSimpleList.get(position).getItem();
        evExtra.putDouble("lat", evItem.lat);
        evExtra.putDouble("lng", evItem.lng);

        evExtra.putString("name", evItem.statNm);
        evExtra.putString("addrs", evItem.addr);
        evExtra.putString("company", evItem.busiNm);
        evExtra.putString("phone", evItem.busiCall);
        evExtra.putBoolean("limitYn", evItem.limitYn);
        evExtra.putString("limitDetail", evItem.limitDetail);
        evExtra.putBoolean("parkingFree", evItem.parkingFree);
        evExtra.putString("useTime", evItem.useTime);
        evExtra.putString("location", evItem.location);

        evIntent.putExtras(evExtra);
        startActivity(evIntent);
    }

    @Override
    public void onEvExpandIconClicked(String name, int position, int count) {
        // Collapse an already expanded station item and reset the position if it follows the old
        // position
        if(prevEvPos != -1) {
            try {
                evSimpleList.subList(prevEvPos + 1, prevEvPos + 1 + prevEvCount).clear();
                evListAdapter.submitEvList(evSimpleList);
            } catch(IndexOutOfBoundsException e) { e.printStackTrace();}

            if(prevEvPos == position) {
                prevEvPos = -1;
                return;
            } else if(prevEvPos < position) position -= prevEvCount;
        }

        // Then, expand a new item by adding items with the same name from the full list, the number
        // of which
        int index = 1;
        for(int i = 0; i < evFullList.size(); i++) {
            String name2 = evFullList.get(i).statNm.replaceAll(regexEvName, "");
            if(name.matches(name2)) {
                evSimpleList.add(position + index, new MultiTypeEvItem(evFullList.get(i), VIEW_EXPANDED));
                if(index <= count) index++;
                else break;
            }
        }

        evListAdapter.submitEvList(evSimpleList);
        prevEvPos = position;
        prevEvCount = count;
    }


    @Override
    public void onHydroItemClicked(int position) {
        Intent hydroIntent = new Intent(getActivity(), StationMapActivity.class);
        hydroIntent.putExtra("station", FuelStation.HYDRO.ordinal());

        Bundle hydroBundle = new Bundle();
        StationHydroRunnable.HydroStationObj hydro = hydroList.get(position);
        hydroBundle.putString("name", String.format("%s (%s)", hydro.name, hydro.phone));
        hydroBundle.putString("addrs", hydro.addrs);
        hydroBundle.putDouble("lat", hydro.lat);
        hydroBundle.putDouble("lng", hydro.lng);
        hydroBundle.putString("bizhour", hydro.bizhour);

        hydroIntent.putExtras(hydroBundle);
        startActivity(hydroIntent);
    }

    // With the location permission granted, fetch the current location and invoke each method by
    // the clicked button id.
    /*
    private void setStationLocation(int buttonId) {

        final FuelStation station = FuelStation.values()[buttonId];
        switch(station) {
            case GAS: setGasStations(location);break;
            case SERVICE: locateSvcStations(location); break;
            case EV: locateEvStations(location); break;
            case HYDRO: locateHydroStations(location); break;
        }

        locationModel.getLocation().observe(this, locationObserver);
        locationModel.getLocationException().observe(this, exception -> {
            // Hide the progressbar.
            binding.recyclerStation.setVisibility(View.GONE);

            // Show the textview to read the error message.
            String msg = getString(R.string.general_no_location);
            SpannableString spannableString = new SpannableString(msg);
            binding.tvEmptyview.setText(spannableString.toString());
            binding.tvEmptyview.setVisibility(View.VISIBLE);
        });
    }

     */



    public void setGasStationFacility(SparseArray<StationInfoRunnable.Info> sparseInfoArray) {
        gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray);
    }
    /*
    private void locateGasStation(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        gasListAdapter = new StationGasAdapter(this);
        defaultParams[0] = gasCode;

        if(stnGasTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnGasTask = ThreadManager.startGasStationTask(stationModel, location, defaultParams);
            mLastLocation = location;
        }

        stationModel.getNearStationList().observe(this, stnList -> {
            if (stnList != null && stnList.size() > 0) {
                gasStationList = stnList;
                gasListAdapter.setStationList(stnList);
                binding.recyclerStation.setAdapter(gasListAdapter);

            } else {
                SpannableString spannableMsg = getNoStationMessage();
                binding.tvEmptyview.setText(spannableMsg);
                binding.tvEmptyview.setMovementMethod(LinkMovementMethod.getInstance());
                binding.tvEmptyview.setHighlightColor(Color.TRANSPARENT);
                stnGasTask = null;
            }

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, InfoBoard.GAS.ordinal());
        });

        stationModel.getStationInfoArray().observe(this, sparseInfoArray ->
                gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray)
        );

        stationModel.getGasExceptionMessage().observe(this, err -> {
            stnGasTask = null;
            binding.tvEmptyview.setVisibility(View.VISIBLE);
            binding.tvEmptyview.setText(err);
            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, InfoBoard.GAS.ordinal());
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
            evFullList.addAll(evList);
            List<StationEvRunnable.Item> tempList = new ArrayList<>(evList);

            for(int m = 0; m < tempList.size(); m++) {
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
                evSimpleList.add(new MultiTypeEvItem(tempList.get(m), VIEW_COLLAPSED));
            }

            binding.recyclerStation.setHasFixedSize(true);
            binding.recyclerStation.setAdapter(evListAdapter);
            evListAdapter.submitEvList(evSimpleList);
            tempList.clear();

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, 1);
        });

        stationModel.getEvExceptionMessage().observe(this, err -> {
            stnEvTask = null;
            binding.tvEmptyview.setText(err);

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, InfoBoard.EV.ordinal());

        });
    }

    private void locateHydroStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);

        if(stnHydroTask == null || mLastLocation.distanceTo(location) > 100) {
            stnHydroTask = ThreadManager.startHydroStationTask(getContext(), stationModel, location);
            mLastLocation = location;
        }

        stationModel.getHydroStationList().observe(this, hydro -> {
            if(hydro != null && hydro.size() > 0) {
                hydroList.addAll(hydro);
                hydroAdapter = new StationHydroAdapter(hydro, this);
                binding.recyclerStation.setAdapter(hydroAdapter);
            }

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, -1);
        });

        stationModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            binding.tvEmptyview.setText(err);

            ((MainActivity)requireActivity()).stopProgressButton(progbtnId, -1);
        });
    }

    private void locateSvcStations(Location location) {
        log.i("Service Stations: %s", location);
    }

     */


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
                    Intent settingIntent = new Intent(getActivity(), SettingActivity.class);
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

        return spannableString;
    }

     private void settingActivityResult(ActivityResult result) {

     }

    // Reorder near station list according to the distance/price, which is called from the layout
    // file as well.
    public void onStationFabClick(boolean bStnOrder) {
        gasStationList = gasListAdapter.sortStationList(bStnOrder);
        gasListAdapter.setStationList(gasStationList);
        gasListAdapter.notifyItemRangeChanged(0, gasStationList.size());

        binding.recyclerStation.smoothScrollToPosition(0);
    }


}
