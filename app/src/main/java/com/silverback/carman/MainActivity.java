package com.silverback.carman;


import static com.silverback.carman.fragments.MainContentFragment.ContentType.VIEWPAGER_EXPENSE;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.adapters.MainPricePagerAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.ActivityMainBinding;
import com.silverback.carman.dialogs.FinishingAdDialog;
import com.silverback.carman.dialogs.FullSizeDialogUtil;
import com.silverback.carman.dialogs.NotificationDialog;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.fragments.MainContentFragment;
import com.silverback.carman.fragments.MainEmptyFragment;
import com.silverback.carman.fragments.MainStationFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.GasPriceRunnable;
import com.silverback.carman.threads.GasPriceTask;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationEvTask;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.threads.StationHydroStnRunnable;
import com.silverback.carman.threads.StationHydroTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.threads.TodayIsHolidayTask;
import com.silverback.carman.utils.AdvertiseManager;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.CarmanAdManager;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.viewmodels.ImageViewModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;
import com.silverback.carman.views.StationProgressButton;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends BaseActivity implements
        StationGasAdapter.OnGasAdapterListener,
        MainContentFeedAdapter.MainContentAdapterListener,
        AdapterView.OnItemSelectedListener,
        MainStationFragment.OnStationFragmentCallback, MainEmptyFragment.MainEmptyCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainActivity.class);

    public enum FuelStation { GAS, SERVICE, EV, HYDRO }
    public enum FooterItem { TERMS, POLICY, USAGE }
    public enum InfoBoard { GasInfo, EvInfo, HydroInfo }
    @Keep
    private BoardReadFragment readPostFragment;

    private FullSizeDialogUtil fullSizeDialog;
    private StorageReference storageRef;
    private FragmentTransaction fragmentTransaction;

    private ActivityMainBinding binding;
    private ActionBar actionBar;

    private FirebaseFirestore firestore;
    private FirebaseRemoteConfig remoteConfig;
    private LocationViewModel locationModel;
    private ImageViewModel imgModel;
    private OpinetViewModel opinetModel;
    private StationViewModel stationViewModel;
    private Observer<Location> locationObserver;

    private Location mLastLocation;
    private GasPriceTask gasPriceTask;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;
    private TodayIsHolidayTask holidayTask;

    private List<StationGasRunnable.GasStationItem> gasStationList;
    private List<StationEvRunnable.EvChargerItem> evStationList;
    private List<StationHydroStnRunnable.HydroStationModel> hydroStationList;

    private MainPricePagerAdapter mainPricePagerAdapter;
    private MainContentFragment mainContentFragment;
    private MainStationFragment mainStationFragment;
    private MainEmptyFragment mainEmptyFragment;
    private StationGasAdapter gasAdapter;
    private ApplyImageResourceUtil imgResUtil;
    private File tempFile;

    private List<StationProgressButton> progbtnList;
    private String[] arrGasCode, gasStationParams;
    private String gasCode;
    private String rationale;
    private boolean isGasPriceSaved;
    private boolean isAdBottomChecked;
    private boolean bStnOrder = false;
    private String holiday;

    private int progbtnId;
    private int infoBoard = 0;
    private int prevBtnId = -1;
    private int UPDATE_STATION_DISTANCE;

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getMainActivityResult);

    private final ActivityResultLauncher<String> singleLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api = Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isFirstInit = getIntent().getBooleanExtra("isFirstInit", false);
        isGasPriceSaved = getIntent().getBooleanExtra("isGasPriceSaved", true);

        arrGasCode = getResources().getStringArray(R.array.spinner_fuel_code);
        gasStationParams = getGasStationParams();

        setSupportActionBar(binding.toolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setDisplayShowTitleEnabled(true);
        actionBar.setHomeButtonEnabled(false);

        firestore = FirebaseFirestore.getInstance();
        remoteConfig = FirebaseRemoteConfig.getInstance();
        UPDATE_STATION_DISTANCE= (int)remoteConfig.getLong("update_station_distance");

        if(isFirstInit) {
            final String title = getString(R.string.dlg_main_permguide);
            final String path = remoteConfig.getString("permission_guide");
            downloadDialogContent(title, path, false);
        } else showOpeningDialog();

        new Thread(() -> {
            ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                    MainActivity.this, R.array.spinner_fuel_name, R.layout.main_spinner_gas);
            spinnerAdapter.setDropDownViewResource(R.layout.main_spinner_dropdown);
            runOnUiThread(() -> {
                binding.mainTopFrame.spinnerGas.setAdapter(spinnerAdapter);
                setGasSpinnerSelection(gasStationParams[0]);
            });
        }).start();

        new Thread(() -> {
            binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
            binding.mainTopFrame.viewpagerPrice.setPageTransformer(
                    (page, position) -> page.setTranslationX(position * -10));
            mainPricePagerAdapter = new MainPricePagerAdapter(this);
            mainPricePagerAdapter.setFuelCode(gasStationParams[0]);
            runOnUiThread(() -> binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter));
        }).start();

        new Thread(() -> {
            mainContentFragment = new MainContentFragment();
            Bundle args = new Bundle();
            args.putInt("autoId", autoId);
            args.putBoolean("isAnimActive", true);
            mainContentFragment.setArguments(args);
            getSupportFragmentManager().beginTransaction()
                    .addToBackStack(null)
                    .replace(R.id.nav_host_fragment, mainContentFragment)
                    .commit();
        }).start();

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> new CarmanAdManager(MainActivity.this).checkAdPostingPeriod(1));

        progbtnList = new ArrayList<>();
        progbtnList.add(binding.progbtnGas);
        progbtnList.add(binding.progbtnSvc);
        progbtnList.add(binding.progbtnElec);
        progbtnList.add(binding.progbtnHydro);

        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        stationViewModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgResUtil = new ApplyImageResourceUtil(this);

        binding.appbar.addOnOffsetChangedListener((appbar, offset) -> {
            binding.viewflipper.setDisplayedChild(infoBoard);
            float infobarAlpha = (float)(Math.abs(offset)) / binding.appbar.getTotalScrollRange();
            binding.viewflipper.setAlpha(infobarAlpha);

            int infobarVisibility = (Math.abs(offset) < 10)? View.GONE : View.VISIBLE;
            binding.viewflipper.setVisibility(infobarVisibility);
        });

        binding.mainTopFrame.spinnerGas.setOnItemSelectedListener(this);
        binding.mainFab.setOnClickListener(view -> onFabClick());

        binding.imgbtnClub.setOnClickListener(v -> {
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("category", BoardActivity.PostingBoard.AUTOCLUB.ordinal());
            startActivity(boardIntent);
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showFinishingAdDialog();
            }
        });

        holidayTask = ThreadManager.getHolidayTask(this, stationViewModel);
    }

    @Override
    public void onResume() {
        super.onResume();

        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            binding.appbar.setExpanded(true, true);
            mainStationFragment.setRecyclerStationViewScroll();
        }

        String userName = mSettings.getString(Constants.USER_NAME, "Carman");
        String autoName = mRoom.settingPreferenceModel().getAutoName(autoId);
        actionBar.setTitle(userName);
        actionBar.setSubtitle(autoName);

        String userImg = mSettings.getString(Constants.USER_IMAGE, null);
        String imgPath = "android.resource://com.silverback.carman/drawable/";
        String imgUri = (TextUtils.isEmpty(userImg))? imgPath + "ic_user_blank": userImg;
        imgResUtil.applyGlideToDrawable(imgUri, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgModel);

        imgModel.getGlideDrawableTarget().observe(this, userImage -> actionBar.setIcon(userImage));
        stationViewModel.notifyHoliday().observe(this, holiday -> this.holiday = holiday);
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if(locationTask != null) locationTask = null;
        if(gasPriceTask != null) gasPriceTask = null;
        if(stnGasTask != null) stnGasTask = null;
        if(stnEvTask != null) stnEvTask = null;
        if(stnHydroTask != null) stnHydroTask = null;
        if(holidayTask!= null) holidayTask = null;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_options, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if(item.getItemId() == R.id.action_garage) {
            Intent expenseIntent = new Intent(this, ExpenseActivity.class);
            expenseIntent.putExtra("caller", Constants.REQ_MAIN_EXPENSE_TOTAL);
            expenseIntent.putExtra("autoId", autoId);
            activityResultLauncher.launch(expenseIntent);

        } else if(item.getItemId() == R.id.action_board) {
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("caller", Constants.REQ_MAIN_BOARD_GENERAL);
            boardIntent.putExtra("autoIid", autoId);
            activityResultLauncher.launch(boardIntent);

        } else if(item.getItemId() == R.id.action_setting) {
            Intent settingIntent = new Intent(this, SettingActivity.class);
            settingIntent.putExtra("caller", Constants.REQ_MAIN_SETTING_GENERAL);
            activityResultLauncher.launch(settingIntent);
        }

        return true;
    }

    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        boolean isFuelChanged = !(gasStationParams[0].equals(arrGasCode[pos]));
        gasCode = (isFuelChanged)? arrGasCode[pos] : gasStationParams[0];

        binding.mainTopFrame.avgPriceView.addPriceView(gasCode);
        mainPricePagerAdapter.setFuelCode(gasCode);
        mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount(), gasCode);

        createGasInfoBar();
        binding.appbar.setExpanded(true, true);

        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            gasStationParams[0] = gasCode;
            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, mLastLocation, gasStationParams);
        }
    }

    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}


    @Override
    public void onClickPostingIcon(int category) {
        Intent boardIntent = new Intent(this, BoardActivity.class);
        boardIntent.putExtra("category", category);
        startActivity(boardIntent);
    }

    @Override
    public void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position) {
        if(readPostFragment == null) readPostFragment = BoardReadFragment.getInstance();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);

        Bundle bundle = new Bundle();
        bundle.putBoolean("isLinkedMode", true);
        bundle.putParcelable("postingObj", toObject);
        bundle.putInt("page", category);
        bundle.putInt("position", position);
        bundle.putString("viewerId", userId);
        bundle.putString("documentId", snapshot.getId());
        readPostFragment.setArguments(bundle);

        fragmentTransaction = getSupportFragmentManager().beginTransaction().replace(android.R.id.content, readPostFragment);

        DocumentReference viewerRef = snapshot.getReference().collection("viewers").document(userId);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot viewershot = transaction.get(viewerRef);
            if(!viewershot.exists()) {
                snapshot.getReference().update("cnt_view", FieldValue.increment(1));
                Map<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                viewerRef.set(data, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> fragmentTransaction.commit())
                        .addOnFailureListener(Throwable::printStackTrace);
            } else fragmentTransaction.commit();

            return null;
        });

    }

    @Override
    public void onClickFooterItem(FooterItem footerItem) {
        switch (footerItem) {
            case TERMS -> {
                String termsOfUse = getString(R.string.main_footer_terms);
                String termsPath = remoteConfig.getString("footer_terms");
                downloadDialogContent(termsOfUse, termsPath, true);
            }
            case POLICY -> {
                String privacyPolicy = getString(R.string.main_footer_policy);
                String privacyPath = remoteConfig.getString("footer_privacy");
                downloadDialogContent(privacyPolicy, privacyPath, true);
            }
            case USAGE -> {
                String usage = getString(R.string.main_footer_usage);
                String usagePath = remoteConfig.getString("footer_usage");
                downloadDialogContent(usage, usagePath, true);
            }
        }

    }

    @Override
    public void onStationsSet(int progbtnId) {
        FuelStation station = FuelStation.values()[progbtnId];
        binding.mainFab.setVisibility(View.GONE);
        binding.mainTopFrame.layoutOpendata.setVisibility(View.VISIBLE);
        binding.viewflipper.setVisibility(View.VISIBLE);

        switch (station) {
            case GAS -> {
                binding.mainFab.setVisibility(View.VISIBLE);
                binding.mainTopFrame.tvOpendataProvider.setText(getString(R.string.open_data_gas));
                infoBoard = InfoBoard.GasInfo.ordinal();
            }

            case EV -> {
                binding.mainTopFrame.tvOpendataProvider.setText(getString(R.string.open_data_ev));
                infoBoard = InfoBoard.EvInfo.ordinal();
            }

            case HYDRO -> {
                binding.mainTopFrame.tvOpendataProvider.setText(getString(R.string.open_data_hydro));
                infoBoard = InfoBoard.HydroInfo.ordinal();
            }
        }

        binding.appbar.setExpanded(true, true);
        progbtnList.get(progbtnId).stopProgress();
    }

    @Override
    public void onGasItemClicked(int imgLogo, StationGasRunnable.GasStationItem gasStationItem) {
        Intent gasIntent = new Intent(this, StationMapActivity.class);
        gasIntent.putExtra("logo", imgLogo);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("x", gasStationItem.x);
        gasIntent.putExtra("y", gasStationItem.y);
        gasIntent.putExtra("gasInfo", gasStationItem);
        startActivity(gasIntent);
    }

    @Override
    public void onEmptySpanClick(int requestCode, String preference) {
        Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
        settingIntent.putExtra("caller", Constants.REQ_MAIN_SETTING_GENERAL);
        settingIntent.putExtra("preference", preference);
        activityResultLauncher.launch(settingIntent);
    }

    private void setGasSpinnerSelection(String gasCode) {
        for(int i = 0; i < arrGasCode.length; i++) {
            if(arrGasCode[i].equals(gasCode)) {
                binding.mainTopFrame.spinnerGas.setSelection(i);
                this.gasCode = arrGasCode[i];
                break;
            }
        }
    }

    private void requestPermCallback(Boolean isGranted) {
        if(!isGranted) showLocationPermissionAlert();
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {
        if(Boolean.FALSE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))) {
            showLocationPermissionAlert();
        }
    }

    private void showLocationPermissionAlert() {
        Snackbar sb = Snackbar.make(binding.getRoot(), rationale, Snackbar.LENGTH_LONG);
        TextView tv = sb.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        tv.setTextColor(Color.WHITE);

        sb.setAction(R.string.confirm, view -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            Uri uri = Uri.fromParts("package", getPackageName(), null);
            intent.setData(uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            intent.addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            startActivity(intent);
        }).show();
    }

    public void onStationProgressButtonClick(int btnId) {
        if(prevBtnId != -1) {
            progbtnList.get(prevBtnId).resetProgress();
        }

        if(prevBtnId == btnId) {
            binding.mainFab.setVisibility(View.GONE);
            binding.mainTopFrame.layoutOpendata.setVisibility(View.GONE);
            binding.appbar.setExpanded(true, true);
            infoBoard = InfoBoard.GasInfo.ordinal();
            prevBtnId = -1;

            Bundle bundle = new Bundle();
            bundle.putInt("autoId", autoId);
            bundle.putBoolean("isAnimActive", false);
            mainContentFragment.setArguments(bundle);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainContentFragment)
                    .commit();
            return;

        } else prevBtnId = btnId;

        rationale = getString(R.string.perm_fine_location);
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permCheckUtil.setPermissionLauncher(singleLauncher, multiLauncher);
            permCheckUtil.checkRuntimeMultiPerm(this, perms, rationale, () -> locateStations(btnId));

        } else {
            permCheckUtil.setPermissionLauncher(singleLauncher, null);
            permCheckUtil.checkRuntimeSinglePerm(this, perms[0], rationale, () -> locateStations(btnId));
        }
    }

    private void locateStations(int progbtnId) {
        getViewModelStore().clear();

        this.progbtnId = progbtnId;
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();
        progbtnList.get(progbtnId).setProgress();

        final FuelStation station = FuelStation.values()[progbtnId];
        if(station == FuelStation.GAS) {
            this.gasAdapter = new StationGasAdapter(this);
            mainStationFragment = new MainStationFragment(this);
            mainStationFragment.setGasStationAdapter(gasAdapter);
        }

        locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        locationObserver = location -> {
            switch (station) {
                case GAS -> locateGasStations(location);
                case SERVICE -> locateSvcStations(location);
                case EV -> locateEvStations(location);
                case HYDRO -> locateHydroStations(location);
            }
        };

        locationModel.getLocation().observe(this, locationObserver);
        locationModel.getLocationException().observe(this, exception -> {
            locationModel.getLocation().removeObserver(locationObserver);
            String msg = getString(R.string.general_no_location);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
        });
    }

    private void locateGasStations(Location location) {
        gasStationParams[0] = gasCode;
        if (stnGasTask == null || mLastLocation.distanceTo(location) > UPDATE_STATION_DISTANCE) {
            mLastLocation = location;
            locationModel.getLocation().removeObserver(locationObserver);

            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, location, gasStationParams);
            stationViewModel.getNearStationList().observe(this, this::updateGasStations);

        } else {
            if(this.progbtnId == FuelStation.GAS.ordinal()) {
                updateGasStations(gasStationList);
            }
        }
    }

    private void updateGasStations(List<StationGasRunnable.GasStationItem> gasStationList) {
        if (gasStationList != null && gasStationList.size() > 0) {
            this.gasStationList = gasStationList;
            mainStationFragment.setGasStationList(gasStationList, FuelStation.GAS.ordinal());

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .setReorderingAllowed(true)
                    .addToBackStack(null)
                    .commit();

            gasAdapter.submitGasStationList(gasStationList);

            stationViewModel.getStationInfoArray().observe(this, sparseInfoArray -> {
                if(this.progbtnId == FuelStation.GAS.ordinal()) {
                    mainStationFragment.setGasStationFacility(sparseInfoArray);
                }
            });

        } else {
            stnGasTask = null;
            addEmptyStationFragment(FuelStation.GAS);
        }


    }

    private void locateEvStations(Location location) {
        if (stnEvTask == null || mLastLocation.distanceTo(location) > UPDATE_STATION_DISTANCE) {
            mLastLocation = location;
            locationModel.getLocation().removeObserver(locationObserver);

            stnEvTask = ThreadManager.startEVStationTask(this, stationViewModel, location);

            stationViewModel.getEvStationList().observe(this, this::updateEvStations);
            stationViewModel.getEvExceptionMessage().observe(this, err -> {
                progbtnList.get(prevBtnId).stopProgress();
                String msg = getString(R.string.main_server_connection_fail);
                Snackbar sb = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT);
                sb.setAction(getString(R.string.btn_confirm), v -> {
                    stnEvTask = null;
                    progbtnList.get(prevBtnId).stopProgress();
                }).show();
            });

        } else {
            if(this.progbtnId == FuelStation.EV.ordinal()) {
                updateEvStations(evStationList);
            }
        }
    }

    private void updateEvStations(List<StationEvRunnable.EvChargerItem> evStationList) {
        if (evStationList != null && evStationList.size() > 0) {
            this.evStationList = evStationList;
            mainStationFragment = new MainStationFragment(this);
            mainStationFragment.setEvStationList(evStationList, progbtnId);

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .addToBackStack(null)
                    .setReorderingAllowed(true)
                    .commit();

        } else {
            stnEvTask = null;
            addEmptyStationFragment(FuelStation.EV);
        }
    }

    private void locateHydroStations(Location location) {
        if(stnHydroTask == null || mLastLocation.distanceTo(location) > UPDATE_STATION_DISTANCE) {
            mLastLocation = location;
            locationModel.getLocation().removeObserver(locationObserver);

            stnHydroTask = ThreadManager.startHydroStationTask(this, stationViewModel, location);
            stationViewModel.getHydroStationList().observe(this, this::updateHydroStations);

            stationViewModel.getHydroExceptionMessage().observe(this, err -> {
                progbtnList.get(prevBtnId).stopProgress();
                String msg = getString(R.string.main_server_connection_fail);
                Snackbar sb = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT);
                sb.setAction(getString(R.string.btn_confirm), v -> {
                    stnHydroTask = null;
                    progbtnList.get(prevBtnId).stopProgress();
                }).show();

            });

        } else {
            if(this.progbtnId == FuelStation.HYDRO.ordinal()) {
                updateHydroStations(hydroStationList);
            }
        }
    }

    private void updateHydroStations(List<StationHydroStnRunnable.HydroStationModel> hydroStations) {
        if(hydroStations != null && hydroStations.size() > 0) {
            this.hydroStationList = hydroStations;
            mainStationFragment = new MainStationFragment(this);
            mainStationFragment.setHydroStationList(hydroStations, progbtnId, holiday);
            stationViewModel.getHydroInfo().observe(this, hydroInfoArray ->
                    mainStationFragment.setHydroInfoArray(hydroInfoArray)
            );

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .addToBackStack(null)
                    .setReorderingAllowed(true)
                    .commit();

        } else {
            stnHydroTask = null;
            addEmptyStationFragment(FuelStation.HYDRO);
        }
    }

    private void locateSvcStations(Location location) {
        mLastLocation = location;
    }

    public void onFabClick() {
        bStnOrder = !bStnOrder;
        int res = (bStnOrder) ? R.drawable.bg_location : R.drawable.bg_currency_won;
        binding.mainFab.setImageDrawable(ContextCompat.getDrawable(this, res));
        mainStationFragment.onStationFabClick(bStnOrder);
        binding.appbar.setExpanded(true, true);
    }

    private void createGasInfoBar() {
        if(!isGasPriceSaved) {
            String msg = getResources().getString(R.string.server_error_opinet_price);
            binding.gasStatus.tvCollapsedAvg.setText(msg);
            return;
        }

        float avgPrice = binding.mainTopFrame.avgPriceView.getAvgGasPrice();
        float avgDiff = binding.mainTopFrame.avgPriceView.getAvgGasDiff();
        String value = String.format("%s (%s)", avgPrice, avgDiff);
        binding.gasStatus.tvCollapsedAvgPrice.setText(value);

        final String[] arrFile = {Constants.SIDO_PRICE, Constants.SIGUN_PRICE};
        for(String fName : arrFile) {
            File file = new File(getCacheDir(), fName);
            Uri uri = Uri.fromFile(file);
            try (InputStream is = getContentResolver().openInputStream(uri);
                 ObjectInputStream ois = new ObjectInputStream(is)) {

                Object obj = ois.readObject();
                Iterable<?> itr = (Iterable<?>) obj;
                for (Object x : itr) {
                    switch (fName) {
                        case Constants.SIDO_PRICE -> {
                            GasPriceRunnable.SidoPrice sido = (GasPriceRunnable.SidoPrice) x;
                            if (sido.prodCd.matches(gasCode)) {
                                binding.gasStatus.tvCollapsedSido.setText(sido.sidoName);
                                String priceDiff = String.format("%s (%s)", sido.price, sido.diff);
                                binding.gasStatus.tvCollapsedSidoPrice.setText(priceDiff);
                            }
                        }
                        case Constants.SIGUN_PRICE -> {
                            GasPriceRunnable.SigunPrice sigun = (GasPriceRunnable.SigunPrice) x;
                            if (sigun.prodCd.matches(gasCode)) {
                                String name = sigun.sigunName.split("\\s+")[1];
                                String priceDiff = String.format("%s (%s)", sigun.price, sigun.diff);
                                binding.gasStatus.tvCollapsedSigun.setText(name);
                                binding.gasStatus.tvCollapsedSigunPrice.setText(priceDiff);
                            }
                        }
                    }
                }

            } catch (IOException | ClassNotFoundException e) { e.printStackTrace();}
        }
    }

    private void getMainActivityResult(ActivityResult result) {
        resetMainContentActivity();

        Intent resultIntent = result.getData();
        if(resultIntent == null) return;

        switch (result.getResultCode()) {
            case Constants.REQ_MAIN_EXPENSE_TOTAL -> {
                int total = resultIntent.getIntExtra("expense", 0);
                mainContentFragment.updateExpensePagerFeed(autoId, total > 0);
                mainContentFragment.getContentAdapter().notifyItemChanged(VIEWPAGER_EXPENSE.ordinal(), autoId);
            }

            case Constants.REQ_MAIN_SETTING_GENERAL -> updateSettingResult(resultIntent);
            case Constants.REQ_MAIN_BOARD_GENERAL -> {}
        }
    }

    private void resetMainContentActivity() {
        if(binding.navHostFragment.getFragment() instanceof MainContentFragment) {
            mainContentFragment.setRecyclerViewScroll();
        } else {
            binding.mainTopFrame.layoutOpendata.setVisibility(View.GONE);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, MainContentFragment.class, null)
                    .commit();
        }

        binding.mainTopFrame.viewpagerPrice.setCurrentItem(0, true);
        binding.appbar.setExpanded(true, true);
        infoBoard = FuelStation.GAS.ordinal();

        if(binding.mainFab.getVisibility() == View.VISIBLE) {
            binding.mainFab.setVisibility(View.GONE);
        }

        if(prevBtnId != -1) {
            progbtnList.get(prevBtnId).resetProgress();
            prevBtnId = -1;
        }
    }

    public void updateSettingResult(Intent resultIntent) {
        int autoId = resultIntent.getIntExtra("autoId", -1);
        if(autoId >= 0 && this.autoId != autoId) {
            mSettings.edit().putInt("autoId", autoId).apply();
            this.autoId = autoId;
            if(mainContentFragment != null) {
                mainContentFragment.updateExpensePagerFeed(autoId, true);
                mainContentFragment.getContentAdapter().notifyItemChanged(VIEWPAGER_EXPENSE.ordinal(), autoId);
            }

            mRoom.settingPreferenceModel().loadAutoPreference(autoId).observe(this, pref -> {
                if(pref == null) return;
                this.gasCode = pref.fuelType;
                setGasSpinnerSelection(gasCode);
            });
        }

        String district = resultIntent.getStringExtra("distCode");
        String searchRadius = resultIntent.getStringExtra("gasSrchRadius");
        String gasCode = (TextUtils.isEmpty(resultIntent.getStringExtra("gasCode")) ?
                gasStationParams[0] : resultIntent.getStringExtra("gasCode"));


        if(!TextUtils.isEmpty(gasCode)) setGasSpinnerSelection(gasCode);

        if(!TextUtils.isEmpty(searchRadius)) {
            stnGasTask = null;
            gasStationParams[1] = searchRadius;
        }

        if(!TextUtils.isEmpty(district)) {
            gasPriceTask = ThreadManager.startGasPriceTask(this, opinetModel, district);
            opinetModel.districtPriceDone().observe(this, isDone -> {
                if(isDone) {
                    setGasSpinnerSelection(gasCode);
                    createGasInfoBar();
                    mainPricePagerAdapter.notifyItemChanged(0, gasCode);
                }
            });
        }

        boolean evConfigUpdated = resultIntent.getBooleanExtra("evStationConfig", false);
        if(evConfigUpdated) stnEvTask = null;

        boolean isHydroRadiusUpdated = resultIntent.getBooleanExtra("hydroRadius", false);
        if(isHydroRadiusUpdated) stnHydroTask = null;
    }

    private void downloadDialogContent(String title, String path, boolean isFullScreen) {
        if(storageRef == null) storageRef = FirebaseStorage.getInstance().getReference();
        StorageReference childRef = storageRef.child("admin_docs").child(path);
        boolean isHtml = path.contains(".html");

        if(isHtml) {
            childRef.getDownloadUrl().addOnSuccessListener(uri ->
                    showFooterItemContent(title, uri.toString(), true)
            );
        } else {
            try {
                StringBuffer sb = new StringBuffer();
                tempFile = File.createTempFile("tmpContent", "txt");
                childRef.getFile(tempFile).addOnSuccessListener(taskSnapshot -> {
                    try (InputStream is = new FileInputStream(tempFile.getPath());
                         BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                sb.append(line).append("\n");
                            }

                            if (!tempFile.delete()) {
                                String msg = getString(R.string.main_footer_delete_tempFile);
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                            }
                    } catch (IOException e) { e.printStackTrace();}

                    if (isFullScreen) showFooterItemContent(title, sb.toString(), false);
                    else showPermGuideContent(title, sb.toString());
                });

            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void showFooterItemContent(String title, String content, boolean isHTML) {
        if(fullSizeDialog == null) {
            fullSizeDialog = FullSizeDialogUtil.getInstance(title, content, isHTML);
        } else fullSizeDialog.dismiss();

        fullSizeDialog.show(getSupportFragmentManager(), fullSizeDialog.getTag());
        getSupportFragmentManager().setFragmentResultListener("fullSizeDialog", this, (req, res) -> {
            if(res.getBoolean("confirm")) {
                binding.appbar.setExpanded(true, true);
                fullSizeDialog = null;
            }
        });
    }

    private void showPermGuideContent(String title, String content) {
        NotificationDialog dialog = new NotificationDialog(title, content);
        dialog.show(getSupportFragmentManager(), dialog.getTag());
        getSupportFragmentManager().setFragmentResultListener("result", this, (req, res) -> {
            if(res.getBoolean("confirm") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
                checkNotificationPerm();
            }
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void checkNotificationPerm() {
        String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
        rationale = getString(R.string.rationale_post_noti);
        permCheckUtil.setPermissionLauncher(singleLauncher, null);
        permCheckUtil.checkRuntimeSinglePerm(this, notiPerm, rationale, () -> {});
    }

    private void addEmptyStationFragment(FuelStation fuelStation) {
        if(mainEmptyFragment == null) mainEmptyFragment = new MainEmptyFragment(this);

        Bundle bundle = new Bundle();
        bundle.putSerializable("fuelStation", fuelStation);
        bundle.putInt("stationId", fuelStation.ordinal());
        bundle.putBoolean("network", isNetworkConnected);

        switch (fuelStation) {
            case GAS -> bundle.putStringArray("gasDefaults", gasStationParams);
            case EV -> {
                String evArea = mSettings.getString(Constants.EV_STN_AREA, "00");
                String evRadius = mSettings.getString(Constants.EV_SEARCH_RADIUS, "5000");
                String[] arrEvDefaults = {evRadius, evArea};
                bundle.putStringArray("evDefaults", arrEvDefaults);
            }

            case HYDRO -> {
                String hydroRadius = mSettings.getString(Constants.HYDRO_SEARCH_RADIUS, "10000");
                bundle.putString("hydroRadius", hydroRadius);
            }
        }

        mainEmptyFragment.setArguments(bundle);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, mainEmptyFragment, mainEmptyFragment.getTag())
                .commit();

        progbtnList.get(fuelStation.ordinal()).stopProgress();
    }

    private String[] getGasStationParams() {
        String type = mRoom.settingPreferenceModel().getFuelType(autoId);
        String fuel = (TextUtils.isEmpty(type))? "B027" : type;
        return new String[]{
                fuel,
                mSettings.getString(Constants.GAS_SEARCH_RADIUS, "2500"),
                mSettings.getString(Constants.ORDER, "2")
        };
    }

    /*
    private void checkBottomSheetAdLapse() {
        int lapse = (int)remoteConfig.getLong("ad_bottomsheet_no_days");
        if(mSettings.getBoolean("isAdBottom", false)) {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(mSettings.getLong("checkedTime", -1));
            cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + lapse);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            Date lapsedTime = cal.getTime();

            if(Calendar.getInstance().getTime().after(lapsedTime)) showOpeningAdDialog(lapse);
            else binding.getRoot().removeView(binding.includeBottomsheet.bottomSheet);

        } else showOpeningAdDialog(lapse);
    }

     */

    private void showOpeningAdDialog(int days) {
        RelativeLayout layout = binding.includeBottomsheet.bottomSheet;
        layout.setVisibility(View.VISIBLE);
        ImageView adHolder = binding.includeBottomsheet.frameBottomsheetAdd;

        FirebaseFirestore.getInstance().collection("admin_ads")
                .whereEqualTo("ad_category", "ad_bottom")
                .orderBy("timestamp",Query.Direction.DESCENDING).limit(1).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(0);
                    String url = doc.getString("ad_image");
                    Glide.with(this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).into(adHolder);
                });

        BottomSheetBehavior<RelativeLayout> behavior = BottomSheetBehavior.from(layout);
        behavior.setHideable(true);
        behavior.setFitToContents(false);
        behavior.setDraggable(false);

        String msg = (days == 1) ?
                getString(R.string.main_bottomsheet_no_today) :
                String.format("%s" + getString(R.string.main_bottomsheet_no_days), days);
        binding.includeBottomsheet.chkbox.setText(msg);

        binding.includeBottomsheet.chkbox.setOnCheckedChangeListener(
                (buttonView, isChecked) -> isAdBottomChecked = isChecked
        );

        binding.includeBottomsheet.imgbtnExit.setOnClickListener(v -> {
            int bottomSheetHeight = layout.getHeight();
            ValueAnimator anim = ValueAnimator.ofInt(bottomSheetHeight, 0);
            anim.setDuration(500).start();
            anim.addUpdateListener(valueAnimator ->
                    behavior.setPeekHeight((int)valueAnimator.getAnimatedValue())
            );

            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    super.onAnimationEnd(animation);
                    mSettings.edit().putBoolean("isAdBottom", isAdBottomChecked).apply();
                    if(isAdBottomChecked) {
                        mSettings.edit().putLong("checkedTime", System.currentTimeMillis()).apply();
                    }
                    binding.getRoot().removeView(layout);
                }
            });
        });
    }

    private void showFinishingAdDialog() {
        FinishingAdDialog finishDialog = new FinishingAdDialog();
        finishDialog.show(getSupportFragmentManager(), finishDialog.getTag());
        getSupportFragmentManager().setFragmentResultListener("finish", finishDialog, (req, res) -> {
            if (req.matches("finish") && res.getInt("resultKey") == 0) {
                File cacheDir = getCacheDir();
                if (cacheDir.exists()) {
                    for (File file : Objects.requireNonNull(cacheDir.listFiles())) {
                        if (!file.isDirectory() && !file.getName().contains("_PRICE")) {
                            getApplicationContext().deleteFile(file.getName());
                        }
                    }
                }

                firestore.collection("users").document(userId).update("last_logout", FieldValue.serverTimestamp());
                if (CarmanDatabase.getDatabaseInstance(this) != null)
                    CarmanDatabase.destroyInstance();

                finishAffinity();
            }
        });
    }

    private void showOpeningDialog() {
        CollectionReference colRef = firestore.collection("admin_noti");
        Query query = colRef.orderBy("posting_time", Query.Direction.DESCENDING).limit(1);
        query.get().addOnCompleteListener(task -> {
            String title = null;
            String content = null;
            boolean isNotificationExpired = false;
            if (task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                if (doc.exists()) {
                    int period = (Objects.requireNonNull(doc.getLong("posting_period"))).intValue();
                    title = doc.getString("noti_title");
                    content = doc.getString("content");

                    Date postingDate = Objects.requireNonNull(doc.getDate("posting_time"));
                    Date now = Calendar.getInstance().getTime();
                    long lapse = now.getTime() - postingDate.getTime();
                    isNotificationExpired = period < TimeUnit.MILLISECONDS.toDays(lapse);
                }

                if(isNotificationExpired) {
                    boolean isBottomSheetAdConfig = remoteConfig.getBoolean("ad_bottomsheet_visible");
                    if(isBottomSheetAdConfig) {
                        int lapse = (int)remoteConfig.getLong("ad_bottomsheet_no_days");
                        if(mSettings.getBoolean("isAdBottom", false)) {
                            Calendar cal = Calendar.getInstance();
                            cal.setTimeInMillis(mSettings.getLong("checkedTime", -1));
                            cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + lapse);
                            cal.set(Calendar.HOUR_OF_DAY, 0);
                            cal.set(Calendar.MINUTE, 0);
                            cal.set(Calendar.SECOND, 0);
                            Date lapsedTime = cal.getTime();

                            if(Calendar.getInstance().getTime().after(lapsedTime)) showOpeningAdDialog(lapse);
                            else binding.getRoot().removeView(binding.includeBottomsheet.bottomSheet);

                        } else showOpeningAdDialog(lapse);
                    }

                } else {
                    binding.getRoot().removeView(binding.includeBottomsheet.bottomSheet);
                    NotificationDialog dialog = new NotificationDialog(title, content);
                    dialog.show(getSupportFragmentManager(), dialog.getTag());

                    getSupportFragmentManager().setFragmentResultListener("result", this, (req, res) -> {
                        getSupportFragmentManager().beginTransaction().remove(dialog).commit();
                    });

                }
            }
        });
    }
}

