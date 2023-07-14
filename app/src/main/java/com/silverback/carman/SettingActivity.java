package com.silverback.carman;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Spinner;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.adapters.SettingAutoSpinnerAdapter;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.database.SettingPreferenceDao;
import com.silverback.carman.database.SettingPreferenceEntity;
import com.silverback.carman.databinding.ActivitySettingsBinding;
import com.silverback.carman.dialogs.RegisterAutotDialog;
import com.silverback.carman.fragments.SettingPrefFragment;
import com.silverback.carman.threads.GasPriceTask;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.views.CarmanSwitchPreference;

import org.json.JSONArray;
import org.json.JSONException;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


/**
 * This activity contains PreferenceFragmentCompat which is a special fragment to persist values
 * of preferences in SharedPreferences. Any value that has changed will be back to MainActivty
 * b/c this activity has been started by startActivityForResult() in MainActivity.
 */

public class SettingActivity extends BaseActivity implements
        SettingAutoSpinnerAdapter.ItemClickListener,
        SettingPrefFragment.PreferenceChangeListener,
        PreferenceFragmentCompat.OnPreferenceStartFragmentCallback,
        SharedPreferences.OnSharedPreferenceChangeListener {

    public static final String PREF_USERNAME = "carman_pref_username";
    public static final String PREF_AUTONAME = "carman_pref_autoname";
    public static final String PREF_AUTODATA = "carman_pref_autodata";
    //public static final String PREF_AUTOMODEL = "carman_pref_automodel";
    //public static final String PREF_AUTOMAKER = "carman_pref_automaker";
    //public static final String PREF_AUTOTYPE = "carman_pref_autotype";
    //public static final String PREF_AUTOYEAR = "carman_pref_autoyear";
    //public static final String PREF_ENGINETYPE = "carman_pref_enginetype";
    public static final String PREF_ODOMETER = "carman_pref_odometer";
    public static final String PREF_MILEAGE_YEAR = "carman_pref_avg_mileage";
    public static final String PREF_DISTRICT ="carman_pref_district";
    public static final String PREF_FUELTYPE = "carman_pref_ls_fuel";
    public static final String PREF_SEARCH_RADIUS = "carman_pref_searching_radius";
    public static final String PREF_GEOFENCE_NOTI = "carman_pref_geofence_notification";
    public static final String PREF_USER_IMAGE = "carman_pref_userpic";
    //public static final String PREF_FAVORITE = "carman_pref_favorite_provider";
    public static final String PREF_FAVORITE_GAS = "carman_pref_favorite_gas";
    public static final String PREF_FAVORITE_SVC = "carman_pref_favorite_svc";
    public static final String PREF_SVC_ITEMS = "carman_pref_svc_chklist";

    public static final int REQUEST_CODE_CROP = 12;
    public static final int REQUEST_PERM_CAMERA = 1000;

    private Intent resultIntent;
    private SettingPreferenceEntity entity;
    private DocumentReference docRef;
    private SettingPrefFragment settingFragment;
    private GasPriceTask gasPriceTask;
    private FavoriteGeofenceHelper geofenceHelper;
    private List<FavProviderEntity> favList;
    private RegisterAutotDialog registerDialog;
    private SettingAutoSpinnerAdapter spinnerAdapter;
    private SparseArray<String> autoNameArray;
    private JSONArray jsonDistArray;


    private ActivitySettingsBinding binding;
    private CarmanSwitchPreference switchPref;
    private LiveData<SettingPreferenceDao.SettingPreference> prefLiveData;

    private int requestCode;
    private int mSpinnerPos;
    private String rationale;
    private String autoInfo;

    private final ActivityResultLauncher<String> locationLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::reqPermCallback);

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private final ActivityResultLauncher<String> singleLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::reqSinglePermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::reqMultiPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.Q)
    private final ActivityResultLauncher<String> backgroundLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::reqBackgroundPermCallback);

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private final ActivityResultLauncher<String> postLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::reqNotiPermCallback);


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.settingToolbar);
        assert getSupportActionBar() != null;
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(getString(R.string.setting_toolbar_title));

        if(getIntent() != null) requestCode = getIntent().getIntExtra("caller", -1);
        resultIntent = new Intent();
        jsonDistArray = getDefaultDistrict();
        entity = new SettingPreferenceEntity();
        docRef = FirebaseFirestore.getInstance().collection("users").document(userId);

        autoNameArray = new SparseArray<>(Constants.MAX_REGIT_AUTO);
        mRoom.settingPreferenceModel().loadAutoNameId().observe(this, autoList -> {
            List<String> tempList = new ArrayList<>();
            for(int i = 0; i < autoList.size(); i++) {
                autoNameArray.append(autoList.get(i).rowid, autoList.get(i).autoName);
                tempList.add(i, autoList.get(i).autoName);
            }

            mSpinnerPos = autoNameArray.indexOfKey(autoId);
            createAutoNameSpinner(tempList);
        });

        prefLiveData = mRoom.settingPreferenceModel().loadAutoPreference(autoId);
        prefLiveData.observe(this, new Observer<SettingPreferenceDao.SettingPreference>() {
            @Override
            public void onChanged(SettingPreferenceDao.SettingPreference preference) {
                createSettingFragment(preference);
                prefLiveData.removeObserver(this);
            }
        });

        FragmentSharedModel fragmentModel = new ViewModelProvider(this).get(FragmentSharedModel.class);
        fragmentModel.getPermission().observe(this, isPermitted -> {
            if(isPermitted) {
                final String cameraPerm = Manifest.permission.CAMERA;
                ActivityCompat.requestPermissions(this, new String[]{cameraPerm}, REQUEST_PERM_CAMERA);
            } else {
                final String msg = getString(R.string.perm_msg_camera);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle savedInstanceState) {
        super.onSaveInstanceState(savedInstanceState);
    }

    @Override
    public void onResume(){
        super.onResume();
        mSettings.registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        mSettings.unregisterOnSharedPreferenceChangeListener(this);
        if(gasPriceTask != null) gasPriceTask = null;
    }

    @Override
    public void onBackPressed() {}

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Fragment childFragment = getSupportFragmentManager().findFragmentById(R.id.frame_setting);
            if(childFragment instanceof SettingPrefFragment) {
                setResult(requestCode, resultIntent);
                finish();
                return true;

            } else {
                getSupportFragmentManager().popBackStack();
                Objects.requireNonNull(getSupportActionBar()).setTitle(getString(R.string.setting_toolbar_title));
                if(binding.spinner.getVisibility() != View.VISIBLE) binding.spinner.setVisibility(View.VISIBLE);
                return false;
            }

        } else return item.getItemId() != R.id.action_add_user;

    }

    @Override
    public boolean onPreferenceStartFragment(@NonNull PreferenceFragmentCompat caller, Preference pref) {
        final Fragment fragment = getSupportFragmentManager()
                .getFragmentFactory()
                .instantiate(getClassLoader(), Objects.requireNonNull(pref.getFragment()));

        Bundle args = pref.getExtras();
        String title;
        binding.spinner.setVisibility(View.GONE);

        switch(pref.getKey()) {
            case PREF_FAVORITE_GAS:
                args.putInt("category", Constants.GAS);
                title = getString(R.string.pref_favorite_gas);
                break;
            case PREF_FAVORITE_SVC:
                args.putInt("category", Constants.SVC);
                title = getString(R.string.pref_favorite_svc);
                break;
            case PREF_AUTODATA:
                title = getString(R.string.pref_auto_title);
                args.putInt("autoId", autoId);
                args.putString("autoInfo", autoInfo);

                break;
            case PREF_SVC_ITEMS:
                title = getString(R.string.pref_service_chklist);
                break;
            default: title = null;
        }

        Objects.requireNonNull(getSupportActionBar()).setTitle(title);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        fragment.setArguments(args);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.frame_setting, fragment)
                .addToBackStack(null)
                .commit();

        return true;
    }

    @Override
    public void onAutoPreferenceChanged(Preference preference, Object value) {
        resultIntent.putExtra("autoId", autoId);
        switch(preference.getKey()) {
            case PREF_AUTONAME:
                spinnerAdapter.changeItem(autoNameArray.indexOfKey(autoId), (String) value);
                spinnerAdapter.notifyDataSetChanged();
                resultIntent.putExtra("autoName", (String)value);
                mRoom.settingPreferenceModel().updateAutoName(autoId, (String)value);
                break;

            case "totalMileage":
                resultIntent.putExtra("totalMileage", (int)value);
                mRoom.settingPreferenceModel().updateTotalMileage(autoId, (int)value);
                break;

            case "avgMileage":
                mRoom.settingPreferenceModel().updateAvgMileage(autoId, (int)value);
                break;

            case "fuelType":
                resultIntent.putExtra("gasCode", (String)value);
                mRoom.settingPreferenceModel().updateFuelType(autoId, (String)value);
                break;

            case "carman_pref_autodata":
                this.autoInfo = (String)value;
                if(autoInfo != null) resultIntent.putExtra("autofilter", autoInfo);
                break;

            default:break;
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        resultIntent.putExtra("autoId", autoId);
        switch(key) {
            case PREF_USERNAME:
                String userName = sharedPreferences.getString(key, null);
                if(!TextUtils.isEmpty(userName)) resultIntent.putExtra("userName", userName);
                break;

            case PREF_DISTRICT:
                try {
                    String jsonDist = sharedPreferences.getString(key, null);
                    JSONArray jsonDistArray = new JSONArray(jsonDist);
                    String distCode = jsonDistArray.optString(2);
                    resultIntent.putExtra("distCode", distCode);
                } catch(JSONException e) {e.printStackTrace();}
                break;

            case PREF_SEARCH_RADIUS:
                String radius = sharedPreferences.getString(key, null);
                resultIntent.putExtra("searchRadius", radius);
                break;

            case PREF_GEOFENCE_NOTI:
                switchPref = settingFragment.findPreference(key);
                boolean switchValue = sharedPreferences.getBoolean(key, false);

                geofenceHelper = new FavoriteGeofenceHelper(this);
                favList = mRoom.favoriteModel().loadAllFavProviders();

                if(switchValue) setLocationPermByVersion();
                else {
                    for(FavProviderEntity entity : favList) {
                        geofenceHelper.removeFavoriteGeofence(entity.stationId);
                    }
                }

                break;

            case PREF_USER_IMAGE:
                String userImage = sharedPreferences.getString(key, null);
                resultIntent.putExtra("userImage", userImage);
                break;
        }


    }

    @Override
    public void onItemLongClicked(View view, int position) {
        if(position == spinnerAdapter.getCount() - 1) return;

        String title, message;
        if(position == 0) {
            title = autoNameArray.valueAt(position);
            message = getString(R.string.setting_delete_default);
        } else {
            title = String.format("%s : %s", getString(R.string.alert), autoNameArray.valueAt(position));
            message = getString(R.string.setting_delete_auto);
        }

        Bundle args = new Bundle();
        args.putBoolean("longclick", true);
        args.putString("title", title);
        args.putString("message", message);
        args.putInt("reference", position);


        if(registerDialog == null) registerDialog = new RegisterAutotDialog();
        registerDialog.setArguments(args);
        registerDialog.show(getSupportFragmentManager(), registerDialog.getTag());

        getSupportFragmentManager().setFragmentResultListener("delete", this, (req, res) -> {
            mRoom.settingPreferenceModel().deleteAutoPreference(autoNameArray.keyAt(position));
            spinnerAdapter.removeItem(autoNameArray.valueAt(position));
            autoNameArray.removeAt(position);
            spinnerAdapter.notifyDataSetChanged();
            mSpinnerPos = 0;
            updateAutoPreference(mSpinnerPos, autoNameArray.keyAt(mSpinnerPos));
            closeDropDownView();

        });
    }

    @Override
    public void onItemClicked(View view, int position) {
        if(position == spinnerAdapter.getCount() - 1) {
            if(registerDialog == null) registerDialog = new RegisterAutotDialog();
            Bundle args = new Bundle();
            args.putBoolean("longclick", false);

            if (spinnerAdapter.getCount() > Constants.MAX_REGIT_AUTO) {
                args.putInt("reference", spinnerAdapter.getCount());
                args.putString("title", getString(R.string.setting_add_auto_title));
                String msg = getString(R.string.setting_msg_no_auto_added);
                args.putString("message", String.format(msg, Constants.MAX_REGIT_AUTO));
            } else {
                args.putInt("reference", position);
                args.putString("title", getString(R.string.setting_add_auto_title));
                String msg = getString(R.string.setting_add_auto_msg);
                args.putString("message", String.format(msg, Constants.MAX_REGIT_AUTO));
            }

            registerDialog.setArguments(args);
            registerDialog.show(getSupportFragmentManager(), registerDialog.getTag());

            getSupportFragmentManager().setFragmentResultListener("add", this, (req, res) -> {
                int lastRowId = mRoom.settingPreferenceModel().getLastRowId();
                autoNameArray.append(lastRowId + 1, getString(R.string.pref_entry_void));
                spinnerAdapter.addItem(position, getString(R.string.pref_entry_void));
                spinnerAdapter.notifyDataSetChanged();
                mSpinnerPos = position;
                registerNewAuto(lastRowId + 1);
            });

        } else updateAutoPreference(position, autoNameArray.keyAt(position));

        closeDropDownView();
        if(registerDialog != null) registerDialog = null;
    }


    private void createSettingFragment(SettingPreferenceDao.SettingPreference preference) {
        settingFragment = new SettingPrefFragment(this);
        if(preference != null) this.autoInfo = preference.autoInfo;

        Bundle bundle = new Bundle();
        bundle.putString("userId", userId);
        bundle.putInt("autoId", autoId);
        bundle.putString("district", jsonDistArray.toString());
        bundle.putParcelable("autoData", preference);
        settingFragment.setArguments(bundle);

        addPreferenceFragment(getSupportFragmentManager(), settingFragment);
    }

    private void updateAutoPreference(int index, int autoId) {
        this.autoId = autoId;
        resultIntent.putExtra("autoId", autoId);
        prefLiveData = mRoom.settingPreferenceModel().loadAutoPreference(autoId);
        prefLiveData.observe(this, new Observer<SettingPreferenceDao.SettingPreference>() {
            @Override
            public void onChanged(SettingPreferenceDao.SettingPreference preference) {
                SettingActivity.this.autoInfo = preference.autoInfo;
                settingFragment.updateAutoInfo(preference);
                binding.spinner.setSelection(index, true);
                prefLiveData.removeObserver(this);
            }
        });
    }

    private void createAutoNameSpinner(List<String> autoNames) {
        spinnerAdapter = new SettingAutoSpinnerAdapter(this, autoNames);
        spinnerAdapter.addItem(autoNames.size(), getString(R.string.def_auto_add));

        binding.spinner.setAdapter(spinnerAdapter);
        binding.spinner.setSelection(mSpinnerPos);
    }

    // Spinner is supposed to use View.OnItemSelectedListener, which closes the dropdown view
    // when clicking an item. Here, for the purpose of using View.OnLongClickListener, this
    // spinner uses the click listener, which requires to manually close the dropdown view using
    // the Spinner protected method.
    private void closeDropDownView() {
        try {
            Method method = Spinner.class.getDeclaredMethod("onDetachedFromWindow");
            method.setAccessible(true);
            method.invoke(binding.spinner);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void registerNewAuto(int autoId) {
        entity = new SettingPreferenceEntity();
        entity.autoId = autoId;
        entity.autoName = getString(R.string.pref_entry_void);
        entity.autoInfo = null;
        entity.fuelType = getResources().getStringArray(R.array.spinner_fuel_code)[0];
        entity.totalMileage = 5000;
        entity.avgMileage = 5000;
        mRoom.settingPreferenceModel().insertAuto(entity);

        Map<String, Object> updateNum = new HashMap<>();
        updateNum.put("num_cars", FieldValue.increment(1));
        docRef.update(updateNum).addOnFailureListener(Throwable::printStackTrace);

        updateAutoPreference(autoNameArray.indexOfKey(autoId), autoId);
    }

    private void addPreferenceFragment(FragmentManager fm, PreferenceFragmentCompat fragment) {
        fm.beginTransaction().replace(R.id.frame_setting, fragment, fragment.getTag())
                .addToBackStack(null)
                .commit();

        fm.registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentAttached(@NonNull FragmentManager fm,
                                           @NonNull Fragment f, @NonNull Context context) {
                super.onFragmentAttached(fm, f, context);
            }

            @Override
            public void onFragmentViewCreated(
                    @NonNull FragmentManager fm, @NonNull Fragment fragment, @NonNull View v,
                    @Nullable Bundle savedInstanceState) {
                super.onFragmentViewCreated(fm, fragment, v, savedInstanceState);
                if(fragment instanceof SettingPrefFragment){
                    if(requestCode != -1) {
                        markupPreference((PreferenceFragmentCompat)fragment, requestCode);
                    }
                }

            }}, false);
    }

    private void markupPreference(PreferenceFragmentCompat fragment, int caller) {
        switch(caller) {
            case Constants.REQUEST_BOARD_SETTING_USERNAME: case Constants.REQUEST_EXPENSE_SETTING_USERNAME:
                Preference namePref = fragment.findPreference(Constants.USER_NAME);
                Objects.requireNonNull(namePref).setIcon(R.drawable.setting_arrow_indicator);
                break;

            case Constants.REQUEST_BOARD_SETTING_AUTOCLUB:
                Preference autoPref = fragment.findPreference(PREF_AUTODATA);
                Objects.requireNonNull(autoPref).setIcon(R.drawable.setting_arrow_indicator);
                break;

            case Constants.REQUEST_MAIN_SETTING_RADIUS:
                Preference radiusPref = fragment.findPreference(PREF_SEARCH_RADIUS);
                Objects.requireNonNull(radiusPref).setIcon(R.drawable.setting_arrow_indicator);
                break;
        }
    }

    private void setLocationPermByVersion() {
        rationale = getString(R.string.perm_fine_location);

        String[] perms = new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permCheckUtil.setPermissionLauncher(singleLauncher, multiLauncher);
            permCheckUtil.checkRuntimeMultiPerm(this, perms, rationale, this::checkBackgroundLocationPerm);

        } else if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permCheckUtil.setPermissionLauncher(singleLauncher, null);
            permCheckUtil.checkRuntimeSinglePerm(this, perms[0], rationale, this::checkBackgroundLocationPerm);

        } else {
            permCheckUtil.setPermissionLauncher(locationLauncher, null);
            permCheckUtil.checkRuntimeSinglePerm(this, perms[0], rationale, () -> {
                for (FavProviderEntity entity : favList) geofenceHelper.addFavoriteGeofence(entity);
            });
        }
    }


    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void checkPostNotificationPerm() {
        final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
        permCheckUtil.setPermissionLauncher(postLauncher, null);
        rationale = getString(R.string.rationale_notification);

        permCheckUtil.checkRuntimeSinglePerm(this, notiPerm, rationale, () ->
                switchPref.setSummary(R.string.pref_summary_geofence)
        );
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void checkBackgroundLocationPerm() {
        String backgroundLocationPerm = Manifest.permission.ACCESS_BACKGROUND_LOCATION;
        permCheckUtil.setPermissionLauncher(backgroundLauncher, null);
        rationale = getString(R.string.perm_background_location);

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            String optionLabel = getPackageManager().getBackgroundPermissionOptionLabel().toString();
            rationale += "\n" + optionLabel;
        }

        permCheckUtil.checkRuntimeSinglePerm(this, backgroundLocationPerm, rationale, () -> {
            for(FavProviderEntity entity : favList) geofenceHelper.addFavoriteGeofence(entity);
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) checkPostNotificationPerm();
        });
    }

    private void reqPermCallback(Boolean isGranted) {
        switchPref.setChecked(isGranted);
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void reqSinglePermCallback(Boolean isGranted) {
        switchPref.setChecked(isGranted);
        if(isGranted) {
            checkBackgroundLocationPerm();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void reqMultiPermCallback(Map<String, Boolean> result) {
        boolean isGranted = false;
        for(Boolean b : result.values()) isGranted = b;

        if(isGranted) {
            checkBackgroundLocationPerm();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void reqBackgroundPermCallback(Boolean isGranted) {
        switchPref.setChecked(isGranted);

        if(isGranted) {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) checkPostNotificationPerm();
            else switchPref.setChecked(true);
        } else switchPref.setChecked(false);
    }

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void reqNotiPermCallback(Boolean isGranted) {
        switchPref.setChecked(isGranted);
    }

    public void cancelBackgroundLocationPerm() {
        switchPref.setChecked(false);
    }
}