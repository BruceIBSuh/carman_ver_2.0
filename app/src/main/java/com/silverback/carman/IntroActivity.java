package com.silverback.carman;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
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

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.http.Url;

public class IntroActivity extends BaseActivity  {
    private static final LoggingHelper log = LoggingHelperFactory.create(IntroActivity.class);

    // Objects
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

        // Instantiate objects.
        mAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);

        //isFirstInit = false;
        defaultDistrict = getResources().getStringArray(R.array.default_district);

        // The activity is restarted from ExpenseActivity as it has been initiated by clicking
        // the Geofence notification.
        if(getIntent().getBooleanExtra("isGeofencing", false)) {
            binding.pbIntro.setVisibility(View.VISIBLE);
            regularInitProcess();
        }


        // TEST CODING for downloading the ending ads
//        ExecutorService executorService = Executors.newSingleThreadExecutor();
//        Handler handler = new Handler(Looper.getMainLooper());
//        executorService.execute(this::downloadEndingAd);
        new Thread(this::downloadEndingAd).start();

        // On clicking the start button, fork the process into the first launching or the regular
        // process depending upon whether the Firebase anonymous authentication is registered.
        binding.btnStart.setOnClickListener(view -> {
            binding.pbIntro.setVisibility(View.VISIBLE);
            binding.viewStarterOn.setVisibility(View.VISIBLE);

            //isNetworkConnected = checkNetworkConnected(this);
            if(!isNetworkConnected) {
                //String msg = getString(R.string.error_no_network_upload_fail);
                //Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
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
                // When using the external storage for saving the app data, the user id would
                // reamin in the internal storage even if the app is removed. This is the case
                // particularly for Android 10(Q)(API 29)
                if(TextUtils.isEmpty(userId)) firstInitProcess();
                else regularInitProcess();
            }
        });


    }

    @Override
    public void onPause() {
        super.onPause();
        if(distCodeTask != null) distCodeTask = null;
        if(gasPriceTask != null) gasPriceTask = null;
        // Prevent the dialog from leaking if the network is disconnected and the alert dialog
        // pops up. Otherwise a memory leak may occur.
        if(alertDialog != null) alertDialog.dismiss();
    }

    // Refactor requried: JSONArray as to the sido code and the service items currently defined as
    // resources and saved in SharedPreferences should be refactored to download directly from the server.
    private void firstInitProcess() {
        mAuth.signInAnonymously().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                FirebaseUser firebaseUser = mAuth.getCurrentUser();
                if(firebaseUser == null || mAuth.getUid() == null) return;

                // mAuth.getCurrentUser().getUid() / mAuth.getUid() what's difference?
                this.isFirstInit = true;
                this.userId = mAuth.getUid();
                final int autoId = 0;

                // Upload basic data to Firestore and save the user id
                Map<String, Object> userData = new HashMap<>();
                userData.put("install", FieldValue.serverTimestamp());
                userData.put("device", Arrays.asList(Build.MANUFACTURER, Build.MODEL, Build.VERSION.SDK_INT));
                userData.put("num_cars", 1);
                userData.put("last_login", null);
                userData.put("last_logout", null);

                // Save the user id in the internal storage as private mode.
                final DocumentReference docRef = firestore.collection("users").document(userId);
                docRef.set(userData).addOnSuccessListener(aVoid -> {
                    // On devices that run Android7.0(API Level 26) or higher, unless you pass the
                    // Context.MODE_PRIVATE into openFileOutput(), a SecurityException occurs.
                    try (FileOutputStream fos = openFileOutput("userId", Context.MODE_PRIVATE)){
                        fos.write(userId.getBytes());
                    } catch (IOException | SecurityException e) { e.printStackTrace();}
                });


                // Put the default district(sido, sigun, code) into the setting.
                JSONArray jsonDistArray = new JSONArray(Arrays.asList(getResources()
                        .getStringArray(R.array.default_district)));
                mSettings.edit().putString(Constants.DISTRICT, jsonDistArray.toString()).apply();

                // Retrive the default service items as JSONArray and save them in SharedPreferences.
                // It may be also replaced by downloading from the server
                // Refactor required to opt to get items either here or download from Firiebase.
                JSONArray jsonServiceItemArray = setDefaultServiceItems();
                mSettings.edit().putString(Constants.SERVICE_ITEMS, jsonServiceItemArray.toString()).apply();

                mSettings.edit().putLong("install_time", System.currentTimeMillis()).apply();

                // Create the default auto data entity in the room as far as the android api is
                // equal or lower to the api 28, which does not need the external storage permission.
                // The higher version requires the permission but, temporarily apply the exception
                // defined in the manifest file as requestLegacyExternalStorage.
                SettingPreferenceEntity entity = new SettingPreferenceEntity();
                entity.autoId = 0;
                entity.autoName = getString(R.string.def_autoname);
                entity.autoInfo = null;
                entity.fuelType = "B027";
                entity.avgMileage = 5000;
                entity.totalMileage = 5000;
                mRoom.settingPreferenceModel().insertAuto(entity);

                // Download the district codes provided by Opinet and save them in the internal storage.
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
                // If the anonymous login failed, show the error message.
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

    // Once the user is authenticated by Firebase.Auth, this process is initiated and check whether
    // the price data should be updated. The price update runs in the background using GasPriceTask
    // with OpinetViewModel to get the return value. The first placeholder of the favorite will be
    // retrieved from the Room database.
    private void regularInitProcess() {





        // Update the login time in the server
        DocumentReference userRef = firestore.collection("users").document(userId);
        userRef.update("last_login",  FieldValue.serverTimestamp());

        Intent mainIntent = new Intent(this, MainActivity.class);
        mainIntent.putExtra("isFirstInit", isFirstInit);
        mainIntent.putExtra("userId", userId);
        mainIntent.putExtra("autoId", autoId);

        // Get the gas prices from the internal storage as long as the update interval is not passed,
        // which is currently set to 1 hrs.
        if(checkPriceUpdate()) {
            log.i("update interval passed");
            JSONArray json = getDefaultDistrict();
            String sigunCode = (json == null) ? defaultDistrict[2] : json.optString(2);
            //String sigunCode = json.optString(2);
            log.i("district code(sigun code): %s", sigunCode);

            // Download the current gas prices and save them in the cache.
            gasPriceTask = ThreadManager.startGasPriceTask(this, opinetModel, sigunCode);
            opinetModel.districtPriceDone().observe(this, isSaved -> {
                // Check if the latest gas prices has been downloaded and saved in the internal storage.
                log.i("isOpinetSaved: %s", isSaved);
                try {
                    if(isSaved) {
                        mSettings.edit().putLong(Constants.OPINET_UPDATE, System.currentTimeMillis()).apply();
                    } else throw new FileNotFoundException();
                } catch (FileNotFoundException e) { e.printStackTrace();}

                mainIntent.putExtra("isGasPriceSaved", isSaved);
                startActivity(mainIntent);
                finish();
            });

        } else {
            log.i("skip downloading the opinet price");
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

    // Check the time interval between the current time and the last update time saved in
    // SharedPreferences under the name of "Constants.OPINET_UPDATE_TIME", and the extra boolean
    // value passed from SettingsActivity that is true when the DistCode has changed,
    // then decide whether to newly update for the opinet price list or not
    // Big Bug here
    public boolean checkPriceUpdate() {
        long currentTime = System.currentTimeMillis();
        long lastUpdate = mSettings.getLong(Constants.OPINET_UPDATE, 0L);
        return (currentTime - lastUpdate) > Constants.OPINET_UPDATE_INTERVAL;
    }

    Bitmap bitmap;
    public void downloadEndingAd() {
        CollectionReference colref = FirebaseFirestore.getInstance().collection("admin_ads");
        colref.orderBy("ad_datetime", Query.Direction.DESCENDING).limit(1).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    ExecutorService executorService = Executors.newSingleThreadExecutor();
                    executorService.execute(() -> {
                        for(QueryDocumentSnapshot snapshot : queryDocumentSnapshots) {
                            String strImage = snapshot.getString("ad_image");
                            try {
                                URL url = new URL(strImage);
                                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                                InputStream is = conn.getInputStream();
                                BufferedInputStream bis = new BufferedInputStream(is);
                                bitmap = BitmapFactory.decodeStream(bis);
                                log.i("EndingAd bitmap: %s", bitmap);

                                File imgPath = new File(getFilesDir(), "images/");
                                if (!imgPath.exists()) {
                                    try {
                                        boolean hasImagePath = imgPath.mkdir();
                                        if (!hasImagePath) throw new FileNotFoundException();
                                    } catch(FileNotFoundException e){
                                        e.printStackTrace();
                                        return;
                                    }
                                } else {
                                    for(File file : Objects.requireNonNull(imgPath.listFiles())) {
                                        if(file.getName().contains("endingAd")) {
                                            log.i("delete user image file: %s", file.getName());
                                            file.delete();
                                        }
                                    }
                                }



                                break;

                            } catch(IOException e) { e.printStackTrace(); }
                        }
                    });

                }).addOnFailureListener(Throwable::printStackTrace);
    }


}
