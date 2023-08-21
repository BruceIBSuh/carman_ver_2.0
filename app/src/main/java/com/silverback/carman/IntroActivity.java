package com.silverback.carman;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.ads.MobileAds;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.remoteconfig.ConfigUpdate;
import com.google.firebase.remoteconfig.ConfigUpdateListener;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;
import com.silverback.carman.database.SettingPreferenceEntity;
import com.silverback.carman.databinding.ActivityIntroBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.DistrictDownloadTask;
import com.silverback.carman.threads.GasPriceTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.OpinetViewModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class IntroActivity extends BaseActivity  {

    private static final LoggingHelper log = LoggingHelperFactory.create(IntroActivity.class);

    private ActivityIntroBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore firestore;
    private GasPriceTask gasPriceTask;
    private DistrictDownloadTask distCodeTask;
    private OpinetViewModel opinetModel;
    private AlertDialog alertDialog;
    private String[] defaultDistrict;
    private boolean isFirstInit;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        final String versionName = getPackageVersionName();
        if(!TextUtils.isEmpty(versionName)) binding.tvVersion.setText(versionName);

        mAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        updateRemoteConfigDefaults();


        if(getIntent().getBooleanExtra("isGeofencing", false)) {
            binding.pbIntro.setVisibility(View.VISIBLE);
            regularInitProcess();
        }


        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        defaultDistrict = getResources().getStringArray(R.array.default_district);

        binding.btnStart.setOnClickListener(view -> {
            binding.pbIntro.setVisibility(View.VISIBLE);
            binding.viewStarterOn.setVisibility(View.VISIBLE);

            if(!isNetworkConnected) {
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setIcon(R.drawable.ic_error)
                        .setTitle(R.string.err_title_network)
                        .setMessage(R.string.errror_no_network);

                alertDialog = builder.create();
                alertDialog.show();

                alertDialog.setOnDismissListener(dialog -> {
                    binding.pbIntro.setVisibility(View.GONE);
                    binding.viewStarterOn.setVisibility(View.GONE);
                });

            } else {
                new Thread(() -> MobileAds.initialize(IntroActivity.this)).start();
                if(TextUtils.isEmpty(userId)) firstInitProcess();
                else regularInitProcess();
            }
        });


    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if(distCodeTask != null) distCodeTask = null;
        if(gasPriceTask != null) gasPriceTask = null;
        if(alertDialog != null) alertDialog.dismiss();
    }

    private void firstInitProcess() {
        mAuth.signInAnonymously().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                FirebaseUser firebaseUser = mAuth.getCurrentUser();
                if(firebaseUser == null || mAuth.getUid() == null) return;

                this.isFirstInit = true;
                this.userId = mAuth.getUid();

                Map<String, Object> userData = new HashMap<>();
                userData.put("install", FieldValue.serverTimestamp());
                userData.put("device", Arrays.asList(Build.MANUFACTURER, Build.MODEL, Build.VERSION.SDK_INT));
                userData.put("num_cars", 1);
                userData.put("last_login", null);
                userData.put("last_logout", null);

                final DocumentReference docRef = firestore.collection("users").document(userId);
                docRef.set(userData).addOnSuccessListener(aVoid -> {
                    try (FileOutputStream fos = openFileOutput("userId", Context.MODE_PRIVATE)){
                        fos.write(userId.getBytes());
                    } catch (IOException | SecurityException e) { e.printStackTrace();}
                });

                JSONArray jsonDistArray = new JSONArray(Arrays.asList(getResources()
                        .getStringArray(R.array.default_district)));
                mSettings.edit().putString(Constants.DISTRICT, jsonDistArray.toString()).apply();

                JSONArray jsonServiceItemArray = setDefaultServiceItems();
                mSettings.edit().putString(Constants.SERVICE_ITEMS, jsonServiceItemArray.toString()).apply();

                mSettings.edit().putLong("install_time", System.currentTimeMillis()).apply();

                SettingPreferenceEntity entity = new SettingPreferenceEntity();
                entity.autoId = 0;
                entity.autoName = getString(R.string.def_autoname);
                entity.autoInfo = null;
                entity.fuelType = getResources().getStringArray(R.array.spinner_fuel_code)[0];
                entity.avgMileage = 5000;
                entity.totalMileage = 5000;
                mRoom.settingPreferenceModel().insertAuto(entity);

                distCodeTask = ThreadManager.saveDistrictCodeTask(this, opinetModel);
                opinetModel.distCodeComplete().observe(this, isComplete -> {
                    try {
                        if(isComplete) regularInitProcess();
                        else throw new FileNotFoundException();

                    } catch(FileNotFoundException e) {
                        e.printStackTrace();
                        Toast.makeText(this, R.string.err_intro_distcode, Toast.LENGTH_SHORT).show();
                        regularInitProcess();
                    }
                });

            } else {
                String msg = getString(R.string.err_no_server);
                Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_INDEFINITE);
                snackbar.setAction(R.string.btn_confirm, v -> {
                    if(alertDialog != null) alertDialog.dismiss();
                    binding.pbIntro.setVisibility(View.GONE);
                    binding.viewStarterOn.setVisibility(View.GONE);
                });
                snackbar.show();
            }
        });

    }

    private void regularInitProcess() {
        DocumentReference userRef = firestore.collection("users").document(userId);
        userRef.update("last_login",  FieldValue.serverTimestamp());

        Intent mainIntent = new Intent(this, MainActivity.class);
        mainIntent.putExtra("isFirstInit", isFirstInit);
        mainIntent.putExtra("userId", userId);
        mainIntent.putExtra("autoId", autoId);

        if(checkPriceUpdate()) {
            JSONArray json = getDefaultDistrict();
            String sigunCode = (json == null) ? defaultDistrict[2] : json.optString(2);
            gasPriceTask = ThreadManager.startGasPriceTask(this, opinetModel, sigunCode);
            opinetModel.districtPriceDone().observe(this, isSaved -> {
                try {
                    if(isSaved) {
                        mSettings.edit().putLong(Constants.OPINET_UPDATE_TIME, System.currentTimeMillis()).apply();
                    } else throw new FileNotFoundException();

                } catch (FileNotFoundException e) { e.printStackTrace();}

                mainIntent.putExtra("isGasPriceSaved", isSaved);
                startActivity(mainIntent);
                finish();
            });

        } else {
            startActivity(mainIntent);
            finish();
        }
    }

    private JSONArray setDefaultServiceItems() {
        JSONArray jsonArray = new JSONArray();
        try {
            jsonArray.put(0, createJsonSvcItemObject("엔진오일 및 오일필터", 5000, 6));
            jsonArray.put(1, createJsonSvcItemObject("에어클리너", 5000, 6));
            jsonArray.put(2, createJsonSvcItemObject("에어컨 필터", 3000, 6));
            jsonArray.put(3, createJsonSvcItemObject("에어컨 가스", 5000, 6));
            jsonArray.put(4, createJsonSvcItemObject("냉각수", 10000, 12));
            jsonArray.put(5, createJsonSvcItemObject("얼라인먼트", 10000, 12));
            jsonArray.put(6, createJsonSvcItemObject("타이어 위치 교환", 25000, 30));
            jsonArray.put(7, createJsonSvcItemObject("타이어 교체", 50000, 60));
            jsonArray.put(8, createJsonSvcItemObject("브레이크 패드", 20000, 24));
            jsonArray.put(9, createJsonSvcItemObject("브레이크 라이닝", 10000, 12));
            jsonArray.put(10, createJsonSvcItemObject("배터리 교체", 70000, 84));
            jsonArray.put(11, createJsonSvcItemObject("트랜스미션오일 교체", 50000, 60));
            jsonArray.put(12, createJsonSvcItemObject("타이밍벨트", 70000, 84));
        } catch(JSONException e) { e.printStackTrace();}

        return jsonArray;
    }

    public static JSONObject createJsonSvcItemObject(String name, int mileage, int month) throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("name", name);
        jsonObject.put("mileage", mileage);
        jsonObject.put("month", month);

        return jsonObject;
    }


    public boolean checkPriceUpdate() {
        long currentTime = System.currentTimeMillis();
        long lastUpdate = mSettings.getLong(Constants.OPINET_UPDATE_TIME, 0L);
        return (currentTime - lastUpdate) > Constants.OPINET_UPDATE_INTERVAL;
    }

    private String getPackageVersionName() {
        try {
            PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return pInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return getString(R.string.map_ev_void);
        }
    }

    private void updateRemoteConfigDefaults() {
        FirebaseRemoteConfig mFirebaseRemoteConfig = FirebaseRemoteConfig.getInstance();
        FirebaseRemoteConfigSettings configSettings = new FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(3600)
                .build();
        mFirebaseRemoteConfig.setConfigSettingsAsync(configSettings);

        mFirebaseRemoteConfig.setDefaultsAsync(R.xml.remote_config_defaults);
        Constants.AD_POSITION = (int)mFirebaseRemoteConfig.getLong("ad_insert_position");
        Constants.GEOFENCE_RADIUS = (int)mFirebaseRemoteConfig.getLong("geofence_radius");
        Constants.UPDATE_STATION_DISTANCE = (int)mFirebaseRemoteConfig.getLong("update_station_distance");
        Constants.MAX_REGIT_AUTO = (int)mFirebaseRemoteConfig.getLong("max_regit_auto");
        Constants.MAX_FAVORITE = (int)mFirebaseRemoteConfig.getLong("max_fav_stations");
        Constants.MAP_GAS_SCALE = (int)mFirebaseRemoteConfig.getLong("map_gas_scale");
        Constants.MAP_EV_SCALE = (int)mFirebaseRemoteConfig.getLong("map_ev_scale");
        Constants.MAP_HYDRO_SCALE = (int)mFirebaseRemoteConfig.getLong("map_hydro_scale");
        Constants.GEOFENCE_SNOOZE_DURATION = (int)mFirebaseRemoteConfig.getLong("geofence_snooze");
        Constants.OPINET_UPDATE_INTERVAL = mFirebaseRemoteConfig.getLong("opinet_update_interval");


        mFirebaseRemoteConfig.fetchAndActivate().addOnCompleteListener(this, task -> {

            if(task.isSuccessful()) {
                boolean updated = task.getResult();
            } else {
                log.i("fetch and activate failed");
            }
        });

        mFirebaseRemoteConfig.addOnConfigUpdateListener(new ConfigUpdateListener() {
            @Override
            public void onUpdate(@NonNull ConfigUpdate configUpdate) {
                log.i("Updated keys: %s", configUpdate.getUpdatedKeys());
                mFirebaseRemoteConfig.activate().addOnCompleteListener(task -> {
                    if(task.isComplete()) log.i("listen to the updated defaults");
                });
            }

            @Override
            public void onError(@NonNull FirebaseRemoteConfigException error) {

            }
        });
    }


}
