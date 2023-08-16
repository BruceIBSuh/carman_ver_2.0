package com.silverback.carman;

import static com.silverback.carman.SettingActivity.PREF_USERNAME;
import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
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
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.adapters.MainPricePagerAdapter;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.ActivityMainBinding;
import com.silverback.carman.dialogs.FinishAppDialogFragment;
import com.silverback.carman.dialogs.FullSizeDialogUtil;
import com.silverback.carman.dialogs.PermGuideDialog;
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
import com.silverback.carman.threads.StationHydroRunnable;
import com.silverback.carman.threads.StationHydroTask;
import com.silverback.carman.threads.ThreadManager;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends BaseActivity implements
        StationGasAdapter.OnGasAdapterListener,
        MainContentFeedAdapter.MainContentAdapterListener,
        AdapterView.OnItemSelectedListener,
        MainStationFragment.OnStationFragmentCallback, MainEmptyFragment.MainEmptyCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainActivity.class);

    private enum FuelStation { GAS, SERVICE, EV, HYDRO }
    public enum FooterItem { TERMS, POLICY, MENUTREE }
    private enum InfoBoard { GasInfo, EvInfo }


    private FullSizeDialogUtil fullSizeDialog;
    private StorageReference storageRef;

    private ActivityMainBinding binding;
    private ActionBar actionBar;

    private LocationViewModel locationModel;
    private ImageViewModel imgModel;
    private OpinetViewModel opinetModel;
    private StationViewModel stationViewModel;
    private Observer<Location> locationObserver;

    private Observer<List<StationGasRunnable.Item>> gasObserver;
    private Observer<List<StationEvRunnable.Item>> evObserver;
    private Observer<List<StationHydroRunnable.HydroStationObj>> hydroObserver;

    private Location mLastLocation;
    private GasPriceTask gasPriceTask;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;

    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evStationList;
    private List<StationHydroRunnable.HydroStationObj> hydroStationList;

    private MainPricePagerAdapter mainPricePagerAdapter;
    private MainContentFragment mainContentFragment;
    private MainStationFragment mainStationFragment;
    private MainEmptyFragment mainEmptyFragment;
    private StationGasAdapter gasAdapter;
    private StationEvAdapter evAdapter;

    private ApplyImageResourceUtil imgResUtil;

    private List<StationProgressButton> progbtnList;
    private String[] arrGasCode, gasStationParams;
    private String gasCode;
    private File tempFile;
    private boolean isGasPriceSaved;
    private boolean isFuelChanged;
    private boolean isStationUpdated;
    private boolean bStnOrder = false;

    private int progbtnId;
    private int infoBoard = 0;
    private int prevBtnId = -1;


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
        if(isFirstInit) {
            final String title = getString(R.string.dlg_main_permguide);
            downloadDialogContent(title, "admin_docs/perm_guide.txt", false);
        }

        setSupportActionBar(binding.toolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setDisplayShowTitleEnabled(true);
        actionBar.setHomeButtonEnabled(false);

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> new CarmanAdManager(MainActivity.this).checkAdPostingPeriod(1));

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
            if(infoBoard != -1) showMultiInfoBoard(offset, infoBoard);
        });
        binding.mainTopFrame.spinnerGas.setOnItemSelectedListener(this);
        binding.mainFab.setOnClickListener(view -> onFabClick());

        binding.imgbtnClub.setOnClickListener(v -> {
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("category", BoardActivity.PostingBoard.AUTOCLUB.ordinal());
            startActivity(boardIntent);
        });

        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        }

    }

    @Override
    public void onResume() {
        super.onResume();

        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            binding.appbar.setExpanded(true, true);
            mainStationFragment.setRecyclerStationViewScroll();

        } else {
            locationModel.getLocation().removeObserver(locationObserver);
            //mainContentFragment.setRecyclerViewScroll();
        }

        String userName = mSettings.getString(PREF_USERNAME, "Carman");
        String autoName = mRoom.settingPreferenceModel().getAutoName(autoId);
        actionBar.setTitle(userName);
        actionBar.setSubtitle(autoName);

        String userImg = mSettings.getString(PREF_USER_IMAGE, null);
        String imgPath = "android.resource://com.silverback.carman/drawable/";
        String imgUri = (TextUtils.isEmpty(userImg))? imgPath + "ic_user_blank_gray": userImg;
        imgResUtil.applyGlideToDrawable(imgUri, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgModel);
        imgModel.getGlideDrawableTarget().observe(this, userImage -> actionBar.setIcon(userImage));
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
        if(gasPriceTask != null) gasPriceTask = null;
        if(locationTask != null) locationTask = null;
        if(stnGasTask != null) stnGasTask = null;
        if(stnEvTask != null) stnEvTask = null;
        if(stnHydroTask != null) stnHydroTask = null;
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
            expenseIntent.putExtra("caller", Constants.REQUEST_MAIN_EXPENSE_TOTAL);
            expenseIntent.putExtra("autoId", autoId);
            activityResultLauncher.launch(expenseIntent);

        } else if(item.getItemId() == R.id.action_board) {
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("caller", Constants.REQUEST_MAIN_BOARD_GENERAL);
            boardIntent.putExtra("autoIid", autoId);
            activityResultLauncher.launch(boardIntent);

        } else if(item.getItemId() == R.id.action_setting) {
            Intent settingIntent = new Intent(this, SettingActivity.class);
            settingIntent.putExtra("caller", Constants.REQUEST_MAIN_SETTING_GENERAL);
            activityResultLauncher.launch(settingIntent);
        }

        return true;
    }

    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        isFuelChanged = !(gasStationParams[0].equals(arrGasCode[pos]));
        gasCode = (isFuelChanged)? arrGasCode[pos] : gasStationParams[0];

        binding.mainTopFrame.avgPriceView.addPriceView(gasCode);
        mainPricePagerAdapter.setFuelCode(gasCode);
        mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount(), gasCode);

        createGasInfoBar();
        binding.appbar.setExpanded(true, true);

        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            gasStationParams[0] = gasCode;
            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, mLastLocation, gasStationParams);
            //stationViewModel.getNearStationList().observe(this, gasObserver);
        }
    }

    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}

    @SuppressWarnings("ResultOfMethodCallIgnored")
    @Override
    public void onBackPressed() {
        FinishAppDialogFragment finishDialog = new FinishAppDialogFragment();
        finishDialog.show(getSupportFragmentManager(), finishDialog.getTag());

        getSupportFragmentManager().setFragmentResultListener("finish", finishDialog, (req, res) -> {
            if(req.matches("finish") && res.getInt("resultKey") == 0) {
                File cacheDir = getCacheDir();
                if(cacheDir.exists()) {
                    for(File file : Objects.requireNonNull(cacheDir.listFiles())) {
                        if(!file.isDirectory() && !file.getName().contains("_PRICE")) {
                            file.delete();
                        }
                    }
                }

                FirebaseFirestore.getInstance().collection("users").document(userId)
                        .update("last_logout", FieldValue.serverTimestamp());
                if(CarmanDatabase.getDatabaseInstance(this) != null) CarmanDatabase.destroyInstance();
                finishAffinity();
            }
        });

    }

    @Override
    public void onClickPostingIcon(int category) {
        Intent boardIntent = new Intent(this, BoardActivity.class);
        boardIntent.putExtra("category", category);
        startActivity(boardIntent);
    }

    @Override
    public void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position) {
        Bundle bundle = new Bundle();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);
        assert toObject != null;
        bundle.putBoolean("isReadMode", true);
        bundle.putParcelable("postingObj", toObject);
        bundle.putInt("page", category);
        bundle.putInt("position", position);
        bundle.putString("viewerId", userId);
        bundle.putString("documentId", snapshot.getId());

        Intent intent = new Intent(this, BoardActivity.class);
        intent.putExtras(bundle);

        DocumentReference viewerRef = snapshot.getReference().collection("viewers").document(userId);
        FirebaseFirestore.getInstance().runTransaction(transaction -> {
            DocumentSnapshot viewershot = transaction.get(viewerRef);
            if(!viewershot.exists()) {
                snapshot.getReference().update("cnt_view", FieldValue.increment(1));
                Map<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                viewerRef.set(data, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> startActivity(intent))
                        .addOnFailureListener(Throwable::printStackTrace);
            } else startActivity(intent);

            return null;
        });
    }

    @Override
    public void onClickFooterItem(FooterItem footerItem) {
        switch(footerItem) {
            case TERMS:
                String termsTitle = getString(R.string.main_footer_terms);
                downloadDialogContent(termsTitle, "admin_docs/TermsAndConditions", true);
                break;

            case POLICY:
                String privacyTitle = getString(R.string.main_footer_policy);
                downloadDialogContent(privacyTitle, "admin_docs/carman_privacy.txt", true);
                break;

            case MENUTREE:
                String privacy = getString(R.string.main_footer_policy);
                downloadDialogContent(privacy, "admin_docs/privacy.html", true);
                break;
        }

    }

    @Override
    public void onStationsSet(int progbtnId) {
        FuelStation station = FuelStation.values()[progbtnId];
        if(binding.viewSwitcher.getVisibility() == View.GONE) {
            binding.viewSwitcher.setVisibility(View.VISIBLE);
        }

        switch(station) {
            case GAS:
                binding.mainFab.setVisibility(View.VISIBLE);
                infoBoard = InfoBoard.GasInfo.ordinal();
                break;
            case EV:
                infoBoard = InfoBoard.EvInfo.ordinal();
                break;
            case HYDRO:
                infoBoard = -1;
                binding.viewSwitcher.setVisibility(View.GONE);
                break;
        }

        binding.appbar.setExpanded(true, true);
        progbtnList.get(progbtnId).stopProgress();
    }

    @Override
    public void onGasItemClicked(int imgLogo, StationGasRunnable.Item gasStationInfo) {
        Intent gasIntent = new Intent(this, StationMapActivity.class);
        gasIntent.putExtra("logo", imgLogo);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("gasInfo", gasStationInfo);
        startActivity(gasIntent);
    }

    @Override
    public void onSpanClick() {
        getSupportFragmentManager().beginTransaction().remove(mainEmptyFragment);
        int requestCode = Constants.REQUEST_MAIN_SETTING_RADIUS;
        Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
        settingIntent.putExtra("caller", requestCode);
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

    private void showMultiInfoBoard(int offset, int childView) {
        binding.viewSwitcher.setDisplayedChild(childView);
        if(Math.abs(offset) == binding.appbar.getTotalScrollRange()) {
            binding.viewSwitcher.setVisibility(View.VISIBLE);
            ObjectAnimator anim = ObjectAnimator.ofFloat(binding.viewSwitcher, "alpha", 0, 1);
            anim.setDuration(500);
            anim.start();

        } else binding.viewSwitcher.setVisibility(View.GONE);
    }


    private void requestPermCallback(Boolean isGranted) {
        if(isGranted) locateStations(progbtnId);
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {
        if(Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))) return;
        Snackbar.make(binding.getRoot(), rationale, Snackbar.LENGTH_LONG).setAction(R.string.confirm, view -> {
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
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();

        if(prevBtnId == btnId) {
            binding.mainFab.setVisibility(View.GONE);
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

        final String rationale = getString(R.string.perm_fine_location);
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permCheckUtil.setPermissionLauncher(singleLauncher, multiLauncher);
            permCheckUtil.checkRuntimeMultiPerm(this, perms, rationale, () -> locateStations(btnId));

        } else {
            permCheckUtil.setPermissionLauncher(singleLauncher, null);
            permCheckUtil.checkRuntimeSinglePerm(this, perms[0], rationale, () -> locateStations(btnId));
        }
    }

    private void locateStations(int progbtnId) {
        log.i("progress button: %s", progbtnId);
        mainStationFragment = new MainStationFragment(this);
        getViewModelStore().clear();
        isStationUpdated = false;

        this.progbtnId = progbtnId;
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();
        progbtnList.get(progbtnId).setProgress();

        final FuelStation station = FuelStation.values()[progbtnId];
        if(station == FuelStation.GAS) {
            this.gasAdapter = new StationGasAdapter(this);
            mainStationFragment.setGasStationAdapter(gasAdapter);
        }

        locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        locationObserver = location -> {
            switch (station) {
                case GAS: locateGasStations(location); break;
                case SERVICE: locateSvcStations(location); break;
                case EV: locateEvStations(location); break;
                case HYDRO: locateHydroStations(location); break;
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
        if (stnGasTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_LOCATION) {
            locationModel.getLocation().removeObserver(locationObserver);
            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, location, gasStationParams);
            mLastLocation = location;

            stationViewModel.getNearStationList().observe(this, this::updateGasStations);


        } else {
            if(this.progbtnId == FuelStation.GAS.ordinal() && !isStationUpdated) {
                log.i("gas stations within the radius");
                updateGasStations(gasStationList);
                isStationUpdated = true;
            }
        }

        /*
        gasObserver = gasStationList -> {
            if (gasStationList != null && gasStationList.size() > 0) {
                mainStationFragment.setGasStationList(gasStationList, FuelStation.GAS.ordinal());
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        .setReorderingAllowed(true)
                        .addToBackStack(null)
                        .commit();
                if (isFuelChanged) gasAdapter.submitGasStationList(gasStationList);

            } else {
                stnGasTask = null;
                progbtnList.get(FuelStation.GAS.ordinal()).stopProgress();
                addEmptyStationFragment();
            }

            stationViewModel.getStationInfoArray().observe(this, sparseInfoArray -> {
                mainStationFragment.setGasStationFacility(sparseInfoArray);
            });
        };

        stationViewModel.getNearStationList().observe(this, gasObserver);

         */
    }

    private void updateGasStations(List<StationGasRunnable.Item> gasStationList) {
        if (gasStationList != null && gasStationList.size() > 0) {
            this.gasStationList = gasStationList;
            mainStationFragment.setGasStationList(gasStationList, FuelStation.GAS.ordinal());
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .setReorderingAllowed(true)
                    .addToBackStack(null)
                    .commit();
            //if (isFuelChanged)
            gasAdapter.submitGasStationList(gasStationList);

            stationViewModel.getStationInfoArray().observe(this, sparseInfoArray -> {
                if(this.progbtnId == FuelStation.GAS.ordinal())
                    mainStationFragment.setGasStationFacility(sparseInfoArray);
            });

        } else {
            stnGasTask = null;
            progbtnList.get(FuelStation.GAS.ordinal()).stopProgress();
            addEmptyStationFragment();
        }
    }

    private void locateEvStations(Location location) {
        binding.mainFab.setVisibility(View.GONE);
        /*
        if (stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_LOCATION) {
            log.i("location out of distance");
            //locationModel.getLocation().removeObserver(locationObserver);
            stnEvTask = ThreadManager.startEVStationTask(this, stationViewModel, location);
            mLastLocation = location;
        }

        stationViewModel.getEvStationList().observe(this, evList -> {
            if (evList != null && evList.size() > 0) {
                mainStationFragment.setEvStationList(evList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        .addToBackStack(null)
                        .setReorderingAllowed(true)
                        .commit();
                //progbtnList.get(btnId).stopProgress();
            } else {
                log.i("no ev stations exists");
                stnEvTask = null;
                progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
            }
        });

        stationViewModel.getEvExceptionMessage().observe(this, err -> {
            stnEvTask = null;
            progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
        });

        evObserver = evList -> {
            if (evList != null && evList.size() > 0) {
                mainStationFragment.setEvStationList(evList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        .addToBackStack(null)
                        .setReorderingAllowed(true)
                        .commit();
            } else {
                stnEvTask = null;
                progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
            }
        };

         */

        if (stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_LOCATION) {
            log.i("location out of distance");
            locationModel.getLocation().removeObserver(locationObserver);
            stnEvTask = ThreadManager.startEVStationTask(this, stationViewModel, location);
            mLastLocation = location;

            stationViewModel.getEvStationList().observe(this, this::updateEvStations);
            stationViewModel.getEvExceptionMessage().observe(this, err -> {
                stnEvTask = null;
                progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
            });

        } else {
            if(this.progbtnId == FuelStation.EV.ordinal() && !isStationUpdated) {
                log.i("ev stations within the radius");
                updateEvStations(evStationList);
                isStationUpdated = true;
            }
        }
    }

    private void updateEvStations(List<StationEvRunnable.Item> evStationList) {
        if (evStationList != null && evStationList.size() > 0) {
            log.i("update ev stations: %s", evStationList.size());
            this.evStationList = evStationList;
            mainStationFragment.setEvStationList(evStationList, progbtnId);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .addToBackStack(null)
                    .setReorderingAllowed(true)
                    .commit();
        } else {
            stnEvTask = null;
            progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
        }
    }


    private void locateHydroStations(Location location) {
        if(stnHydroTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_LOCATION) {
            locationModel.getLocation().removeObserver(locationObserver);
            stnHydroTask = ThreadManager.startHydroStationTask(this, stationViewModel, location);
            mLastLocation = location;

            stationViewModel.getHydroStationList().observe(this, this::updateHydroStations);
            stationViewModel.getHydroExceptionMessage().observe(this, err -> {
                stnHydroTask = null;
                progbtnList.get(progbtnId).stopProgress();
            });

        } else {
            if(this.progbtnId == FuelStation.HYDRO.ordinal() && !isStationUpdated) {
                log.i("hydro stations within the radius");
                updateHydroStations(hydroStationList);
                isStationUpdated = true;
            }
        }

        /*
        stationViewModel.getHydroStationList().observe(this, hydroList -> {
            if(hydroList != null && hydroList.size() > 0) {
                mainStationFragment.setHydroStationList(hydroList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        .addToBackStack(null)
                        .setReorderingAllowed(true)
                        .commit();
            } else {
                stnHydroTask = null;
                progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
            }
        });

        stationViewModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            progbtnList.get(progbtnId).stopProgress();
        });

        hydroObserver = hydroList -> {
            if(hydroList != null && hydroList.size() > 0) {
                mainStationFragment.setHydroStationList(hydroList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        //.addToBackStack(null)
                        //.setReorderingAllowed(true)
                        .commit();
            } else {
                stnHydroTask = null;
                progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
            }

        };

        stationViewModel.getHydroStationList().observe(this, hydroObserver);
        stationViewModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            progbtnList.get(progbtnId).stopProgress();
        });

         */
    }

    private void updateHydroStations(List<StationHydroRunnable.HydroStationObj> hydroStations) {
        if(hydroStations != null && hydroStations.size() > 0) {
            mainStationFragment.setHydroStationList(hydroStations, progbtnId);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, mainStationFragment)
                    .addToBackStack(null)
                    .setReorderingAllowed(true)
                    .commit();
        } else {
            stnHydroTask = null;
            progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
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
                        case Constants.SIDO_PRICE:
                            GasPriceRunnable.SidoPrice sido = (GasPriceRunnable.SidoPrice) x;
                            if (sido.prodCd.matches(gasCode)) {
                                binding.gasStatus.tvCollapsedSido.setText(sido.sidoName);
                                String priceDiff = String.format("%s (%s)", sido.price, sido.diff);
                                binding.gasStatus.tvCollapsedSidoPrice.setText(priceDiff);
                            }
                            break;

                        case Constants.SIGUN_PRICE:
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

            } catch (IOException | ClassNotFoundException e) { e.printStackTrace();}
        }
    }

    private void getMainActivityResult(ActivityResult result) {
        binding.mainTopFrame.viewpagerPrice.setCurrentItem(0, true);
        if(binding.mainFab.getVisibility() == View.VISIBLE) {
            binding.mainFab.setVisibility(View.GONE);
        }

        binding.appbar.setExpanded(true, true);
        infoBoard = FuelStation.GAS.ordinal();

        if(prevBtnId != -1) {
            progbtnList.get(prevBtnId).resetProgress();
            prevBtnId = -1;
        }

        if(binding.navHostFragment.getFragment() instanceof MainContentFragment) {
            ((MainContentFragment) binding.navHostFragment.getFragment()).setRecyclerViewScroll();

        } else if(binding.navHostFragment.getFragment() instanceof MainStationFragment){
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, MainContentFragment.class, null)
                    .commit();
        }


        Intent resultIntent = result.getData();
        if(resultIntent == null) return;
        switch(result.getResultCode()) {
            case Constants.REQUEST_MAIN_EXPENSE_TOTAL:
                int total = resultIntent.getIntExtra("expense", 0);
                mainContentFragment.updateExpensePagerFeed(autoId, total > 0);
                break;

            case Constants.REQUEST_MAIN_SETTING_GENERAL:
                updateSettingResult(resultIntent);
                break;

            case Constants.REQUEST_MAIN_SETTING_RADIUS:
                gasStationParams[1] = resultIntent.getStringExtra("searchRadius");
                isFuelChanged = true;

                Bundle bundle = new Bundle();
                bundle.putInt("autoId", autoId);
                bundle.putBoolean("isAnimActive", false);
                mainContentFragment.setArguments(bundle);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainContentFragment)
                        .commit();

                break;

            default: break;
        }
    }

    public void updateSettingResult(Intent resultIntent) {
        int autoId = resultIntent.getIntExtra("autoId", -1);
        if(autoId == -1) return;

        mSettings.edit().putInt("autoId", autoId).apply();
        this.autoId = autoId;
        mainContentFragment.updateExpensePagerFeed(autoId, true);

        mRoom.settingPreferenceModel().loadAutoPreference(autoId).observe(this, pref -> {
            if(pref == null) return;
            this.gasCode = pref.fuelType;
            setGasSpinnerSelection(gasCode);
        });

        String district = resultIntent.getStringExtra("distCode");
        String searchRadius = resultIntent.getStringExtra("searchRadius");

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
    }

    private void downloadDialogContent(String title, String path, boolean isFullScreen) {
        if(storageRef == null) storageRef = FirebaseStorage.getInstance().getReference();
        StringBuffer sb = new StringBuffer();
        StorageReference childRef = storageRef.child(path);
        boolean isHtml = path.contains(".html");

        try {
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
                } catch (IOException e) {
                    e.printStackTrace();
                }

                if (isFullScreen) showFooterItem(title, sb.toString(), isHtml);
                else showPermisionGuide(title, sb.toString());
            });

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showFooterItem(String title, String content, boolean isHtml) {
        if(fullSizeDialog == null) fullSizeDialog = FullSizeDialogUtil.getInstance(title, content, isHtml);
        else fullSizeDialog.dismiss();

        fullSizeDialog.show(getSupportFragmentManager(), fullSizeDialog.getTag());
        getSupportFragmentManager().setFragmentResultListener("fullSizeDialog", this, (req, res) -> {
            if(res.getBoolean("confirm")) {
                binding.appbar.setExpanded(true, true);
                fullSizeDialog = null;
            }
        });

    }

    private void showPermisionGuide(String title, String content) {
        PermGuideDialog dialog = new PermGuideDialog(title, content);
        getSupportFragmentManager().setFragmentResultListener("permission", this, (req, res) -> {
            if(res.getBoolean("confirm") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
                checkNotificationPerm();
            }
        });

        dialog.show(getSupportFragmentManager(), dialog.getTag());
    }

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void checkNotificationPerm() {
        String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
        String rationale = getString(R.string.rationale_post_noti);
        permCheckUtil.setPermissionLauncher(singleLauncher, null);
        permCheckUtil.checkRuntimeSinglePerm(this, notiPerm, rationale, () ->{});
    }

    private void addEmptyStationFragment() {
        if(mainEmptyFragment == null) mainEmptyFragment = new MainEmptyFragment(this);
        Bundle bundle = new Bundle();
        bundle.putInt("stationId", progbtnId);
        bundle.putBoolean("network", isNetworkConnected);
        bundle.putStringArray("gasDefaults", gasStationParams);
        mainEmptyFragment.setArguments(bundle);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, mainEmptyFragment, mainEmptyFragment.getTag())
                .commit();
    }

    private String[] getGasStationParams() {
        String type = mRoom.settingPreferenceModel().getFuelType(autoId);
        String fuel = (TextUtils.isEmpty(type))? "B027" : type;
        return new String[]{
                fuel,
                mSettings.getString(Constants.SEARCHING_RADIUS, "2500"),
                mSettings.getString(Constants.ORDER, "2")
        };
    }
}

