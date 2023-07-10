package com.silverback.carman;

import static com.silverback.carman.SettingActivity.PREF_USERNAME;
import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListPopupWindow;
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

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.adapters.MainListPopupAdapter;
import com.silverback.carman.adapters.MainPricePagerAdapter;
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
import com.silverback.carman.threads.StationEvTask;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasTask;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends BaseActivity implements
        StationGasAdapter.OnGasAdapterListener,
        MainContentFeedAdapter.MainContentAdapterListener, MainListPopupAdapter.ListPopupCallback,
        AdapterView.OnItemSelectedListener,
        MainStationFragment.OnStationFragmentCallback, MainEmptyFragment.MainEmptyCallback {

    private final LoggingHelper log = LoggingHelperFactory.create(MainActivity.class);

    private enum FuelStation { GAS, SERVICE, EV, HYDRO }
    public enum FooterItem { TERMS, POLICY, MENUTREE }
    private enum InfoBoard { GasInfo, EvInfo }


    private FullSizeDialogUtil fullSizeDialog; // Display the footer items
    private StorageReference storageRef;

    private ActivityMainBinding binding;
    private ActionBar actionBar;

    private ListPopupWindow popupWindow;

    // Navigation
    //private NavHostFragment navHostFragment;
    //private NavController navController;

    private LocationViewModel locationModel;
    private ImageViewModel imgModel;
    private OpinetViewModel opinetModel;
    private StationViewModel stationViewModel;

    private Location mLastLocation;
    private GasPriceTask gasPriceTask;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;

    private MainPricePagerAdapter mainPricePagerAdapter;
    //private MainContentFeedAdapter mainContentFeedAdapter;

    private MainContentFragment mainContentFragment;
    private MainStationFragment mainStationFragment;
    private MainEmptyFragment mainEmptyFragment;
    private StationGasAdapter gasAdapter;

    private ApplyImageResourceUtil imgResUtil;

    private Observer<Location> locationObserver;
    //private List<StationGasRunnable.Item> stationList;
    private List<StationProgressButton> progbtnList;
    private String[] arrGasCode, gasStationParams;
    private String gasCode;
    private File tempFile;
    private MenuItem autoNameItem;

    private boolean isGasPriceSaved;
    private boolean isFuelChanged;

    private int progbtnId;
    //private boolean isGasPrice;
    private boolean bStnOrder = false; //false: distance true:price
    private int infoBoard = 0;
    private int prevBtnId = -1;

    // The manual says that registerForActivityResult() is safe to call before a fragment or activity
    // is created.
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
        // Set initial values to fields
        boolean isFirstInit = getIntent().getBooleanExtra("isFirstInit", false);
        isGasPriceSaved = getIntent().getBooleanExtra("isGasPriceSaved", true);
        //isGasPriceFetched = getIntent().getBooleanExtra("isGasPrice", false);
        //isGasPrice = checkNetworkConnected(this);

        arrGasCode = getResources().getStringArray(R.array.spinner_fuel_code);
        // Default params 0:gas type 1:radius 2:order(distance or price)
        gasStationParams = getGasStationParams();
        // Pop up the dialog for showing the perm guide only when the app starts first time.
        if(isFirstInit) {
            // Required the external storage permisssion as for Android 10 or above
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) log.i("external storage perm?");
            final String title = getString(R.string.dlg_main_permguide);
            downloadDialogContent(title, "admin_docs/perm_guide.txt", false);
        }

        // ActionBar
        setSupportActionBar(binding.toolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setDisplayShowTitleEnabled(true);
        actionBar.setHomeButtonEnabled(false);


        ExecutorService executorService = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());
        executorService.execute(() -> {
            log.i("download adImage");
            new CarmanAdManager(MainActivity.this).checkAdPostingPeriod("ending", 1);
        });

        // Navigation
        /*
        navHostFragment = (NavHostFragment)getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        assert navHostFragment != null;
        navController = navHostFragment.getNavController();
        */


        // Set Spinner for showing the fuel type
        /*
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                MainActivity.this, R.array.spinner_fuel_name, R.layout.main_spinner_gas);
        spinnerAdapter.setDropDownViewResource(R.layout.main_spinner_dropdown);
        setGasSpinnerSelection(gasStationParams[0]);
        binding.mainTopFrame.spinnerGas.setAdapter(spinnerAdapter);

         */
        new Thread(() -> {
            ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                    MainActivity.this, R.array.spinner_fuel_name, R.layout.main_spinner_gas);
            spinnerAdapter.setDropDownViewResource(R.layout.main_spinner_dropdown);
            runOnUiThread(() -> {
                log.i("Spinner Thread: %s", Thread.currentThread());
                binding.mainTopFrame.spinnerGas.setAdapter(spinnerAdapter);
                setGasSpinnerSelection(gasStationParams[0]);
            });
        }).start();

        // Create MainPricePagerAdapter which displays the sido and sigun gas price on the first
        // page and the favorite station price on the second page.
        /*
        binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
        binding.mainTopFrame.viewpagerPrice.setPageTransformer((page, pos) -> page.setTranslationX(pos * -20));
        mainPricePagerAdapter = new MainPricePagerAdapter(this);
        mainPricePagerAdapter.setFuelCode(gasStationParams[0]);
        binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter);
         */
        new Thread(() -> {
            binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
            binding.mainTopFrame.viewpagerPrice.setPageTransformer(
                    (page, position) -> page.setTranslationX(position * -10));
            mainPricePagerAdapter = new MainPricePagerAdapter(this);
            mainPricePagerAdapter.setFuelCode(gasStationParams[0]);
            runOnUiThread(() -> {
                log.i("Top price frame thread: %s", Thread.currentThread());
                //if(!isGasPriceFetched) {
                //log.i("required to handle an exception in downloading the current gas price");
                //} else {
                binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter);
                //}
            });
        }).start();


        // Add MainContentFragment in the fragment container, the recyclerview of which shows
        // the main content
        /*
        mainContentFragment = new MainContentFragment();
        Bundle args = new Bundle();
        args.putInt("autoId", autoId);
        args.putBoolean("isAnimActive", true);
        mainContentFragment.setArguments(args);
        getSupportFragmentManager().beginTransaction()
                //.setReorderingAllowed(true)
                .replace(R.id.nav_host_fragment, mainContentFragment, "content")
                //.addToBackStack(null)
                .commit();
         */
        new Thread(() -> {
            mainContentFragment = new MainContentFragment();
            Bundle args = new Bundle();
            args.putInt("autoId", autoId);
            args.putBoolean("isAnimActive", true);
            mainContentFragment.setArguments(args);
            getSupportFragmentManager().beginTransaction()
                    //.setReorderingAllowed(true)
                    .replace(R.id.nav_host_fragment, mainContentFragment, "content")
                    //.addToBackStack(null)
                    .commit();
        }).start();


        // Multi-button tab in the bottom
        progbtnList = new ArrayList<>();
        progbtnList.add(binding.progbtnGas);
        progbtnList.add(binding.progbtnSvc);
        progbtnList.add(binding.progbtnElec);
        progbtnList.add(binding.progbtnHydro);

        // ViewModels
        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        stationViewModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgResUtil = new ApplyImageResourceUtil(this);

        // Event Handlers
        binding.appbar.addOnOffsetChangedListener((appbar, offset) -> {
            if(infoBoard != -1) showMultiInfoBoard(offset, infoBoard);
        });
        binding.mainTopFrame.spinnerGas.setOnItemSelectedListener(this);
        //binding.recyclerStations.addOnScrollListener(scrollListener);
        binding.mainFab.setOnClickListener(view -> onFabClick());

        // If the location is granted, fetch the current location in advance.
        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        }

        // Clicking the autoclub image button in the center bottom, the activity moves to the auto
        // club page in BoardActivity.
        binding.imgbtnClub.setOnClickListener(v -> {
            log.i("autoclub button clicked");
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("category", BoardActivity.PostingBoard.AUTOCLUB.ordinal());
            startActivity(boardIntent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        //if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();

        // MainStationFragment remains visible only when the activity resumes from StationMapActivity.
        // Otherwise, MainContentFragment is replaced, no matter what fragment the container contains.
        // which is handled in getMainActivityResult().
        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            binding.appbar.setExpanded(true, true);
            mainStationFragment.setRecyclerStationViewScroll();
        }

        // Set the user name and image, if any.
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
        // Resource Id will be non final by default as of Android Gradle Plugin 8.0 and up, thus
        // avoid using them in switch-case statement.
        if(item.getItemId() == R.id.action_garage) {
            // The reason ActivityResultLauncher is used is that any expense put in ExepsneActivity
            // should update the monthly expense feed in MainActivity.
            Intent expenseIntent = new Intent(this, ExpenseActivity.class);
            //expenseIntent.putExtra("userId", userId);
            expenseIntent.putExtra("caller", Constants.REQUEST_MAIN_EXPENSE_TOTAL);
            expenseIntent.putExtra("autoId", autoId);
            activityResultLauncher.launch(expenseIntent);
            /*
            mRoom.settingPreferenceModel().loadPreference(autoId).observe(this, pref -> {
                expenseIntent.putExtra("autoName", pref.autoName);
                expenseIntent.putExtra("totalMileage", pref.totalMileage);
                activityResultLauncher.launch(expenseIntent);
            });
             */

        } else if(item.getItemId() == R.id.action_board) {
            // The reason ActivityResultLauncher is used is that any post uploaded in BoardActivity
            // should be updated in the Noti and AutoLife feed in MainActivity.
            Intent boardIntent = new Intent(this, BoardActivity.class);
            boardIntent.putExtra("caller", Constants.REQUEST_MAIN_BOARD_GENERAL);
            boardIntent.putExtra("autoIid", autoId);
            activityResultLauncher.launch(boardIntent);

//        } else if(item.getItemId() == R.id.btn_overflow) {
//            log.i("overflow button clicked");
//            createListPopupWindow(findViewById(R.id.btn_overflow));

        } else if(item.getItemId() == R.id.action_setting) {
            Intent settingIntent = new Intent(this, SettingActivity.class);
            settingIntent.putExtra("caller", Constants.REQUEST_MAIN_SETTING_GENERAL);
            //settingIntent.putExtra("userId", userId);
            //settingIntent.putExtra("autoId", autoId);
            activityResultLauncher.launch(settingIntent);
        }

//        } else if(item.getItemId() == R.id.action_login) {
//            log.i("login process required");
//
//        }

        return true;
    }

    @Override
    public void onPopupMenuItemClicked(int position) {
        switch(position) {
            case 0:
                Intent settingIntent = new Intent(this, SettingActivity.class);
                settingIntent.putExtra("caller", Constants.REQUEST_MAIN_SETTING_GENERAL);
                activityResultLauncher.launch(settingIntent);

                popupWindow.dismiss();
                break;

            case 1:
                log.i("Login Popup Menu");
                String msg = getString(R.string.main_msg_preparing);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                break;
        }
    }

    // Implement AdapterView(Spinner).OnItemSelectedListener to make the spinner-selecting gas code
    // interact with the price viewpager, gas station recyclerview and info bar all at once.
    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        //if(Objects.equals(defaultParams[0], arrGasCode[pos])) return;
        // Update the average price and the district price in the viewpager when the gas type changes
        // Bugs around here.

        // Compare the default gas code and selected one in the spinner.
        isFuelChanged = !(gasStationParams[0].equals(arrGasCode[pos]));
        gasCode = (isFuelChanged)? arrGasCode[pos] : gasStationParams[0];

        // When successfully fetching the gas prices, they should be changed as the gas code(spinner
        // value) changes.
        binding.mainTopFrame.avgPriceView.addPriceView(gasCode);
        mainPricePagerAdapter.setFuelCode(gasCode);
        //mainPricePagerAdapter.checkGasPriceUpdate(isGasPriceSaved);
        mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount(), gasCode);

        // Update the multi-info bar with a new oil code.
        createGasInfoBar();
        binding.appbar.setExpanded(true, true);

        // When the current fragment is MainStationFragment showing the gas stations, and the spinner
        // changes, a newstation list should be downloaded with a new fuel code.
        //Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if(binding.navHostFragment.getFragment() instanceof MainStationFragment) {
            gasStationParams[0] = gasCode;
            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, mLastLocation, gasStationParams);
            stationViewModel.updateNearStationList().observe(this, stationList -> {
                if(stationList != null && stationList.size() > 0) gasAdapter.submitGasStationList(stationList);
                else addEmptyStationFragment();
            });
        }
    }

    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}

    @Override
    public void onBackPressed() {
        FinishAppDialogFragment finishDialog = new FinishAppDialogFragment();
        finishDialog.show(getSupportFragmentManager(), finishDialog.getTag());

        getSupportFragmentManager().setFragmentResultListener("reqFinish", finishDialog, (req, res) -> {
            if(req.matches("reqFinish") && res.getInt("resultKey") == 0) {
                File cacheDir = getCacheDir();
                if(cacheDir.exists()) {
                    for(File file : Objects.requireNonNull(cacheDir.listFiles())) {
                        if(!file.isDirectory() && !file.getName().contains("_PRICE")) {
                            boolean isDeleted = file.delete();
                        }
                    }
                }

                // Update the logout time in the server when leaving the app.
                FirebaseFirestore.getInstance().collection("users").document(userId)
                        .update("last_logout", FieldValue.serverTimestamp());

                if(CarmanDatabase.getDatabaseInstance(this) != null) CarmanDatabase.destroyInstance();
                finishAffinity();
            }
        });

    }

    //
    //

    /*
     * Implement MainContentFeedAdapter.MainContentAdapterListener for clicking the buttons defined
     * in the notification and the postings feed.
     * onClickPostingIcon()
     * onClickPostingTitle()
     * onClickFooterItem()
     */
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

        // Increase the view count if the viewer is not the same as the post owner.
        DocumentReference viewerRef = snapshot.getReference().collection("viewers").document(userId);
        FirebaseFirestore.getInstance().runTransaction(transaction -> {
            DocumentSnapshot viewershot = transaction.get(viewerRef);
            if(!viewershot.exists()) {
                snapshot.getReference().update("cnt_view", FieldValue.increment(1));
                Map<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                data.put("viewer_id", "192.0.0.255");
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
                log.i("privacy policy");
                String privacyTitle = getString(R.string.main_footer_policy);
                downloadDialogContent(privacyTitle, "admin_docs/carman_privacy.txt", true);
                break;

            case MENUTREE:
                log.i("Menu Tree");
                break;
        }

    }

    // Implement MainStationFragment.OnStationFragmentCallback, which notifies the parent activity
    // of having the station recyclerview done and makes the fab visible at the right time.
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
                log.i("hydro stations done");
                infoBoard = -1;
                binding.viewSwitcher.setVisibility(View.GONE);
                break;
        }

        binding.appbar.setExpanded(true, true);
        progbtnList.get(progbtnId).stopProgress();
    }


    // Implement StationGasAdpater.OnGasAdapterListener. Other stations should be implemented in
    // MainStationFragment.
    @Override
    public void onGasItemClicked(int imgLogo, StationGasRunnable.Item gasStationInfo) {
        Intent gasIntent = new Intent(this, StationMapActivity.class);
        gasIntent.putExtra("logo", imgLogo);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("gasInfo", gasStationInfo);
        startActivity(gasIntent);
    }

    @Override
    public void onGasStationListSorted() {
        log.i("sort gas stations done");
        binding.appbar.setExpanded(true, true);
        mainStationFragment.setRecyclerStationViewScroll();
    }

    // Implement MainEmptyCallback of MainEmptyFragment to be notified of the SpannableString span
    // being clicked when the spannable message of no stations is shown.
    @Override
    public void onSpanClick() {
        log.i("EmptyView span clicked");
        getSupportFragmentManager().beginTransaction().remove(mainEmptyFragment);
        int requestCode = Constants.REQUEST_MAIN_SETTING_RADIUS;
        Intent settingIntent = new Intent(MainActivity.this, SettingActivity.class);
        settingIntent.putExtra("caller", requestCode);
        activityResultLauncher.launch(settingIntent);
    }

    // Reset the default fuel code by changing the fuel spinner
    private void setGasSpinnerSelection(String gasCode) {
        for(int i = 0; i < arrGasCode.length; i++) {
            if(arrGasCode[i].equals(gasCode)) {
                binding.mainTopFrame.spinnerGas.setSelection(i);
                this.gasCode = arrGasCode[i];
                break;
            }
        }
    }

    // Invoked by the appbar OnOffsetChangeListener to show the info bar when the appbar collapses.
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
        log.i("Permission Callback result: %s", isGranted);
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

    // Invoked by clicking any StationProgressButton, the event listener of which is defined in the custom
    // view of StationProgressButton class.
    public void onStationProgressButtonClick(int btnId) {
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();

        // When clicking the same button second time, the button is reset and shows the content
        // feed fragment.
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
                    //.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                    //.replace(R.id.nav_host_fragment, MainContentFragment.class, bundle)
                    //.setReorderingAllowed(true)
                    .commit();

            return;

        } else prevBtnId = btnId;

        // Permission check and, if granted, call the method for fetching the current location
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
        // Instantiate MainstationFragment and initialize the default values;
        mainStationFragment = new MainStationFragment(this);
        this.progbtnId = progbtnId;

        // If any other button stays on, turn it off and make the current button get started.
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();
        progbtnList.get(progbtnId).setProgress();

        if(locationTask == null) locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        locationObserver = location -> {
            final FuelStation station = FuelStation.values()[progbtnId];
            switch (station) {
                case GAS:
                    // Create the gas adapter here to update the station list when the spinner value
                    // changes. Other stations should be defined in MainStationFragment.
                    this.gasAdapter = new StationGasAdapter(this);
                    mainStationFragment.setGasStationAdapter(gasAdapter);
                    locateGasStations(location);
                    break;

                case SERVICE: locateSvcStations(location); break;
                case EV: locateEvStations(location); break;
                case HYDRO: locateHydroStations(location);break;
            }
        };

        locationModel.getLocation().observe(this, locationObserver);
        locationModel.getLocationException().observe(this, exception -> {
            String msg = getString(R.string.general_no_location);
            SpannableString spannableString = new SpannableString(msg);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
        });
    }

    private void locateGasStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        gasStationParams[0] = gasCode;
        log.i("gasDefaults: %s, %s, %s", gasStationParams[0], gasStationParams[1], gasStationParams[2]);
        if(stnGasTask == null) {//|| mLastLocation.distanceTo(location) > Constants.UPDATE_GAS_DISTANCE) {
            log.i("startGasStation");
            stnGasTask = ThreadManager.startGasStationTask(stationViewModel, location, gasStationParams);
            mLastLocation = location;
        } else if(isFuelChanged) {
            // REFACTOR REQUIRED!!
            log.i("requery station list w/ a new ful type");
        }

        stationViewModel.getNearStationList().observe(this, stationList -> {
            if(stationList != null && stationList.size() > 0) {
                //this.stationList = stationList;
                mainStationFragment.setGasStationList(stationList, FuelStation.GAS.ordinal(), gasCode);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment, mainStationFragment.getTag())
                        //.setReorderingAllowed(true)
                        //.addToBackStack(null)
                        .commit();

                // Update the neighboring gas station price as the fuel code changes.
                if(isFuelChanged) gasAdapter.submitGasStationList(stationList);

            } else {
                log.i("no gas stations exists");
                stnGasTask = null;
                progbtnList.get(FuelStation.GAS.ordinal()).stopProgress();
                addEmptyStationFragment();
            }

            stationViewModel.getStationInfoArray().observe(this, sparseInfoArray ->
                    mainStationFragment.setGasStationFacility(sparseInfoArray)
            );
        });
    }


    private void locateEvStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        binding.mainFab.setVisibility(View.GONE);

        if (stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_GAS_DISTANCE) {
            log.i("Fetch neighboring ev stations");
            stnEvTask = ThreadManager.startEVStationTask(this, stationViewModel, location);
            mLastLocation = location;
        }

        stationViewModel.getEvStationList().observe(this, evList -> {
            if (evList != null && evList.size() > 0) {
                mainStationFragment.setEvStationList(evList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        //.addToBackStack(null)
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
            //binding.tvEmptyview.setText(err);
            //binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.EV.ordinal()).resetProgress();
        });
    }


    private void locateHydroStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);

        if(stnHydroTask == null || mLastLocation.distanceTo(location) > 100) {
            log.i("Fetch neighboring hydro stations");
            stnHydroTask = ThreadManager.startHydroStationTask(this, stationViewModel, location);
            mLastLocation = location;
        }

        stationViewModel.getHydroStationList().observe(this, hydroList -> {
            log.i("hydro stations");
            if(hydroList != null && hydroList.size() > 0) {
                log.i("hydro: %s, %s", hydroList.get(0).name, hydroList.get(1).phone);
                mainStationFragment.setHydroStationList(hydroList, progbtnId);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.nav_host_fragment, mainStationFragment)
                        //.addToBackStack(null)
                        //.setReorderingAllowed(true)
                        .commit();

                //progbtnList.get(btnId).stopProgress();
            } else {
                log.i("no hydro stations exists");
                stnHydroTask = null;
                progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
            }
        });

        stationViewModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            //binding.tvEmptyview.setText(err);
            progbtnList.get(progbtnId).stopProgress();
        });

    }

    // Temporarily show the message defined in ProgressButtonView.
    private void locateSvcStations(Location location) {}

    // Make neighborhood gas stations sorted by the distance or price ascending order
    public void onFabClick() {
        bStnOrder = !bStnOrder;
        int res = (bStnOrder) ? R.drawable.bg_location : R.drawable.bg_currency_won;
        binding.mainFab.setImageDrawable(ContextCompat.getDrawable(this, res));
        mainStationFragment.onStationFabClick(bStnOrder);
        binding.appbar.setExpanded(true, true);
    }


    // Get the price info saved in the cache and show them in the price bar.
    private void createGasInfoBar() {
        // Show the message when the server connection fails
        if(!isGasPriceSaved) {
            String msg = getResources().getString(R.string.server_error_opinet_price);
            binding.gasStatus.tvCollapsedAvg.setText(msg);
            return;
        }

        // Display the average price in the gas status bar.
        float avgPrice = binding.mainTopFrame.avgPriceView.getAvgGasPrice();
        float avgDiff = binding.mainTopFrame.avgPriceView.getAvgGasDiff();
        String value = String.format("%s (%s)", avgPrice, avgDiff);
        binding.gasStatus.tvCollapsedAvgPrice.setText(value);

        // Shwo the district(sido & sigun) price which is saved in the cache directory.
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

    // Implement ActivityResultCallback<Intent> defined as a param in registerForActivityResult.
    private void getMainActivityResult(ActivityResult result) {
        log.i("Back to the inital state");

        // Reset the intial values of FAB, the bottom button, and the appbar state the top view
        // pager back to the initial state.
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

        // The recyclerview in either MainContentView or MainStationView should be scrolled up to
        // the top and the containerview should have the visibility control of the fab.
        // Seems not working!!!
        if(binding.navHostFragment.getFragment() instanceof MainContentFragment) {
            //binding.mainFab.setVisibility(View.GONE);
            mainContentFragment.setRecyclerViewScroll();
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
                log.i("total expense: %s", total);
                // If the total is larger than zero, meaning that any expense is added, the total
                // number should be animated.
                mainContentFragment.updateExpensePagerFeed(autoId, total > 0);
                break;

            case Constants.REQUEST_MAIN_SETTING_GENERAL:
                updateSettingResult(resultIntent);
                break;

            case Constants.REQUEST_MAIN_SETTING_RADIUS:
                gasStationParams[1] = resultIntent.getStringExtra("searchRadius");
                log.i("searching radius changed: %s", gasStationParams[1]);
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

    // Implement ActivityResult callback, the oil of which is sent from SettingPrefActivity.
    public void updateSettingResult(Intent resultIntent) {
        // If the current automobile in care has changed.
        int autoId = resultIntent.getIntExtra("autoId", -1);
        log.i("autoId: %s", autoId);
        if(autoId == -1) return;
        mSettings.edit().putInt("autoId", autoId).apply();
        this.autoId = autoId;
        mainContentFragment.updateExpensePagerFeed(autoId, true);

        // Query the auto data of the switched automobile and notify the feed adapter of
        // the maintenance history.
        mRoom.settingPreferenceModel().loadAutoPreference(autoId).observe(this, pref -> {
            if(pref == null) return;
            //log.i("fuel type: %s", pref.fuelType);
            this.gasCode = pref.fuelType;
            //mainPricePagerAdapter.setFuelCode(gasCode);
            //mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount());
            setGasSpinnerSelection(gasCode);

            // The name of an option menu item has changed
            //autoNameItem.setTitle(pref.autoName);

            // Update MainExpensePagerFragment of MainActivity w/ a new autoId. In this case,
            // the total expense number should be animated.
            //mainContentFragment.updateExpensePagerFeed(autoId, true);
        });

        // Update the general setting variables.
        //String userName = resultIntent.getStringExtra("userName");
        String district = resultIntent.getStringExtra("distCode");
        String searchRadius = resultIntent.getStringExtra("searchRadius");
        log.i("district and radius: %s, %s", district, searchRadius);
        //if(!TextUtils.isEmpty(userName)) actionBar.setTitle(userName); --> set the name in onResume()

        if(!TextUtils.isEmpty(searchRadius)) {
            log.i("radius changed: %s", searchRadius);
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

    /**
     * Pop up the dialog to show the permission guide or the footer items
     * @param title dialog title
     * @param path  Storage file path
     * @param isFullScreen true - full screen false - dialog default
     */
    private void downloadDialogContent(String title, String path, boolean isFullScreen) {
        if(storageRef == null) storageRef = FirebaseStorage.getInstance().getReference();
        StringBuffer sb = new StringBuffer();
        StorageReference childRef = storageRef.child(path);
        try {
            tempFile = File.createTempFile("tmpContent", "txt");
            childRef.getFile(tempFile).addOnSuccessListener(taskSnapshot -> {
                try(InputStream is = new FileInputStream(tempFile.getPath());
                    BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
                    String line;
                    while((line = br.readLine()) != null) {
                        sb.append(line).append("\n");
                    }

                    if(!tempFile.delete()) {
                        String msg = getString(R.string.main_footer_delete_tempFile);
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    }
                } catch(IOException e) { e.printStackTrace(); }

                if(isFullScreen) showFooterItem(title, sb.toString());
                else showPermisionGuide(title, sb.toString());
            });

        } catch(IOException e) { e.printStackTrace(); }

    }

    // Pop up the custom full-size dialog w/ title and content. When closing the dialog, the fragment
    // listener makes the recyclerview scroll up to the top and expand the appbar.
    private void showFooterItem(String title, String content) {
        if(fullSizeDialog == null) fullSizeDialog = FullSizeDialogUtil.getInstance(title, content);
        else fullSizeDialog.dismiss();

        getSupportFragmentManager().setFragmentResultListener("fullSizeDialog", this, (req, res) -> {
            if(res.getBoolean("confirm")) {
                // TEST CODE
                //binding.recyclerContents.smoothScrollToPosition(0);
                binding.appbar.setExpanded(true, true);
                fullSizeDialog = null;
            }
        });
        fullSizeDialog.show(getSupportFragmentManager(), fullSizeDialog.getTag());
    }

    // As far as the android version is android 33(Tiramisu) or above, show the rationale of
    // POST_NOTIFICATION permission in advance on the bottomsheet dialog and launche the permission
    // dialog, which is applied only when the app starts for the first time.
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


    // If no station exists within the given radius, add MainEmptyFragment in the fragment container.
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

    // Default GasStation Params: 1. Fuel Type 2. Searching Radius 3. Order
    // When the current auto is unregistered in SettingActivity, the autoId MUST BE SET to another
    // auto. Otherwise, NPE occurs here.
    private String[] getGasStationParams() {
        String type = mRoom.settingPreferenceModel().getFuelType(autoId);
        String fuel = (TextUtils.isEmpty(type))? "B027" : type;
        return new String[]{
                fuel,
                mSettings.getString(Constants.SEARCHING_RADIUS, "2500"),
                mSettings.getString(Constants.ORDER, "2")
        };
    }

    private void createListPopupWindow(View anchorView) {

        if(popupWindow == null) {
            int listPopupRes = R.style.MainListPopupWindow;
            popupWindow = new ListPopupWindow(this, null, R.attr.listPopupWindowStyle, listPopupRes);
            popupWindow.setAnchorView(anchorView);
            popupWindow.setHeight(300);
            popupWindow.setContentWidth(440);
            popupWindow.setVerticalOffset(-120);
            //popupWindow.setHorizontalOffset(-300);
            Drawable background = ContextCompat.getDrawable(MainActivity.this, android.R.drawable.editbox_background);
            popupWindow.setBackgroundDrawable(background);
            popupWindow.setModal(true);

            List<String> titleList;
            List<Drawable> iconList = new ArrayList<>();
            titleList = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.main_popup_menu)));
            iconList.add(ContextCompat.getDrawable(MainActivity.this, R.drawable.ic_setting_app));
            iconList.add(ContextCompat.getDrawable(MainActivity.this, R.drawable.ic_setting_service));

            MainListPopupAdapter adapter = new MainListPopupAdapter(MainActivity.this, titleList, iconList);
            popupWindow.setAdapter(adapter);
        }

        log.i("popup window: %s", popupWindow.hashCode());
        popupWindow.show();



    }

    private void getListPopupWindowSize() {
        final int widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        final int heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
    }

}

