package com.silverback.carman;

import static com.silverback.carman.SettingActivity.PREF_USERNAME;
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
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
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
import androidx.navigation.NavController;
import androidx.navigation.NavDirections;
import androidx.navigation.NavHostController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.DefaultItemAnimator;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.adapters.MainPricePagerAdapter;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.adapters.StationHydroAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.ActivityMainBinding;
import com.silverback.carman.dialogs.FinishAppDialogFragment;
import com.silverback.carman.dialogs.FullSizeDialogUtil;
import com.silverback.carman.dialogs.PermGuideDialog;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.fragments.MainContentFragment;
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
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.ImageViewModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;
import com.silverback.carman.viewmodels.StationViewModel;
import com.silverback.carman.views.ProgressButton;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MainActivity extends BaseActivity implements
        StationGasAdapter.OnGasItemClickCallback,
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener,
        MainContentFeedAdapter.MainContentAdapterListener,
        AdapterView.OnItemSelectedListener {

    private final LoggingHelper log = LoggingHelperFactory.create(MainActivity.class);

    public static final String regexEvName = "\\d*\\([\\w\\s]*\\)";
    public enum FuelStation { GAS, SERVICE, EV, HYDRO }
    public enum FooterItem { TERMS, POLICY, MENUTREE }

    private FullSizeDialogUtil fullSizeDialog;
    private StorageReference storageRef;

    private ActivityMainBinding binding;
    private ActionBar actionBar;

    private LocationViewModel locationModel;
    private StationViewModel stationModel;
    private ImageViewModel imgModel;
    private OpinetViewModel opinetModel;

    private GasPriceTask gasPriceTask;
    private LocationTask locationTask;
    private StationGasTask stnGasTask;
    private StationEvTask stnEvTask;
    private StationHydroTask stnHydroTask;

    private MainContentFeedAdapter mainContentFeedAdapter;
    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;
    private MainPricePagerAdapter mainPricePagerAdapter;

    private Location mLastLocation;
    private ApplyImageResourceUtil imgResUtil;

    private Observer<Location> locationObserver;
    private List<ProgressButton> progbtnList;
    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evFullList;
    private List<MultiTypeEvItem> evSimpleList;
    private List<StationHydroRunnable.HydroStationObj> hydroList;
    private String[] arrGasCode, defaultParams;
    private String gasCode;
    private File tempFile;
    private MenuItem autoNameItem;

    private boolean isGasPrice;
    private boolean bStnOrder = false; //false: distance true:price
    private int infoBoard = 0;
    private int prevBtnId = -1;
    private int prevEvPos = -1;
    private int prevEvCount = -1;

    // The manual says that registerForActivityResult() is safe to call before a fragment or activity
    // is created.
    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getActivityResult);

    private final ActivityResultLauncher<String> singleLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api = Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    // EV station multi-type recyclerview items(collapsed and expanded mode)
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

        // Set initial values to fields
        boolean isFirstInit = getIntent().getBooleanExtra("isFirstInit", false);
        //isGasPriceFetched = getIntent().getBooleanExtra("isGasPrice", false);
        isGasPrice = checkNetworkConnected(this);

        arrGasCode = getResources().getStringArray(R.array.spinner_fuel_code);
        defaultParams = getDefaultParams();// 0:gas type 1:radius 2:order(distance or price)

        // Pop up the dialog for showing the perm guide only when the app starts first time.
        if(isFirstInit) {
            // Required the external storage permisssion as for Android 10 or above
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) log.i("external storage perm?");
            final String title = getString(R.string.dlg_main_permguide);
            downloadDialogContent(title, "admin_docs/test.txt", false);
        }

        setSupportActionBar(binding.toolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setDisplayShowTitleEnabled(true);
        actionBar.setHomeButtonEnabled(false);

        /*
        Bundle bundle = new Bundle();
        bundle.putInt("autoId", autoId);
        if(savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction().setReorderingAllowed(true)
                    .addToBackStack("content")
                    .add(R.id.nav_host_fragment, MainContentFragment.class, bundle)
                    .commit();
        }
         */

        final int divColor = getColor(R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAIN, 0, divColor);
        RecyclerItemDecoUtil divider2 = new RecyclerItemDecoUtil(Constants.DIV_MAIN_STN_HEIGT, 0, divColor);

        // Refactor required for using multi worker thread by using ThreadPool because this way of
        // threading code may create a single worker thread, which is no difference than using the
        // main thread.

        mainContentFeedAdapter = new MainContentFeedAdapter(MainActivity.this, this);
        mainContentFeedAdapter.setAutoId(autoId);
        binding.recyclerContents.addItemDecoration(divider);
        binding.recyclerContents.setAdapter(mainContentFeedAdapter);
        /*
        new Thread(() -> {
            mainContentFeedAdapter = new MainContentFeedAdapter(MainActivity.this, this);
            mainContentFeedAdapter.setAutoId(autoId);
            binding.recyclerContents.addItemDecoration(divider);
            runOnUiThread(() -> {
                log.i("Content Feed thread: %s", Thread.currentThread());
                binding.recyclerContents.setAdapter(mainContentFeedAdapter);
            });
        }).start();
        */
        // AdapterView(Spinner) to select a gas type.
        new Thread(() -> {
            ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                    MainActivity.this, R.array.spinner_fuel_name, R.layout.main_spinner_gas);
            spinnerAdapter.setDropDownViewResource(R.layout.main_spinner_dropdown);
            runOnUiThread(() -> {
                log.i("Spinner Thread: %s", Thread.currentThread());
                binding.mainTopFrame.spinnerGas.setAdapter(spinnerAdapter);
                setGasSpinnerSelection(defaultParams[0]);
            });
        }).start();


        // Create MainPricePagerAdapter which displays the sido and sigun gas price on the first
        // page and the favorite station price on the second page.
        /*
        binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
        binding.mainTopFrame.viewpagerPrice.setPageTransformer((page, pos) -> page.setTranslationX(pos * -20));
        mainPricePagerAdapter = new MainPricePagerAdapter(this);
        mainPricePagerAdapter.setFuelCode(defaultParams[0]);
        binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter);
         */
        new Thread(() -> {
            binding.mainTopFrame.viewpagerPrice.setOffscreenPageLimit(1);
            binding.mainTopFrame.viewpagerPrice.setPageTransformer(
                    (page, position) -> page.setTranslationX(position * -10));
            mainPricePagerAdapter = new MainPricePagerAdapter(this);
            mainPricePagerAdapter.setFuelCode(defaultParams[0]);
            runOnUiThread(() -> {
                log.i("Top price frame thread: %s", Thread.currentThread());
                //if(!isGasPriceFetched) {
                //log.i("required to handle an exception in downloading the current gas price");
                //} else {
                binding.mainTopFrame.viewpagerPrice.setAdapter(mainPricePagerAdapter);
                //}
            });
        }).start();

        log.i("recycle stations thead: %s", Thread.currentThread());
        binding.recyclerStations.setHasFixedSize(true);
        binding.recyclerStations.addItemDecoration(divider2);
        binding.recyclerStations.setItemAnimator(new DefaultItemAnimator());
        /*
        new Thread(() -> {
            log.i("recycle stations thead: %s", Thread.currentThread());
            binding.recyclerStations.setHasFixedSize(true);
            binding.recyclerStations.addItemDecoration(divider2);
            binding.recyclerStations.setItemAnimator(new DefaultItemAnimator());
        }).start();
        */
        // Create the station list of gas, ev, hydro.
        gasStationList = new ArrayList<>();
        evFullList = new ArrayList<>();
        evSimpleList = new ArrayList<>();
        hydroList = new ArrayList<>();
        imgResUtil = new ApplyImageResourceUtil(this);

        // Multi-button tab in the bottom
        progbtnList = new ArrayList<>();
        progbtnList.add(binding.progbtnGas);
        progbtnList.add(binding.progbtnSvc);
        progbtnList.add(binding.progbtnElec);
        progbtnList.add(binding.progbtnHydro);

        // ViewModels
        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);
        stationModel = new ViewModelProvider(this).get(StationViewModel.class);
        imgModel = new ViewModelProvider(this).get(ImageViewModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);

        // Event Handlers
        binding.appbar.addOnOffsetChangedListener((appbar, offset) -> showMultiInfoBar(offset, infoBoard));
        binding.mainTopFrame.spinnerGas.setOnItemSelectedListener(this);
        //binding.recyclerStations.addOnScrollListener(scrollListener);

        // If the location is granted, fetch the current location in advance.
        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        if(ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Set the user name and image, if any.
        String userName = mSettings.getString(PREF_USERNAME, "Carman");
        actionBar.setTitle(userName);

        String userImg = mSettings.getString(PREF_USER_IMAGE, null);
        String imgPath = "android.resource://com.silverback.carman/drawable/";
        String imgUri = (TextUtils.isEmpty(userImg))? imgPath + "ic_user_blank_gray": userImg;
        imgResUtil.applyGlideToDrawable(imgUri, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgModel);
        imgModel.getGlideDrawableTarget().observe(this, userImage -> actionBar.setIcon(userImage));
    }

    @Override
    public void onPause() {
        super.onPause();
        if(gasPriceTask != null) gasPriceTask = null;
        if(locationTask != null) locationTask = null;
        if(stnGasTask != null) stnGasTask = null;
        if(stnEvTask != null) stnEvTask = null;
        if(stnHydroTask != null) stnHydroTask = null;
    }

    @Override
    public void onStop() {
        super.onStop();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_options_main, menu);
        autoNameItem = menu.findItem(R.id.action_switch_car);
        autoNameItem.setTitle(R.string.option_main_switch);
        return super.onCreateOptionsMenu(menu);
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

        } else if(item.getItemId() == R.id.action_login) {
            log.i("login process required");

        } else if(item.getItemId() == R.id.action_setting) {
            Intent settingIntent = new Intent(this, SettingActivity.class);
            settingIntent.putExtra("caller", Constants.REQUEST_MAIN_SETTING_GENERAL);
            //settingIntent.putExtra("userId", userId);
            //settingIntent.putExtra("autoId", autoId);
            activityResultLauncher.launch(settingIntent);

        } else if(item.getItemId() == R.id.action_switch_car) {
            log.i("Curret Car in management");
        }

        return true;
    }

    // Implement AdapterView(Spinner).OnItemSelectedListener to make the spinner-selecting gas code
    // interact with the price viewpager, gas station recyclerview and info bar all at once.
    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        log.i("onItemSelected: %s, %s", pos, isGasPrice);
        //if(Objects.equals(defaultParams[0], arrGasCode[pos])) return;
        // Update the average price and the district price in the viewpager when the gas type changes
        // Bugs around here.
        gasCode = (defaultParams[0].equals(arrGasCode[pos]))? defaultParams[0] : arrGasCode[pos];

        // When successfully fetching the gas prices, they should be changed as the gas code(spinner
        // value) changes.
        binding.mainTopFrame.avgPriceView.addPriceView(gasCode);
        mainPricePagerAdapter.setFuelCode(gasCode);
        mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount(), gasCode);
        createGasInfoBar();

        // With the near-station recyclerview in the foreground, update the price info with a new gas
        // type selected.

        // Refactor required: any station with a selected gas type does not exist, indicate it in the view.
        //if(binding.viewFlipper.getDisplayedChild() != 0) {
        if(binding.recyclerContents.getVisibility() != View.VISIBLE) {
            defaultParams[0] = gasCode;
            stnGasTask = ThreadManager.startGasStationTask(stationModel, mLastLocation, defaultParams);
        }
        // Update the multi-info bar with a new oil code.

        binding.appbar.setExpanded(true, true);
    }

    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}

    @Override
    public void onBackPressed() {
        FinishAppDialogFragment finishDialog = new FinishAppDialogFragment();
        getSupportFragmentManager().setFragmentResultListener("reqFinish", finishDialog, (req, res) -> {
            if(req.matches("reqFinish") && res.getInt("resultKey") == 0) {
                File cacheDir = getCacheDir();
                if(cacheDir.exists()) {
                    for(File file : Objects.requireNonNull(cacheDir.listFiles())) {
                        if(file.delete()) log.i("file deleted: %s", file.getPath());
                    }
                }

                // Update the logout time in the server when leaving the app.
                FirebaseFirestore.getInstance().collection("users").document(userId)
                        .update("last_logout", FieldValue.serverTimestamp());

                if(CarmanDatabase.getDatabaseInstance(this) != null) CarmanDatabase.destroyInstance();
                finishAffinity();
            }
        });

        finishDialog.show(getSupportFragmentManager(), finishDialog.getTag());
    }


    // Implement RecyclerViewAdapter.OnRecyclerItemClickListener to indicate the current station
    // in MapActivity
    @Override
    public void onGasItemClicked(int pos) {
        Intent gasIntent = new Intent(this, StationMapActivity.class);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("gasInfo", gasStationList.get(pos));
        startActivity(gasIntent);
    }

    @Override
    public void onEvItemClicked(int position) {
        Intent evIntent = new Intent(this, StationMapActivity.class);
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
    public void onHydroItemClicked(int position) {
        Intent hydroIntent = new Intent(this, StationMapActivity.class);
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
                evSimpleList.add(position + index, new MultiTypeEvItem(evFullList.get(i), VIEW_EXPANDED));
                if(index <= count) index++;
                else break;
            }
        }

        evListAdapter.submitEvList(evSimpleList);
        prevEvPos = position;
        prevEvCount = count;
    }

    // Implement MainContentFeedAdapter.MainContentAdapterListener for clicking the buttons defined in
    // the notification and the postings feed.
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
        bundle.putParcelable("postingObj", toObject);
        bundle.putBoolean("isReadMode", true);
        bundle.putInt("tabPage", category);
        bundle.putInt("position", position);
        bundle.putString("documentId", snapshot.getId());

        Intent intent = new Intent(this, BoardActivity.class);
        intent.putExtras(bundle);
        startActivity(intent);
    }

    @Override
    public void onClickFooterItem(FooterItem footerItem) {
        switch(footerItem) {
            case TERMS:
                String title = getString(R.string.main_footer_terms);
                downloadDialogContent(title, "admin_docs/TermsAndConditions", true);
                break;

            case POLICY:
                //childRef = storageRef.child("admin_docs/PrivacyPolicy");
                log.i("privacy policy");
                break;

            case MENUTREE:
                log.i("Menu Tree");
                break;
        }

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
    public void locateStations(int btnId) {
        if(prevBtnId != -1) progbtnList.get(prevBtnId).resetProgress();
        if(prevBtnId == btnId) {
            binding.fab.setVisibility(View.GONE);
            binding.viewFlipper.setDisplayedChild(0);
            binding.appbar.setExpanded(true, true);

            infoBoard = 0;
            prevBtnId = -1;
            return;
        } else prevBtnId = btnId;

        // Permission check and, if granted, call the method for fetching the current location
        final String rationale = getString(R.string.perm_fine_location);
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permCheckUtil.setPermissionLauncher(singleLauncher, multiLauncher);
            permCheckUtil.checkRuntimeMultiPerm(this, perms, rationale,
                    () -> setPermissionLocaiton(btnId));
        } else {
            permCheckUtil.setPermissionLauncher(singleLauncher, null);
            permCheckUtil.checkRuntimeSinglePerm(this, perms[0], rationale,
                    () -> setPermissionLocaiton(btnId));
        }
    }

    // With the location permission granted, fetch the current location and invoke each method by
    // the clicked button id.
    private void setPermissionLocaiton(int buttonId) {
        progbtnList.get(buttonId).setProgress();
        if(locationTask == null) locationTask = ThreadManager.fetchLocationTask(this, locationModel);
        locationObserver = location -> {
            final FuelStation station = FuelStation.values()[buttonId];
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
            binding.viewFlipper.setDisplayedChild(2);
        });
    }

    private void requestPermCallback(Boolean isGranted) {
        log.i("Permission Callback result: %s", isGranted);
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {
        log.i("permission callback");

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

    private void locateGasStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        gasListAdapter = new StationGasAdapter(this);
        defaultParams[0] = gasCode;

        if(stnGasTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnGasTask = ThreadManager.startGasStationTask(stationModel, location, defaultParams);
            mLastLocation = location;
        }

        stationModel.getNearStationList().observe(this, stnList -> {
            progbtnList.get(FuelStation.GAS.ordinal()).stopProgress();

            if (stnList != null && stnList.size() > 0) {
                binding.viewFlipper.setDisplayedChild(1);
                gasStationList = stnList;
                gasListAdapter.setStationList(stnList);

                binding.appbar.setExpanded(true, true);
                binding.fab.setVisibility(View.VISIBLE);
                infoBoard = 0;

                binding.recyclerStations.setAdapter(gasListAdapter);

            } else {
                log.i("station list null");
                binding.viewFlipper.setDisplayedChild(2);
                SpannableString spannableMsg = getNoStationMessage();
                binding.tvEmptyview.setText(spannableMsg);
                binding.tvEmptyview.setMovementMethod(LinkMovementMethod.getInstance());
                binding.tvEmptyview.setHighlightColor(Color.TRANSPARENT);
                stnGasTask = null;
            }
        });

        stationModel.getStationInfoArray().observe(this, sparseInfoArray ->
                gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray)
        );

        stationModel.getGasExceptionMessage().observe(this, err -> {

            log.i("near station failed:%s", err);
            stnGasTask = null;
            binding.tvEmptyview.setText(err);
            binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(FuelStation.GAS.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.GAS.ordinal()).resetProgress();
        });
    }

    private void locateEvStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        binding.fab.setVisibility(View.GONE);

        evListAdapter = new StationEvAdapter(this);
        if(stnEvTask == null || mLastLocation.distanceTo(location) > Constants.UPDATE_DISTANCE) {
            stnEvTask = ThreadManager.startEVStationTask(this, stationModel, location);
            mLastLocation = location;
        }

        stationModel.getEvStationList().observe(this, evList -> {
            evFullList.clear();
            evSimpleList.clear();

            binding.viewFlipper.setDisplayedChild(1);
            binding.fab.setVisibility(View.VISIBLE);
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
                evSimpleList.add(new MultiTypeEvItem(tempList.get(m), VIEW_COLLAPSED));


            }

            binding.recyclerStations.setHasFixedSize(true);
            binding.recyclerStations.setAdapter(evListAdapter);
            evListAdapter.submitEvList(evSimpleList);

            tempList.clear();

            infoBoard = 1;
            binding.appbar.setExpanded(true, true);
            progbtnList.get(FuelStation.EV.ordinal()).stopProgress();


        });

        stationModel.getEvExceptionMessage().observe(this, err -> {
            stnEvTask = null;
            binding.tvEmptyview.setText(err);
            binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(FuelStation.EV.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.EV.ordinal()).resetProgress();
        });
    }

    private void locateHydroStations(Location location) {
        locationModel.getLocation().removeObserver(locationObserver);
        if(binding.fab.getVisibility() == View.VISIBLE)
            binding.fab.setVisibility(View.GONE);

        if(stnHydroTask == null || mLastLocation.distanceTo(location) > 100) {
            stnHydroTask = ThreadManager.startHydroStationTask(this, stationModel, location);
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
            progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
        });

        stationModel.getHydroExceptionMessage().observe(this, err -> {
            stnHydroTask = null;
            binding.tvEmptyview.setText(err);
            binding.viewFlipper.setDisplayedChild(2);
            progbtnList.get(FuelStation.HYDRO.ordinal()).stopProgress();
            //prevBtnId = -1;
            //progbtnList.get(FuelStation.HYDRO.ordinal()).resetProgress();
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

        return spannableString;
    }



    // Get the price info saved in the cache and show them in the price bar.
    private void createGasInfoBar() {
        // Display the average price in the gas status bar.
        float avgPrice = binding.mainTopFrame.avgPriceView.getAvgGasPrice();
        float avgDiff = binding.mainTopFrame.avgPriceView.getAvgGasDiff();
        String value = String.format("%s (%s)", avgPrice, avgDiff);
        binding.gasStatus.tvCollapsedAvgPrice.setText(value);

        // Shwo the district(sido & sigun) price which is saved in the cache directory.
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
            } catch (IOException | ClassNotFoundException e) { e.printStackTrace();}
        }
    }

    // Implement ActivityResultCallback<Intent> defined as a param in registerForActivityResult.
    private void getActivityResult(ActivityResult result) {
        // Back to the initial state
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
                log.i("notify maincontent expense feed");
                //int total = resultIntent.getIntExtra("expense", 0);
                int content = MainContentFeedAdapter.ContentType.VIEWPAGER_EXPENSE.ordinal();
                mainContentFeedAdapter.notifyItemChanged(content, autoId);
                break;

            case Constants.REQUEST_MAIN_SETTING_GENERAL:
                updateSettingResult(resultIntent);
                break;

            case Constants.REQUEST_MAIN_SETTING_RADIUS:
                defaultParams[1] = resultIntent.getStringExtra("searchRadius");
                break;

            default: log.i("startActivityForresult: %s", resultIntent); break;
        }
    }

    // Implement ActivityResult callback, the oil of which is sent from SettingPrefActivity.
    private void updateSettingResult(Intent resultIntent) {
        // If the current automobile in care has changed.
        log.i("check if the auto id changed: %s, %s", autoId, resultIntent.getIntExtra("autoId", -1));
        int autoId = resultIntent.getIntExtra("autoId", -1);

        if(autoId > -1) {
            mSettings.edit().putInt("autoId", autoId).apply();
            this.autoId = autoId;

            // Query the auto data of the switched automobile and notify the feed adapter of
            // the maintenance history.
            mRoom.settingPreferenceModel().loadPreference(autoId).observe(this, pref -> {
                log.i("new gas code: %s", pref.fuelType);
                this.gasCode = pref.fuelType;
                mainPricePagerAdapter.setFuelCode(gasCode);
                mainPricePagerAdapter.notifyItemRangeChanged(0, mainPricePagerAdapter.getItemCount());
                setGasSpinnerSelection(gasCode);

                // Refactor required.
                autoNameItem.setTitle(pref.autoName);
            });

            int content = MainContentFeedAdapter.ContentType.VIEWPAGER_EXPENSE.ordinal();
            mainContentFeedAdapter.setAutoId(autoId);
            mainContentFeedAdapter.notifyItemChanged(content, autoId);
        }

        // Update the general setting variables.
        //String userName = resultIntent.getStringExtra("userName");
        String district = resultIntent.getStringExtra("distCode");
        String searchRadius = resultIntent.getStringExtra("searchRadius");
        //if(!TextUtils.isEmpty(userName)) actionBar.setTitle(userName);
        if(!TextUtils.isEmpty(searchRadius)) defaultParams[1] = searchRadius;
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

    // Pop up the dialog to show the permission guide or the footer items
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
                binding.recyclerContents.smoothScrollToPosition(0);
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

    private String[] getDefaultParams() {
        return new String[] {
                mRoom.settingPreferenceModel().queryFuelType(autoId),
                mSettings.getString(Constants.SEARCHING_RADIUS, "2500"),
                mSettings.getString(Constants.ORDER, "2")
        };
    }
}

