package com.silverback.carman;

import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_EXPANDED;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.silverback.carman.adapters.MainContentAdapter;
import com.silverback.carman.adapters.MainPricePagerAdapter;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.adapters.StationHydroAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.ActivityMainBinding;
import com.silverback.carman.fragments.FinishAppDialogFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.threads.GasPriceTask;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationEvTask;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.threads.StationHydroRunnable;
import com.silverback.carman.threads.StationHydroTask;
import com.silverback.carman.threads.ThreadManager2;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerDividerUtil;
import com.silverback.carman.viewmodels.ImageViewModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;
import com.silverback.carman.views.ProgressButton;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MainActivity extends BaseActivity implements
        StationGasAdapter.OnGasItemClickCallback,
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener,
        FinishAppDialogFragment.NoticeDialogListener,
        MainContentAdapter.MainContentAdapterListener,
        AdapterView.OnItemSelectedListener {

    private final LoggingHelper log = LoggingHelperFactory.create(MainActivity.class);
    public static final String regexEvName = "\\d*\\([\\w\\s]*\\)";


    private ActivityMainBinding binding;

    private LocationViewModel locationModel;
    private StationViewModel stationModel;
    private ImageViewModel imgModel;
    private OpinetViewModel opinetModel;

    private GasPriceTask gasPriceTask;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;

    private MainContentAdapter mainContentAdapter;
    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;
    private MainPricePagerAdapter mainPricePagerAdapter;

    private Location mLastLocation;


    private ApplyImageResourceUtil imgResUtil;

    // Define Observers
    private Observer<Location> locationObserver;
    //private Observer<List<StationGasRunnable.Item>> gasObserver;
    //private Observer<List<StationEvRunnable.Item>> evObserver;
    //private Observer<List<StationHydroRunnable.HydroStationObj>> hydroObserver;

    // Fields
    private List<ProgressButton> progbtnList;
    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evFullList;
    private List<MultiTypeEvItem> evSimpleList;
    private List<StationHydroRunnable.HydroStationObj> hydroList;
    private String[] arrGasCode, /*arrSidoCode,*/ defaultParams;
    private String gasCode;
    //private boolean isRadiusChanged, isGasTypeChanged, isStnViewOn;
    private boolean bStnOrder = false; // false: distance true:price

    private int infoBoard = 0;
    //private String sidoName;
    private int prevBtnId = -1;
    private int prevEvPos = -1;
    private int prevEvCount = -1;

    // The manual says that registerForActivityResult() is safe to call before a fragment or activity
    // is created
    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), this::getActivityResult);



    // Multi-type recyclerview for Ev stations.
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

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // TEMP CODE TO DELETE EV STATIONS
        //deleteEvStation();

        // Set the toolbar with icon, titile. The OptionsMenu are defined below to override
        // methods.
        setSupportActionBar(binding.toolbar);
        assert getSupportActionBar() != null;
        
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setHomeButtonEnabled(false);
        String title = mSettings.getString(Constants.USER_NAME, "Carman");
        log.i("title: %s", title);
        getSupportActionBar().setTitle(title);

        // Set initial values to fields
        defaultParams = getNearStationParams();// 0:gas type 1:radius 2:order(distance or price)
        arrGasCode = getResources().getStringArray(R.array.spinner_fuel_code);
        //arrSidoCode = getResources().getStringArray(R.array.sido_name);

        // MainContent RecyclerView to display main content feeds
        mainContentAdapter = new MainContentAdapter(MainActivity.this, this);
        final int divColor = getColor(R.color.recyclerDivider);
        RecyclerDividerUtil divider = new RecyclerDividerUtil(Constants.DIVIDER_HEIGHT_MAIN, 0, divColor);
        RecyclerDividerUtil divider2 = new RecyclerDividerUtil(Constants.DIVIDER_HEIGHT_STN, 0, divColor);
        binding.recyclerContents.setAdapter(mainContentAdapter);
        binding.recyclerContents.addItemDecoration(divider);

        // AdapterView(Spinner) to select a gas type.
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                this, R.array.spinner_fuel_name, R.layout.main_spinner_gas);
        spinnerAdapter.setDropDownViewResource(R.layout.main_spinner_dropdown);
        binding.mainTopFrame.spinnerGas.setAdapter(spinnerAdapter);
        setGasSpinnerSelection(defaultParams[0]);

        // Create MainPricePagerAdapter which displays the graphs for the last 3 month total expense
        // and the expense configuration of this month. More pages should be added to analyze the
        // user expense.
        binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
        binding.mainTopFrame.viewpagerPrice.setPageTransformer((page, pos) -> page.setTranslationX(pos * -20));
        mainPricePagerAdapter = new MainPricePagerAdapter(this);
        mainPricePagerAdapter.setFuelCode(defaultParams[0]);
        binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter);
        //binding.mainTopFrame.avgPriceView.addPriceView(defaultParams[0]);

        // Set the station recyclerview
        binding.recyclerStations.setHasFixedSize(true);
        binding.recyclerStations.addItemDecoration(divider2);
        binding.recyclerStations.setItemAnimator(new DefaultItemAnimator());

        // Event Handlers
        binding.appbar.addOnOffsetChangedListener((appbar, offset) -> showMultiInfoBar(offset, infoBoard));
        binding.mainTopFrame.spinnerGas.setOnItemSelectedListener(this);
        binding.recyclerStations.addOnScrollListener(scrollListener);


        // ViewModels
        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        stationModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);

        imgResUtil = new ApplyImageResourceUtil(this);

        // Multi-button tab in the bottom
        progbtnList = new ArrayList<>();
        progbtnList.add(binding.progbtnGas);
        progbtnList.add(binding.progbtnSvc);
        progbtnList.add(binding.progbtnElec);
        progbtnList.add(binding.progbtnHydro);

        // Create gasstation list and the full, imple Ev list
        gasStationList = new ArrayList<>();
        evFullList = new ArrayList<>();
        evSimpleList = new ArrayList<>();
        hydroList = new ArrayList<>();

        String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            log.i("fetch location beforehand");
            locationTask = ThreadManager2.fetchLocationTask(this, locationModel);
        }

        // Show the main content feeds first out of the three flips(content feeds, stations, empty)
        //binding.viewFlipper.setDisplayedChild(0);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Set the user image on the appbar.
        String userImg = mSettings.getString(PREF_USER_IMAGE, null);
        String imgUri = (TextUtils.isEmpty(userImg))?Constants.imgPath + "ic_user_blank_gray":userImg;
        imgResUtil.applyGlideToDrawable(imgUri, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgModel);
        imgModel.getGlideDrawableTarget().observe(this, userImage ->
            Objects.requireNonNull(getSupportActionBar()).setIcon(userImage)
        );

        //binding.mainTopFrame.viewpagerPrice.registerOnPageChangeCallback(pagerCallback);
    }

    @Override
    public void onPause() {
        super.onPause();
        if(gasPriceTask != null) gasPriceTask = null;
        if(locationTask != null) locationTask = null;
        if(stnGasTask != null) stnGasTask = null;
        if(stnEvTask != null) stnEvTask = null;
        if(stnHydroTask != null) stnHydroTask = null;
        //binding.mainTopFrame.viewpagerPrice.unregisterOnPageChangeCallback(pagerCallback);
    }



    @Override
    public void onStop() {
        super.onStop();
        /*
        if(prevBtnId != -1) {
            progbtnList.get(prevBtnId).resetProgress();
            binding.viewFlipper.setDisplayedChild(0);
        }
         */
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_options_main, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Resource Id will be non final by default in Android Gradle Plugin 8.0. Avoid using them
        // in switch-case statement.
        if(item.getItemId() == R.id.action_garage) {
            Intent expenseIntent = new Intent(this, ExpenseActivity.class);
            expenseIntent.putExtra("userId", userId);
            expenseIntent.putExtra("caller", Constants.REQUEST_MAIN_EXPENSE_TOTAL);
            activityResultLauncher.launch(expenseIntent);

        } else if(item.getItemId() == R.id.action_board) {
            Intent boardIntent = new Intent(this, BoardActivity.class);
            //startActivity(new Intent(this, BoardActivity.class));
            activityResultLauncher.launch(boardIntent);

        } else if(item.getItemId() == R.id.action_login) {
            log.i("login process required");

        } else if(item.getItemId() == R.id.action_setting) {
            Intent settingIntent = new Intent(this, SettingActivity.class);
            settingIntent.putExtra("caller", Constants.REQUEST_MAIN_SETTING_GENERAL);
            activityResultLauncher.launch(settingIntent);
        }

        return true;
    }

    // Implement AdapterView(Spinner).OnItemSelectedListener to make the spinner-selecting gas code
    // interact with the price viewpager, gas station recyclerview and info bar.
    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        gasCode = (defaultParams[0].matches(arrGasCode[pos]))? defaultParams[0] : arrGasCode[pos];
        binding.mainTopFrame.avgPriceView.addPriceView(gasCode);
        mainPricePagerAdapter.setFuelCode(gasCode);
        mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount(), gasCode);

        // As far as the near-station recyclerview is in the foreground, update the price info with
        // a new gas selected. refactor required: any station with a selected gas type does not
        // exist, indicate it in the view.
        if(binding.recyclerStations.getVisibility() == View.VISIBLE) {
            defaultParams[0] = gasCode;
            stnGasTask = ThreadManager2.startGasStationTask(stationModel, mLastLocation, defaultParams);
        }

        // Update the multi-info bar with a new oil code.
        createGasInfoBar();
    }
    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}

    // Implement FinishAppDialogFragment.NoticeDialogListener interface ;
    @Override
    public void onDialogPositiveClick(DialogFragment dialog) {
        File cacheDir = getCacheDir();
        if(cacheDir.exists() && checkPriceUpdate()) {
            for(File file : Objects.requireNonNull(cacheDir.listFiles())) {
                if(file.delete()) log.i("file deleted: %s", file.getPath());
            }
        }
        if(CarmanDatabase.getDatabaseInstance(this) != null) CarmanDatabase.destroyInstance();
        finishAffinity();
    }

    @Override
    public void onDialogNegativeClick(DialogFragment dialog) {}

    @Override
    public void onBackPressed() {
        FinishAppDialogFragment endDialog = new FinishAppDialogFragment();
        endDialog.show(getSupportFragmentManager(), "endDialog");
    }

    // Implement RecyclerViewAdapter.OnRecyclerItemClickListener to indicate the current station
    // in MapActivity
    @Override
    public void onGasItemClicked(int pos) {
        Intent gasIntent = new Intent(this, StationMapActivity.class);
        gasIntent.putExtra("station", 0);
        gasIntent.putExtra("gasInfo", (Parcelable)gasStationList.get(pos));
        startActivity(gasIntent);
    }

    @Override
    public void onEvItemClicked(int position) {
        Intent evIntent = new Intent(this, StationMapActivity.class);
        evIntent.putExtra("station", 2);

        Bundle evExtra = new Bundle();
        StationEvRunnable.Item evItem = evSimpleList.get(position).getItem();
        evExtra.putDouble("lat", evItem.lat);
        evExtra.putDouble("lng", evItem.lng);
        evExtra.putString("name", evItem.statNm);
        evExtra.putString("addrs", evItem.addr);
        evExtra.putString("company", String.format("%s(%s)", evItem.busiNm, evItem.busiCall));
        evExtra.putBoolean("limitYn", evItem.limitYn);
        evExtra.putString("limitDetail", evItem.limitDetail);
        evExtra.putBoolean("parkingFree", evItem.parkingFree);
        evExtra.putString("location", evItem.location);

        evIntent.putExtras(evExtra);
        startActivity(evIntent);
    }

    // Implement StationEvAdapter.OnEvItemClickListener for expanding all chargers in the station.
    // Any sub items already expanded should be clcosed at first, then expand new sub items.
    // SubItems has a different view type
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
                log.i("output: %s", evFullList.get(i).output);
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
        Intent hydroIntent = new Intent(this, StationMapActivity.class);
        hydroIntent.putExtra("station", 3);

        Bundle hydroBundle = new Bundle();
        StationHydroRunnable.HydroStationObj hydro = hydroList.get(position);
        hydroBundle.putString("name", hydro.name);
        hydroBundle.putString("addrs", hydro.addrs);
        hydroBundle.putDouble("lat", hydro.lat);
        hydroBundle.putDouble("lng", hydro.lng);
        hydroBundle.putString("phone", hydro.phone);

        hydroIntent.putExtras(hydroBundle);
        startActivity(hydroIntent);
    }


    // Implement MainContentAdapter.MainContentAdapterListener for the buttons defined in the
    // notification and the postings feed.
    @Override
    public void onClickPostingIcon(int category) {
        Intent boardIntent = new Intent(this, BoardActivity.class);
        boardIntent.putExtra("category", category);
        startActivity(boardIntent);
    }


    // Implement the abstract callback method of ActivityResultLauncher to check the location
    // permissiion, which is invoked in checkRuntimePermission(). Both methods are defined in
    // BaseActivity.
    @Override
    public void getPermissionResult(Boolean isLocationPermitted) {
        log.i("permission oil");
        //progbtnList.get(prevBtnId).resetProgress();
        //if(isLocationPermitted) locateStations(prevBtnId);
    }

    // Implement the abstract class of ViewPager2.OnPageChangeCallback to listen to the viewpager
    // changing a page.
    /*
    private final ViewPager2.OnPageChangeCallback pagerCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            super.onPageSelected(position);
            log.i("page: %s", position);
        }
    };

     */

    // Scale the size of the fab as the station recyclerview scrolls up and down.
    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            //if (dy > 0 || dy < 0 && binding.fabStation.isShown()) binding.fabStation.hide();
            super.onScrolled(recyclerView, dx, dy);
        }
        @Override
        public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
            /*
            if (newState == RecyclerView.SCROLL_STATE_IDLE){
                //binding.fabStation.show();
            }
             */
            super.onScrollStateChanged(recyclerView, newState);
        }
    };

    // Reset the default fuel code
    private void setGasSpinnerSelection(String gasCode) {
        log.i("set gas spinner: %s, %s", gasCode, arrGasCode.length);
        for(int i = 0; i < arrGasCode.length; i++) {
            if(arrGasCode[i].matches(gasCode)) {
                binding.mainTopFrame.spinnerGas.setSelection(i);
                this.gasCode = arrGasCode[i];
                break;
            }
        }
    }

    // Invoked by the appbar OnOffsetChangeListener to show the info bar when the appbar collapses.
    private void showMultiInfoBar(int offset, int childView) {
        binding.viewSwitcher.setDisplayedChild(childView);
        if(Math.abs(offset) == binding.appbar.getTotalScrollRange()) {
            binding.viewSwitcher.setVisibility(View.VISIBLE);
            ObjectAnimator anim = ObjectAnimator.ofFloat(binding.viewSwitcher, "alpha", 0, 1);
            anim.setDuration(250);
            anim.start();
        } else binding.viewSwitcher.setVisibility(View.GONE);
    }

    // Invoked by clicking any ProgressButton, the event listener of which is defined in the custom
    // view of ProgressButton class.
    public void locateStations(int currentBtnId){
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();
        if(prevBtnId == currentBtnId) {
            binding.viewFlipper.setDisplayedChild(0);
            binding.fab.setVisibility(View.GONE);

            binding.appbar.setExpanded(true, true);
            infoBoard = 0;
            prevBtnId = -1;
            return;

        } else prevBtnId = currentBtnId;

        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        final String rationale = "permission required to use Fine Location";
        checkRuntimePermission(binding.getRoot(), perm, rationale,  () -> {
            progbtnList.get(currentBtnId).setProgress();
            if(locationTask == null) locationTask = ThreadManager2.fetchLocationTask(this, locationModel);
            else log.i("alread fetched location");

            locationObserver = location -> {
                if(mLastLocation == null) mLastLocation = location;
                switch(currentBtnId) {
                    case 0: locateGasStations(location); break;
                    case 1: locateSvcStations(location); break;
                    case 2: locateEvStations(location); break;
                    case 3: locateHydroStations(location); break;
                }
            };

            locationModel.getLocation().observe(this, locationObserver);
            locationModel.getLocationException().observe(this, exception -> {
                log.i("Exception occurred while fetching location");
                String msg = getString(R.string.general_no_location);
                SpannableString spannableString = new SpannableString(msg);
                binding.tvEmptyview.setText(spannableString.toString());
                binding.viewFlipper.setDisplayedChild(2);
            });
        });
    }



    private void locateGasStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        gasListAdapter = new StationGasAdapter(this);

        defaultParams[0] = gasCode;
        if(stnGasTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnGasTask = ThreadManager2.startGasStationTask(stationModel, location, defaultParams);
            mLastLocation = location;
        }

        stationModel.getNearStationList().observe(this, stnList -> {
            if (stnList != null && stnList.size() > 0) {
                gasStationList = stnList;
                gasListAdapter.setStationList(stnList);

                binding.viewFlipper.setDisplayedChild(1);
                progbtnList.get(0).stopProgress();
                binding.appbar.setExpanded(true, true);
                binding.fab.setVisibility(View.VISIBLE);
                infoBoard = 0;

                binding.recyclerStations.setAdapter(gasListAdapter);
            } else {
                binding.viewFlipper.setDisplayedChild(2);
                progbtnList.get(0).resetProgress();
            }

            //isRadiusChanged = false;
            //isGasTypeChanged = false;

        });

        stationModel.getStationInfoArray().observe(this, sparseInfoArray ->
            gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray)
        );

        stationModel.getGasExceptionMessage().observe(this, msg -> {
            String message = "Failed to fetch stations";
            binding.tvEmptyview.setText(message);
            binding.viewFlipper.setDisplayedChild(2);

            progbtnList.get(0).resetProgress();
            prevBtnId = -1;
        });
    }

    private void locateEvStations(Location location) {
        log.i("Locate EV Stations");
        locationModel.getLocation().removeObserver(locationObserver);
        if(binding.fab.getVisibility() == View.VISIBLE)
            binding.fab.setVisibility(View.GONE);

        evListAdapter = new StationEvAdapter(this);
        if(stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            log.i("ev task get started");
            stnEvTask = ThreadManager2.startEVStationTask(this, stationModel, location);
            mLastLocation = location;
        }

        stationModel.getEvStationList().observe(this, evList -> {
            log.i("new ev lsit fetched:%s", evList.size());
            evFullList.clear();
            evSimpleList.clear();

            evFullList.addAll(evList);
            List<StationEvRunnable.Item> tempList = new ArrayList<>(evList);

            if(evList.size() > 0) {
                for(int m = 0; m < tempList.size(); m++) {
                    String name = tempList.get(m).statNm.replaceAll(regexEvName, "");
                    int cntSame = 1;
                    int cntOpen = 0;
                    int cntCharging = 0;

                    if(tempList.get(m).stat == 2) cntOpen++;
                    else if(tempList.get(m).stat == 3) cntCharging++;

                    for(int n = tempList.size() - 1; n > m; n-- ) {
                        String name2 = tempList.get(n).statNm.replaceAll(regexEvName, "");
                        if(name.matches(name2)) {
                            cntSame++;

                            if(tempList.get(n).stat == 2) cntOpen++;
                            else if(tempList.get(n).stat == 3) cntCharging++;

                            tempList.remove(n);
                        }
                    }

                    tempList.get(m).setCntCharger(cntSame);
                    tempList.get(m).setCntOpen(cntOpen);
                    tempList.get(m).setCntCharging(cntCharging);
                    evSimpleList.add(new MultiTypeEvItem(tempList.get(m), VIEW_COLLAPSED));
                }

                binding.recyclerStations.setHasFixedSize(true);
                binding.recyclerStations.setAdapter(evListAdapter);
                evListAdapter.submitEvList(evSimpleList);
                binding.viewFlipper.setDisplayedChild(1);

            } else {
                log.i("no ev list fetched");
                binding.viewFlipper.setDisplayedChild(2);
            }

            tempList.clear();

            infoBoard = 1;
            binding.appbar.setExpanded(true, true);
            progbtnList.get(2).stopProgress();
        });

        stationModel.getEvExceptionMessage().observe(this, err -> {
            stnEvTask.getCurrentThread().interrupt();
            stnEvTask = null;

            binding.tvEmptyview.setText(err);
            binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(2).stopProgress();

            //.prevBtnId = -1;
            //progbtnList.get(2).resetProgress();
        });
    }

    private void locateHydroStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        if(binding.fab.getVisibility() == View.VISIBLE)
            binding.fab.setVisibility(View.GONE);

        if(stnHydroTask == null || mLastLocation.distanceTo(location) > 100) {
            stnHydroTask = ThreadManager2.startHydroStationTask(this, stationModel, location);
            mLastLocation = location;
        }
        stationModel.getHydroStationList().observe(this, hydro -> {
            if(hydro != null && hydro.size() > 0) {
                hydroList.addAll(hydro);
                hydroAdapter = new StationHydroAdapter(hydro, this);
                binding.recyclerStations.setAdapter(hydroAdapter);
                binding.viewFlipper.setDisplayedChild(1);
            } else binding.viewFlipper.setDisplayedChild(2);

            infoBoard = 0;
            binding.appbar.setExpanded(true, true);
            progbtnList.get(3).stopProgress();
        });

        stationModel.getHydroExceptionMessage().observe(this, err -> {
            log.e("exception in Hydro");
            binding.tvEmptyview.setText(err);
            binding.viewFlipper.setDisplayedChild(2);

            prevBtnId = -1;
            progbtnList.get(3).resetProgress();
        });
    }

    private void locateSvcStations(Location location) {
        log.i("Service Stations: %s", location);
    }

    // Reorder near station list according to the distance/price, which is called from the layout
    // file as well.
    public void onStationFabClick(View view) {
        bStnOrder = !bStnOrder;
        // Switch the FAB background.
        int res = (bStnOrder) ? R.drawable.bg_location : R.drawable.bg_currency_won;
        binding.fab.setImageDrawable(ContextCompat.getDrawable(this, res));

        gasStationList = gasListAdapter.sortStationList(bStnOrder);
        gasListAdapter.setStationList(gasStationList);
        gasListAdapter.notifyItemRangeChanged(0, gasStationList.size());
        //gasListAdapter.submitGasList(gasStationList);

        binding.appbar.setExpanded(true, true);
        binding.recyclerStations.smoothScrollToPosition(0);
    }

    private SpannableString handleStationListException(){
        SpannableString spannableString;
        if(isNetworkConnected) {
            String msg = getString(R.string.main_no_station_fetched);
            String radius = defaultParams[1];
            // In case the radius is already set to the maximum value(5000m), no need to change the value.
            if(radius != null && radius.matches("5000")) {
                msg = msg.substring(0, msg.indexOf("\n"));
                return new SpannableString(defaultParams[1] + msg);
            }

            String format = String.format("%s%s", radius, msg);

            spannableString = new SpannableString(format);
            spannableString.setSpan(
                    new ForegroundColorSpan(Color.RED), 0,
                    Objects.requireNonNull(radius).length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

            // Set the ClickableSpan range
            String spanned = getString(R.string.main_index_reset);
            int start = format.indexOf(spanned);
            int end = start + spanned.length();

            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
                    activityResultLauncher.launch(settingIntent);
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);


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



    // Get the price info saved in the cache and show them in the price bar.
    private void createGasInfoBar() {
        // Display the average price in the gas status bar.
        float avgPrice = binding.mainTopFrame.avgPriceView.getAvgGasPrice();
        float avgDiff = binding.mainTopFrame.avgPriceView.getAvgGasDiff();
        String value = String.format("%s (%s)", avgPrice, avgDiff);
        binding.gasStatus.tvCollapsedAvgPrice.setText(value);
        //binding.mainTopFrame.avgPriceView.setColoredTextView(avgView, avgPrice, avgDiff);

        /*
        MainPricePagerFragment fragment = mainPricePagerAdapter.getPagerFragment();
        TextView sidoView = binding.gasStatus.tvCollapsedSidoPrice;
        float[] sidoPrice = fragment.getBinding().sidoPriceView.getSidoGasPrice();
        String sidoName = fragment.getBinding().sidoPriceView.getSidoName();
        binding.gasStatus.tvCollapsedSido.setText(sidoName);
        fragment.getBinding().sidoPriceView.setColoredTextView(sidoView, sidoPrice[0], sidoPrice[1]);

        TextView sigunView = binding.gasStatus.tvCollapsedSigunPrice;
        String sigunName = fragment.getBinding().sigunPriceView.getSigunName();
        float[] sigunPrice = fragment.getBinding().sigunPriceView.getSigunPrice();
        binding.gasStatus.tvCollapsedSigun.setText(sigunName);
        fragment.getBinding().sigunPriceView.setColoredTextView(sigunView, sigunPrice[0], sigunPrice[1]);
        */

        final String[] arrFile = {Constants.FILE_CACHED_SIDO_PRICE, Constants.FILE_CACHED_SIGUN_PRICE };
        for(String fName : arrFile) {
            File file = new File(getCacheDir(), fName);
            Uri uri = Uri.fromFile(file);
            try (InputStream is = getContentResolver().openInputStream(uri);
                 ObjectInputStream ois = new ObjectInputStream(is)) {
                Object obj = ois.readObject();
                Iterable<?> itr = (Iterable<?>) obj;
                for (Object x : itr) {
                    switch (fName) {
                        case Constants.FILE_CACHED_SIDO_PRICE:
                            GasPriceRunnable.SidoPrice sido = (GasPriceRunnable.SidoPrice) x;
                            if (sido.prodCd.matches(gasCode)) {
                                binding.gasStatus.tvCollapsedSido.setText(sido.sidoName);
                                String priceDiff = String.format("%s (%s)", sido.price, sido.diff);
                                binding.gasStatus.tvCollapsedSidoPrice.setText(priceDiff);
                            }
                            break;

                        case Constants.FILE_CACHED_SIGUN_PRICE:
                            GasPriceRunnable.SigunPrice sigun = (GasPriceRunnable.SigunPrice) x;
                            if (sigun.prodCd.matches(gasCode)) {
                                String name = sigun.sigunName.split("\\s+")[1];
                                String priceDiff = String.format("%s (%s)", sigun.price, sigun.diff);
                                binding.gasStatus.tvCollapsedSigun.setText(name);
                                binding.gasStatus.tvCollapsedSigunPrice.setText(priceDiff);
                            }
                            break;
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
    }

    // Implement ActivityResultCallback<Intent> defined as a param in registerForActivityResult.
    private void getActivityResult(ActivityResult result) {
        log.i("activity oil");

        // Initialize the activity w/ the content in the foreground.
        binding.mainTopFrame.viewpagerPrice.setCurrentItem(0, true);
        binding.fab.setVisibility(View.GONE);
        binding.viewFlipper.setDisplayedChild(0);
        binding.appbar.setExpanded(true, true);
        binding.recyclerContents.smoothScrollToPosition(0);
        if(prevBtnId != -1) {
            progbtnList.get(prevBtnId).resetProgress();
            prevBtnId = -1;
        }

        Intent resultIntent = result.getData();
        if(resultIntent == null) return;

        switch(result.getResultCode()) {
            case Constants.REQUEST_MAIN_EXPENSE_TOTAL: // ExpenseActivity oil
                int total = resultIntent.getIntExtra("expense", 0);
                int content = MainContentAdapter.ContentType.VIEWPAGER_EXPENSE.ordinal();
                mainContentAdapter.notifyItemChanged(content, total);
                break;

            case Constants.REQUEST_MAIN_SETTING_GENERAL:
                // Initialize the activity
                updateSettingResult(result);
                break;
        }
    }

    // Implement ActivityResult callback, the oil of which is sent from SettingPrefActivity.
    private void updateSettingResult(ActivityResult result) {
        final Intent resultIntent = result.getData();
        if(resultIntent == null) return;

        String userName = resultIntent.getStringExtra("userName");
        String district = resultIntent.getStringExtra("distCode");
        String oilCode = resultIntent.getStringExtra("gasCode");
        String searchRadius = resultIntent.getStringExtra("searchRadius");

        // Update the user name
        if(!TextUtils.isEmpty(userName)) {
            Objects.requireNonNull(getSupportActionBar()).setTitle(userName);
        }

        if(!TextUtils.isEmpty(district)) {
            log.i("new district: %s", district);
            gasPriceTask = ThreadManager2.startGasPriceTask(this, opinetModel, district);
            opinetModel.districtPriceDone().observe(this, isDone -> {
                if(isDone) {
                    if(!TextUtils.isEmpty(oilCode)) {
                        //isGasTypeChanged = true;
                        this.gasCode = oilCode;
                        setGasSpinnerSelection(oilCode);
                    }

                    createGasInfoBar();
                    mainPricePagerAdapter.notifyItemChanged(0, gasCode);
                }
            });
        }

        if(!TextUtils.isEmpty(oilCode)) {
            //isGasTypeChanged = true;
            this.gasCode = oilCode;
            setGasSpinnerSelection(oilCode);
            defaultParams[0] = oilCode;
            mainPricePagerAdapter.notifyItemChanged(0, gasCode);
        }

        // Update the price in the viewpager, which depends upon whether either district or gas type
        // or both changes.
        /*
        if(district != null && gasType != null) {
            gasPriceTask = ThreadManager2.startGasPriceTask(this, opinetModel, district);
            opinetModel.distPriceComplete().observe(this, isDone -> {
                if(isDone) {
                    mainPricePagerAdapter.notifyItemChanged(0, gasType);
                    setGasSpinnerSelection(gasType);
                    setCollapsedPriceBar();
                }
            });

        } else if (district != null) {
            gasPriceTask = ThreadManager2.startGasPriceTask(this, opinetModel, district);
            opinetModel.distPriceComplete().observe(this, isDone -> {
                if(isDone) {
                    log.i("GasPriceTask successfully done: %s", gasCode);
                    mainPricePagerAdapter.notifyItemChanged(0, gasCode);
                    setCollapsedPriceBar();
                }
            });

        } else if(gasType != null) {
            isGasTypeChanged = true;
            setGasSpinnerSelection(gasType);
            defaultParams[0] = gasType;
            mainPricePagerAdapter.notifyItemChanged(0, gasType);
        }
         */

        // Reset the searching radius for near gas stations.
        if(!TextUtils.isEmpty(searchRadius)) {
            //isRadiusChanged = true;
            defaultParams[1] = searchRadius;
        }
    }

    private void deleteEvStation() {
        CollectionReference colref = FirebaseFirestore.getInstance().collection("ev_station");
        colref.limit(5000).get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                for(QueryDocumentSnapshot snapshot : task.getResult()) {
                    log.i("delete ev station up to 5000");
                    snapshot.getReference().delete();
                }
            }
        });

    }
}

