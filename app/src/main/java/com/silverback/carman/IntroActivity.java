package com.silverback.carman;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.ads.MobileAds;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.databinding.ActivityIntroBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.DistrictDownloadTask;
import com.silverback.carman.threads.GasPriceTask;
import com.silverback.carman.threads.ThreadManager2;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.OpinetViewModel;

import org.json.JSONArray;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class IntroActivity extends BaseActivity  {
    private static final LoggingHelper log = LoggingHelperFactory.create(IntroActivity.class);

    // Objects
    private ActivityIntroBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore firestore;
    private GasPriceTask gasPriceTask;
    private DistrictDownloadTask distCodeTask;
    private OpinetViewModel opinetModel;
    private String[] defaultDistrict;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize AdMob.
        MobileAds.initialize(this);

        // Instantiate objects.
        mAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        defaultDistrict = getResources().getStringArray(R.array.default_district);

        // On clicking the start button, fork the process into the first-time launching or the regular
        // process depending upon whether the Firebase anonymous authentication is registered.
        binding.btnStart.setOnClickListener(view -> {
            binding.pbIntro.setVisibility(View.VISIBLE);
            //if(mAuth.getCurrentUser() == null) firstInitProcess();
            if(TextUtils.isEmpty(userId)) firstInitProcess();
            else regularInitProcess();
        });

    }

    @Override
    public void onPause() {
        super.onPause();
        if(distCodeTask != null) distCodeTask = null;
        if(gasPriceTask != null) gasPriceTask = null;
    }

    // ActivityResultLauncher<String> reqPermissionLauncher defined in BaseActivit
    @Override
    public void getPermissionResult(Boolean isPermitted) {}

    // Invoked when and only when the application runs for the first time, authenticating the user
    // in Firebase.Auth. Once authenticated, upload the user to the "user" collection with data null
    // at the moment, then have the document id saved in the internal storage. The user document ID
    // is used to identify users instead of using Firebase.Auth UID for security reason. Finally,
    // initiate DistCodeTask to retrieve the district codes from the Opinet.
    //
    // Refactor requried: JSONARray as to the sido code and the service items currently defined as
    // resources and saved in SharedPreferences should be refactored to download directly from the server.
    // mAuth.getCurrentUser().getUid() / mAuth.getUid() what's difference?**/
    private void firstInitProcess() {
        mAuth.signInAnonymously().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                FirebaseUser user = mAuth.getCurrentUser();
                if(user == null || mAuth.getUid() == null) return;

                final String userId = mAuth.getUid();
                Map<String, Object> userData = new HashMap<>();
                userData.put("install", FieldValue.serverTimestamp());
                try(FileOutputStream fos = openFileOutput("userId", Context.MODE_PRIVATE)){
                    fos.write(userId.getBytes());
                } catch (IOException | SecurityException e) { e.printStackTrace();}

                firestore.collection("users").document(userId).set(userData).addOnSuccessListener(aVoid -> {
                    // On devices that run Android7.0(API Level 26) or higher, unless you pass the
                    // Context.MODE_PRIVATE into openFileOutput(), a SecurityException occurs.
                    try(FileOutputStream fos = openFileOutput("userId", Context.MODE_PRIVATE)){
                        fos.write(userId.getBytes());
                    } catch (IOException | SecurityException e) { e.printStackTrace();}
                });

                /*
                firestore.collection("users").add(userData).addOnSuccessListener(docref -> {
                    String userId = docref.getId();
                    // On devices that run Android7.0(API Level 26) or higher, unless you pass the
                    // Context.MODE_PRIVATE into openFileOutput(), a SecurityException occurs.
                    try(FileOutputStream fos = openFileOutput("userId", Context.MODE_PRIVATE)){
                        fos.write(userId.getBytes());
                    } catch (IOException | SecurityException e) { e.printStackTrace();}
                }).addOnFailureListener(e-> log.e("uploading userid failed"));
                */

                // Put the default district(sido, sigun, code) into the setting.
                JSONArray jsonDistrictArray = new JSONArray(Arrays.asList(
                        getResources().getStringArray(R.array.default_district)));
                mSettings.edit().putString(Constants.DISTRICT, jsonDistrictArray.toString()).apply();

                // Retrive the default service items as JSONArray defined in BaseActvitiy and save
                // them in SharedPreferences. It may be also replaced by downloading from the server
                JSONArray jsonServiceItemArray = setDefaultServiceItems();
                mSettings.edit().putString(Constants.SERVICE_ITEMS, jsonServiceItemArray.toString()).apply();

                // Initiate DistrictCodeTask to get the district codes provided by Opinet and save
                // them in the internal storage. It may be replaced by downloading it from the server
                // every time the app starts for decreasing the app size
                distCodeTask = ThreadManager2.saveDistrictCodeTask(this, opinetModel);
                opinetModel.distCodeComplete().observe(this, isComplete -> {
                    try {
                        if (isComplete) {
                            binding.pbIntro.setVisibility(View.INVISIBLE);
                            regularInitProcess();
                        } else throw new FileNotFoundException();
                    } catch(FileNotFoundException e) { e.printStackTrace();}
                });
            } else log.e("Anonymous signin failed");
        });

    }

    // Once the user is authenticated by Firebase.Auth, this process is initiated and check whether
    // the price data should be updated. The price update runs in the background using GasPriceTask
    // with OpinetViewModel to get the return value. The first placeholder of the favorite will be
    // retrieved from the Room database.
    private void regularInitProcess() {
        if(checkPriceUpdate()) {
            JSONArray json = getDefaultDistrict();
            String distCode = (json == null) ? defaultDistrict[2] : json.optString(2);
            gasPriceTask = ThreadManager2.startGasPriceTask(this, opinetModel, distCode);
            /*
            mRoom.favoriteModel().getFirstFav(Constants.GAS).observe(this, firstFav -> {
                String id = null;
                if(firstFav != null) id = firstFav.providerId;
                log.i("first fav: %s", id);
                gasPriceTask = ThreadManager2.startGasPriceTask(this, opinetModel, id, distCode);
            });
            */
            opinetModel.districtPriceDone().observe(this, isDone -> {
                mSettings.edit().putLong(Constants.OPINET_LAST_UPDATE, System.currentTimeMillis()).apply();
                startActivity(new Intent(this, MainActivity.class));
                binding.pbIntro.setVisibility(View.GONE);
                finish();
            });

        } else {
            startActivity(new Intent(this, MainActivity.class));
            binding.pbIntro.setVisibility(View.GONE);
            finish();
        }
    }
}
