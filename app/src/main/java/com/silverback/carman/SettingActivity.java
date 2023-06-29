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
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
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

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingActivity.class);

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
    public static final String PREF_FAVORITE = "carman_pref_favorite_provider";
    public static final String PREF_FAVORITE_GAS = "carman_pref_favorite_gas";
    public static final String PREF_FAVORITE_SVC = "carman_pref_favorite_svc";
    public static final String PREF_SVC_ITEMS = "carman_pref_svc_chklist";

    public static final int REQUEST_CODE_CROP = 12;
    public static final int REQUEST_PERM_CAMERA = 1000;

    // Objects
    private Intent resultIntent; //back results to MainActivity
    private SettingPreferenceEntity entity;
    //private SettingPreferenceDao.SettingPreference settingPref;
    private DocumentReference docRef;
    private SettingPrefFragment settingFragment;
    private GasPriceTask gasPriceTask;
    private FavoriteGeofenceHelper geofenceHelper;
    private List<FavProviderEntity> favList;
    private RegisterAutotDialog registerDialog;

    //private ArrayAdapter<String> spinnerAdapter;
    //private DataSetObserver dataSetObserver;
    private SettingAutoSpinnerAdapter spinnerAdapter;
    private SparseArray<String> autoNameArray;
    private JSONArray jsonDistArray;


    private ActivitySettingsBinding binding;
    //private SwitchPreferenceCompat switchCompat;
    private CarmanSwitchPreference switchPref;
    private LiveData<SettingPreferenceDao.SettingPreference> prefLiveData;

    private int requestCode;
    private int mSpinnerPos;
    private String rationale;
    private String autoInfo; //JSONArray.toString()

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
        //String userId = getUserIdFromStorage(this);
        resultIntent = new Intent();
        jsonDistArray = getDefaultDistrict();
        entity = new SettingPreferenceEntity();
        docRef = FirebaseFirestore.getInstance().collection("users").document(userId);

        autoNameArray = new SparseArray<>(Constants.MAX_REGIT_AUTO);
        mRoom.settingPreferenceModel().loadAutoNameId().observe(this, autoList -> {
            List<String> tempList = new ArrayList<>();
            for(int i = 0; i < autoList.size(); i++) {
                log.i("autoname: %s, %s", autoList.get(i).autoName, autoList.get(i).rowid);
                autoNameArray.append(autoList.get(i).rowid, autoList.get(i).autoName);
                tempList.add(i, autoList.get(i).autoName);
            }

            mSpinnerPos = autoNameArray.indexOfKey(autoId);
            log.i("mSpinnerPos: %s", mSpinnerPos);
            createAutoNameSpinner(tempList);
        });

        log.i("autoId in SettingActivity: %s", autoId);
        prefLiveData = mRoom.settingPreferenceModel().loadAutoPreference(autoId);
        prefLiveData.observe(this, new Observer<SettingPreferenceDao.SettingPreference>() {
            @Override
            public void onChanged(SettingPreferenceDao.SettingPreference preference) {
                createSettingFragment(preference);
                prefLiveData.removeObserver(this);
            }
        });

        // Register an observer that is called when changes happen to the data used by this spinner
        // adapter, which should be attacthed in createAutoNameSpinner()
//        dataSetObserver = new DataSetObserver() {
//            @Override
//            public void onChanged() {
//                super.onChanged();
//                log.i("onChaged: %s", spinnerAdapter.getItem(spinnerAdapter.getCount() - 2));
//            }
//        };
        
        // On receiving the oil of the educational dialogfragment showing the permission rationale,
        // which was invoked by shouldShowRequestPermissionRationale(), request permission again
        // if positive or show the message to tell the camera is disabled.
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
        //spinnerAdapter.unregisterDataSetObserver(dataSetObserver);
    }

    @Override
    public void onBackPressed() {
        log.i("onBackPressed in the parent activity");
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return super.onCreateOptionsMenu(menu);
    }
    /*
     * The return value should benefit when there are multiple fragments and they overrides the
     * OnOptionsItemSelected.
     * If the return value is true, the event will be consumed and won't fall through to functions
     * defined in onOptionsItemSelected overrided in other fragments. On the other hand, if the return
     * value is false, it may check that the menu id is identical and trace down to the callback
     * overrided in other fragments until it should be consumed.
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Check which fragment the parent activity contains, then if the fragment is SettingPrefFragment,
        // send back to MainActivity an intent holding preference changes when clicking the Up button.
        // Otherwise, if the parent activity contains any fragment other than SettingPrefFragment,
        // just pop the fragment off the back stack, which works like the Back command.
        if (item.getItemId() == android.R.id.home) {
            Fragment childFragment = getSupportFragmentManager().findFragmentById(R.id.frame_setting);
            if(childFragment instanceof SettingPrefFragment) {
                //int spinnerPos = binding.spinner.getSelectedItemPosition();
                log.i("current auto id: %s", autoId);
                //resultIntent.putExtra("autoId", autoId);
                setResult(requestCode, resultIntent);
                // Update the auto data if any preference change has been made to the parcelized
                // value of SettingPreference in the dao.
                //updateRoomPreference();
                finish();
                return true;

            } else {
                getSupportFragmentManager().popBackStack();
                Objects.requireNonNull(getSupportActionBar()).setTitle(getString(R.string.setting_toolbar_title));
                if(binding.spinner.getVisibility() != View.VISIBLE) binding.spinner.setVisibility(View.VISIBLE);
                return false;
            }

            // The return value should be false when it comes to the menu that adds a new service item,
            // which means this method will be handled in the SettingSvcItemFragment.
        } else return item.getItemId() != R.id.action_add_user;

    }

    /*
     * Invoked when a preference which has an associated custom (dialog)fragment is tapped. If you do not
     * implement onPreferenceStartFragment(), a fallback implementation is used instead. While this works
     * in most cases, it is strongly recommend to implement this method, thereby you can fully configure
     * transitions b/w Fragment objects and update the title in the toolbar, if applicable.
     */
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
                //String autoInfo = mRoom.settingPreferenceModel().getAutoInfo(autoId);
                log.i("auto info: %s, %s", autoId, autoInfo);
                // autoInfo should be passed when SettingPrefFragment is created.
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

    // Implement the callback which is defined in SettingPrefFragment.PreferenceChangeListener to
    // updatepreference values. The auto-related data should be stored in the room with the autoId.
    @Override
    public void onAutoPreferenceChanged(Preference preference, Object value) {
        resultIntent.putExtra("autoId", autoId);
        switch(preference.getKey()) {
            case PREF_AUTONAME:
                //autoNameList.set(autoId, (String)value);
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
                log.i("fuel type changed: %s", value);
                resultIntent.putExtra("gasCode", (String)value);
                mRoom.settingPreferenceModel().updateFuelType(autoId, (String)value);
                break;

            case "carman_pref_autodata":
                log.i("auto data changed: %s, %s", autoId, value);
                // Convert JSONArry to String to pass this to BoardActivity
                this.autoInfo = (String)value;
                if(autoInfo != null) resultIntent.putExtra("autofilter", autoInfo);

                // Update synchronously the entity in SettingAutoFragment every time any preference
                // value has changed. Thus, no need to update here.
                //mRoom.settingPreferenceModel().updateAutoInfo(autoId, autoInfo);
                break;
            default:break;
        }


    }

    // Implement the api callback defined in SharedPreferences.OnSharedPreferenceChangeListener.
    // The user-related data is stored in SharedPreferences.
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
                    log.i("district changed");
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
                log.i("PREF_GEOFENCE_NOTI CHANGED");
                switchPref = settingFragment.findPreference(key);
                boolean switchValue = sharedPreferences.getBoolean(key, false);
                log.i("switch value changed: %s", switchValue);
                // Alt to get the pref value!!!
                //boolean switchValue = switchPref.isChecked();

                geofenceHelper = new FavoriteGeofenceHelper(this);
                //favList = CarmanDatabase.getDatabaseInstance(this).favoriteModel().loadAllFavProviders();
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

     /*
    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        log.i("onItemSelected:%s", position);
        if(position == autoId)  return;

        // if the add item is selected
        if(position == spinnerAdapter.getCount() - 1) {
            if (spinnerAdapter.getCount() > Constants.MAX_REGIT_AUTO) {
                Toast.makeText(this, "No more car can be added", Toast.LENGTH_SHORT).show();
                binding.spinner.setSelection(0, true);
                return;
            } else {
                // Reset the spinner
                nameList.add(spinnerAdapter.getCount() - 1, empty);

                // TEST CODE
//                spinnerAdapter.addAll(nameList);
//                spinnerAdapter.notifyDataSetChanged();
//                spinnerAdapter.clear();


                // Create a new entity with preferences set default.
                registerNewAuto(position);
            }
        }
        // Change the autoId as another auto is selected
        this.autoId = position;
        resultIntent.putExtra("autoId", autoId);

        prefLiveData = mRoom.settingPreferenceModel().loadAutoPreference(autoId);
        prefLiveData.observe(this, new Observer<SettingPreferenceDao.SettingPreference>() {
            @Override
            public void onChanged(SettingPreferenceDao.SettingPreference preference) {
                log.i("change auto and update setting");
                updateSettingFragment(preference);
                prefLiveData.removeObserver(this);
            }
        });
    }
    @Override
    public void onNothingSelected(AdapterView<?> parent) {}
    */


    // Implement SettingAutoSpinnerAdapter(Adapter).OnClickListener/OnLongClickListener, which extends
    // BaseAdapter. Spinner usually use ArrayAdapter but it does not support OnLongClickListener.
    @Override
    public void onItemLongClicked(View view, int position) {
        // The first default item and the last item for adding a new auto must not be removed
        //if(position == 0 || position == spinnerAdapter.getCount() - 1) return;
        /*
        if(position == spinnerAdapter.getCount() - 1) return;
        else if(spinnerAdapter.getCount() == 2) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage("no more auto can be removed").show();
            return;
        }
         */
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
            log.i("AutoName SparseArray: %s", autoNameArray.keyAt(position));
            mRoom.settingPreferenceModel().deleteAutoPreference(autoNameArray.keyAt(position));
            spinnerAdapter.removeItem(autoNameArray.valueAt(position));
            autoNameArray.removeAt(position);
            spinnerAdapter.notifyDataSetChanged();
            mSpinnerPos = 0;
            updateAutoPreference(mSpinnerPos, autoNameArray.keyAt(mSpinnerPos));
            closeDropDownView();

        });

        //if(registerDialog != null) registerDialog = null;
    }


    // The autoId must be identical. Thus, the position shouldn't be used for the autoId because
    // when an item in the middle is removed and a new item is added, then the last item before
    // removing and the new added item have the same autoId if the position is used for the id.
    // For this reason, before an autoId is given, check what is the available autoId by querying
    // SettingPreference, which should be the next number of the last rowId in the table.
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
                //Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                //return;
            } else {
                args.putInt("reference", position);
                args.putString("title", getString(R.string.setting_add_auto_title));
                String msg = getString(R.string.setting_add_auto_msg);
                args.putString("message", String.format(msg, Constants.MAX_REGIT_AUTO));
            }

            registerDialog.setArguments(args);
            registerDialog.show(getSupportFragmentManager(), registerDialog.getTag());

            getSupportFragmentManager().setFragmentResultListener("add", this, (req, res) -> {
                // To be the autoId identical, query the last rowId and take the following integer
                // as a new autoId.
                int lastRowId = mRoom.settingPreferenceModel().getLastRowId();
                log.i("last rowId: %s", lastRowId);
                autoNameArray.append(lastRowId + 1, getString(R.string.pref_entry_void));
                spinnerAdapter.addItem(position, getString(R.string.pref_entry_void));
                spinnerAdapter.notifyDataSetChanged();
                mSpinnerPos = position;
                registerNewAuto(lastRowId + 1);

                // Invoke this method in registerNewAuto()
                //updateAutoPreference(position, autoNameArray.keyAt(position));
            });

        } else updateAutoPreference(position, autoNameArray.keyAt(position));

        // Close the spinner dropdown manually because, to have the item long click listener, use
        // BaseAdapter instead of ListAdapter or ArrayAdapter, the latter of whichcloses the dropdown
        // view automatically
        closeDropDownView();
        if(registerDialog != null) registerDialog = null;

    }


    private void createSettingFragment(SettingPreferenceDao.SettingPreference preference) {
        //if(binding.frameSetting.getChildCount() > 0) binding.frameSetting.removeAllViews();
        log.i("SettingPreference: %s", preference);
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

    // SpareseArray contains the autoId in the key value and the auto name in the value.
    private void updateAutoPreference(int index, int autoId) {
        log.i("auto index and id: %s, %s", index, autoId);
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
        // Add autoNames to the adapter and the autoname add item in the last position
        spinnerAdapter = new SettingAutoSpinnerAdapter(this, autoNames);
        spinnerAdapter.addItem(autoNames.size(), getString(R.string.def_auto_add));
        //spinnerAdapter.registerDataSetObserver(dataSetObserver);

        /*
        spinnerAdapter = new ArrayAdapter<String>(this, R.layout.spinner_setting_user, nameList) {
            @Override
            public boolean isEnabled(int position) {
                if(spinnerAdapter.getCount() -1 == Constants.MAX_REGIT_AUTO) {
                    return position != spinnerAdapter.getCount() - 1;
                }
                return true;
            }

            @Override
            public View getDropDownView(int position, View convertView, @NonNull ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                if(spinnerAdapter.getCount() - 1 == Constants.MAX_REGIT_AUTO) {
                    if(position == spinnerAdapter.getCount() - 1) {
                        ((TextView)view).setTextColor(Color.DKGRAY);
                    }
                } else ((TextView)view).setTextColor(Color.WHITE);
                return view;
            }
        };
         */

//        spinnerAdapter.setDropDownViewResource(R.layout.spinner_setting_user_dropdown);
//        nameList.removeAll(Collections.singleton(null));
//        spinnerAdapter.addAll(nameList);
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

    // Create SettingPreferenceEntity and insert it in the db w/ defaults. At the same time, update
    // the number of registered cars in Firestore.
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
        log.i("new auto added: %s, %s", autoNameArray.indexOfKey(autoId), autoId);

        updateAutoPreference(autoNameArray.indexOfKey(autoId), autoId);
    }

    // Update fields in SettingPreferenceEntity when preference values has changed.
    /*
    private void updateRoomPreference() {
        SettingPreferenceEntity entity = new SettingPreferenceEntity(autoId);
        entity.autoName = settingPref.autoName;
        entity.totalMileage = settingPref.totalMileage;
        entity.avgMileage = settingPref.avgMileage;
        entity.fuelType = settingPref.fuelType;
        entity.autoInfo = settingPref.autoInfo;
        mRoom.settingPreferenceModel().updatePreference(entity);
    }

     */


    // Add SettingPrefFragment and register the fragment lifecycle listener.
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
                // To prevent SettingAutoFragment from invoking the method, which leads to cause
                // NullPointerException due to no autoRef reference.
                if(fragment instanceof SettingPrefFragment){
                    if(requestCode != -1) {
                        markupPreference((PreferenceFragmentCompat)fragment, requestCode);
                    }
                }

            }}, false);
    }

    // Display the indicator for which preferrence should be set as long as the activity is invoked
    // by ActivityResultLauncher.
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

    /**
     * Permission Policy By Version
     * API 33(Android 13)+: POST_NOTIFICATION REQUIRED
     * API 31(Android 12)+: Multi-Perm: ACCESS FINE LOCATION AND ACCES COARSE LOCATION HANDLED SEPARATE.
     * API 29(Android 10): ACCESS BACKGROUND LOCATION REQUIRED.
     * API 28(Android 9) and below: NO ACCESS BACKGROUND LOCATION AND ONLY ACCESS FINE LOCATION
     */
    private void setLocationPermByVersion() {
        //switchCompat.setChecked(false);
        //this.favList = favList;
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
        log.i("check post notification permission");
        final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
        permCheckUtil.setPermissionLauncher(postLauncher, null);
        rationale = getString(R.string.rationale_notification);

        permCheckUtil.checkRuntimeSinglePerm(this, notiPerm, rationale, () -> {
            //switchCompat.setChecked(true);
            switchPref.setSummary(R.string.pref_summary_geofence);
        });
    }

    /*
     * As for Android 10(API Level 29), the system permission dialog includes an option named
     * 'Allow all the time'. However, Android 11(API Level 30) does not include the 'All all the
     * time' option in the system permission dialog. Instead users must enable background location
     * on a setting page. Thus, before moving the setting page, an educational UI should be shown.
     */
    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void checkBackgroundLocationPerm() {
        log.i("check background location permission");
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
            //else switchPref.setSummary(R.string.pref_summary_geofence);
        });
    }

    // Callback for locationLauncher which should be applied to Android 9(API Level 28) or below.
    private void reqPermCallback(Boolean isGranted) {
        switchPref.setChecked(isGranted);
//        if(isGranted) switchPref.setSummary(R.string.pref_summary_geofence);
//        else switchPref.setChecked(false);

    }

    // Callback for singleLauncher applied to Android 10(API Level 29) which requires Background
    // Location permission.
    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void reqSinglePermCallback(Boolean isGranted) {
        log.i("request single permission callback");
        switchPref.setChecked(isGranted);
        if(isGranted) {
            //switchPref.setSummary(getString(R.string.perm_bg_location));
            checkBackgroundLocationPerm();
        } //else switchPref.setChecked(false);
    }

    // Callback for multiLauncher applied to Android 12(API Level 31) which required fine location
    // and coarse location permission selectively.
    @RequiresApi(api = Build.VERSION_CODES.S)
    private void reqMultiPermCallback(Map<String, Boolean> result) {
        log.i("request multi permission callback");
        boolean isGranted = false;
        for(Boolean b : result.values()) isGranted = b;
        log.i("multiperm callback: %s", isGranted);
        //switchPref.setChecked(isGranted);
        if(isGranted) {
            //switchPref.setSummary(getString(R.string.perm_bg_location));
            checkBackgroundLocationPerm();
        } //else switchPref.setChecked(false);
    }

    // Callback for backgroundLauncher
    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void reqBackgroundPermCallback(Boolean isGranted) {
        log.i("request background permission callback: %s", isGranted);
        switchPref.setChecked(isGranted);

        if(isGranted) {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                checkPostNotificationPerm();
            } else {
                switchPref.setChecked(true);
                //switchPref.setSummary(R.string.pref_summary_geofence);
            }
        } else {
            //switchPref.setSummary(R.string.perm_bg_location);
            switchPref.setChecked(false);
        }
    }

    // Callback for postLauncher
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void reqNotiPermCallback(Boolean isGranted) {
        log.i("request post notification callback: %s", isGranted);
        switchPref.setChecked(isGranted);

        /*
        if(isGranted) switchPref.setSummary(R.string.pref_summary_geofence);
        else {
            //switchPref.setSummary(R.string.rationale_notification);
            //switchPref.setChecked(false);
        }

         */
    }

    // Invoked by selecting cancel button in the rationale bottomsheet dialog, which is instantiated
    // in PermissionCheckUtil
    public void cancelBackgroundLocationPerm() {
        log.i("getBottomSheetResult");
        switchPref.setChecked(false);
    }


    // Upload the cropped user image, the uri of which is saved in the internal storage, to Firebase
    // storage, then move on to get the download url. The url, in turn, is uploaded to "user" collection
    // of Firesotre. When the uploading process completes, put the uri in SharedPreferenes.
    // At the same time, the new uri has to be uploaded in the documents written by the user.
    //@SuppressWarnings("ThrowableResultOfMethodCallIgnored")
    /*
    public void uploadUserImageToFirebase(Uri uri) {
        log.i("user id of Image upaloading: %s", userId);
        // Instantiate Firebase Storage.
        final StorageReference userImgRef = storage.getReference().child("user_pic/" + userId + ".png");
        // Delete the file from FireStorage and, if successful, it goes to FireStore to delete the
        // Url of the image.
        if(uri == null) {
            userImgRef.delete().addOnSuccessListener(aVoid -> {
                // Delete(update) the document with null value.
                //DocumentReference docref = mDB.collection("users").document(userId);
                docRef.update("user_pic", null).addOnSuccessListener(bVoid -> {
                    final String msg = getString(R.string.pref_snackbar_image_deleted);
                    Snackbar.make(frameLayout, msg, Snackbar.LENGTH_SHORT).show();
                }).addOnFailureListener(Throwable::printStackTrace);
            }).addOnFailureListener(Throwable::printStackTrace);
            return;
        }

        // Upload a new user image file to Firebase.Storage.
        UploadTask uploadTask = userImgRef.putFile(uri);
        uploadTask.addOnProgressListener(listener -> log.i("progresslistener"))
                .addOnSuccessListener(taskSnapshot -> log.i("task succeeded"))
                .addOnFailureListener(e -> log.e("Upload failed"));

        // On completing upload, return the download url which goes to Firebase.Firestore
        uploadTask.continueWithTask(task -> userImgRef.getDownloadUrl()).addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                downloadUserImageUri = task.getResult();
                Map<String, String> uriUserImage = new HashMap<>();
                uriUserImage.put("user_pic", downloadUserImageUri.toString());

                // Update the "user_pic" field of the document in the "users" collection
                docRef.set(uriUserImage, SetOptions.merge()).addOnCompleteListener(userimgTask -> {
                    if(userimgTask.isSuccessful()) {
                        mSettings.edit().putString(Constants.USER_IMAGE, uri.toString()).apply();
                        applyImageResourceUtil.applyGlideToDrawable(
                                uri.toString(), Constants.ICON_SIZE_PREFERENCE, imgModel);
                    }
                });

                // Update the user image in the posting items wrtiiten by the user.
                // Consider that all documents should be updated. Otherwise, limit condition would
                // be added.
                mDB.collection("user_post").whereEqualTo("user_id", userId).get()
                        .addOnCompleteListener(postTask -> {
                            if(postTask.isSuccessful() && postTask.getResult() != null) {
                                for(QueryDocumentSnapshot document : postTask.getResult()) {
                                    DocumentReference docRef = document.getReference();
                                    docRef.update("user_pic", downloadUserImageUri.toString());
                                }
                            }
                        });
            }
        });
    }

     */

}