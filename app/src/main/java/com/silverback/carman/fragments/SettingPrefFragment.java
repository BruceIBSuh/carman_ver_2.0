package com.silverback.carman.fragments;


import static com.silverback.carman.SettingActivity.PREF_AUTODATA;
import static com.silverback.carman.SettingActivity.PREF_AUTOMAKER;
import static com.silverback.carman.SettingActivity.PREF_AUTOMODEL;
import static com.silverback.carman.SettingActivity.PREF_MILEAGE_YEAR;
import static com.silverback.carman.SettingActivity.PREF_ODOMETER;
import static com.silverback.carman.SettingActivity.PREF_USERNAME;
import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;
import androidx.room.Query;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.silverback.carman.CropImageActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.database.SettingUserDao;
import com.silverback.carman.database.SettingUserEntity;
import com.silverback.carman.dialogs.ImageChooserFragment;
import com.silverback.carman.dialogs.SettingUserNameDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.NumberTextWatcher;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.views.AutoDataPreference;
import com.silverback.carman.views.UserImagePreference;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/*
 * This fragment subclasses PreferernceFragmentCompat, which is a special fragment to display a
 * hierarchy of preference objects, automatically persisting values in SharedPreferences.
 * Some preferences have a custom dialog fragment which should implement the callback defined in
 * PreferenceManager.OnDisplayDialogPreferenceListener to pop up the dialog fragment, passing params
 * to the singleton constructor.
 */
public class SettingPrefFragment extends SettingBaseFragment {
    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(SettingPrefFragment.class);

    private enum ImageMedia { GALLERY, CAMERA, NO_IMAGE }

    // Objects
    private PermissionCheckUtil permUtil;
    private CarmanDatabase room;
    private SettingUserEntity entity;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;
    private DocumentReference userRef;
    private SharedPreferences mSettings;
    private Preference namePref;
    private DialogFragment nameDialog;
    private UserImagePreference userImagePref;
    private AutoDataPreference autoPref;
    private Preference spinnerPref;
    private Preference favorite;

    private View parentView;
    private JSONArray jsonDistrict;
    private String sigunCode;
    private String regMakerNum;
    private String userId;
    private String userIndex;
    private Uri photoUri;

    private String userName;

    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::getAttachedImageUriCallback);
    private final ActivityResultLauncher<Uri> mTakePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), this::getCameraImage);
    private final ActivityResultLauncher<Intent> cropImageResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getCropImageResult);
    private final ActivityResultLauncher<String> singleLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup parent, Bundle savedInstanceState){
        this.parentView = parent;
        return super.onCreateView(inflater, parent, savedInstanceState);
    }


    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);
        userId = requireArguments().getString("userId");

        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        userRef = firestore.collection("users").document(userId);

        permUtil = PermissionCheckUtil.getInstance();
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.setPermissionLauncher(singleLauncher, multiLauncher);
        } else permUtil.setPermissionLauncher(singleLauncher, null);

        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        userRef = firestore.collection("users").document(userId);

        String jsonString = requireArguments().getString("district");
        try {jsonDistrict = new JSONArray(jsonString);}
        catch(JSONException e) {e.printStackTrace();}

        firestore.collection("users").document(userId).get().addOnSuccessListener(doc -> {
            if(doc.exists()) userIndex = String.valueOf(doc.get("userNum"));
        });

        room = CarmanDatabase.getDatabaseInstance(getContext());
        entity = new SettingUserEntity("01");
        room.settingUserModel().loadUserProfile("01").observe(this, profile -> {
            if(profile == null) {
                log.i("no data exists");
                entity.auto_id="01";
                room.settingUserModel().insertUser(entity);
            } else {
                log.i("data exists: %s", profile.userName);
                String userName = (TextUtils.isEmpty(profile.userName))?
                        getString(R.string.pref_entry_void) : profile.userName;
                this.userName = userName;
                namePref.setSummary(userName);
            }
        });

        /*
        room.settingUserModel().loadUserProfile("01").observe(this, profile -> {
            // Default values
            log.i("user profile: %s", profile);
            entity = new SettingUserEntity();
            if(profile == null) {
                entity.userId = "01";
                entity.userName = "Hello World";
                room.settingUserModel().insertUser(entity);
                return;
            }

            log.i("default profile values:%s", profile);
            namePref = findPreference(PREF_USERNAME);
            assert namePref != null;
            String name = (!TextUtils.isEmpty(profile.userName)) ? profile.userName : getString(R.string.pref_entry_void);
            log.i("user name: %s, %s", profile.userId, profile.userName);
            namePref.setSummary(name);
            namePref.setOnPreferenceClickListener(view -> {
                nameDialog = new SettingUserNameDialog(name, userId, userIndex);
                nameDialog.show(getChildFragmentManager(), nameDialog.getTag());
                return true;
            });

            userImagePref = findPreference(PREF_USER_IMAGE);
            if(!TextUtils.isEmpty(profile.userImage))
                userImagePref.setUserIcon(Uri.parse(profile.userImage));

            userImagePref.setOnPreferenceClickListener(view -> {
                if(TextUtils.isEmpty(profile.userName)) {
                    final String msg = getString(R.string.pref_snackbar_edit_image);
                    Snackbar.make(parentView, msg, Snackbar.LENGTH_SHORT).show();
                    return false;
                }

                DialogFragment fragment = new ImageChooserFragment();
                getChildFragmentManager().setFragmentResultListener("requestMedia", fragment, (req, res) -> {
                    if(req.matches("requestMedia")) {
                        selectImageMedia(res.getInt("mediaType"));
                    }
                });
                fragment.show(getChildFragmentManager(), "imageMediaChooser");

                return true;
            });
        });

         */

        namePref = findPreference(PREF_USERNAME);
        //String userName = mSettings.getString(PREF_USERNAME, getString(R.string.pref_entry_void));
        String nickname = (TextUtils.isEmpty(userName))?getString(R.string.pref_entry_void):userName;
        namePref.setSummary(nickname);
        namePref.setOnPreferenceClickListener(view -> {
            nameDialog = new SettingUserNameDialog(nickname, userId, userIndex);
            nameDialog.show(getChildFragmentManager(), nameDialog.getTag());
            return true;
        });

        autoPref = findPreference(PREF_AUTODATA);
        makerName = mSettings.getString(PREF_AUTOMAKER, null);
        modelName = mSettings.getString(PREF_AUTOMODEL, null);
        if(TextUtils.isEmpty(makerName) || makerName.matches(getString(R.string.pref_entry_void))) {
            autoPref.setSummaryProvider(pref -> getString(R.string.pref_entry_void));
        } else {
            autoPref.showProgressBar(true);
            queryAutoMaker(makerName);
        }

        EditTextPreference etMileage = findPreference(PREF_ODOMETER);
        if(etMileage != null) {
            etMileage.setOnBindEditTextListener(editText -> {
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setSelection(editText.length());
                editText.setOnClickListener(v -> editText.setText(""));
                editText.addTextChangedListener(new NumberTextWatcher(editText));
            });

            etMileage.setSummaryProvider(pref -> {
                String summary = ((EditTextPreference)pref).getText();
                return String.format("%s%4s", summary, "km");
            });
        }

        EditTextPreference etAverage = findPreference(PREF_MILEAGE_YEAR);
        if(etAverage != null) {
            etAverage.setOnBindEditTextListener(editText -> {
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setSelection(editText.length());
                editText.setOnClickListener(v -> editText.setText(""));
                editText.addTextChangedListener(new NumberTextWatcher(editText));
            });

            etAverage.setSummaryProvider(preference -> {
                String summary = ((EditTextPreference)preference).getText();
                return String.format("%s%4s", summary, "km");
            });
        }

        spinnerPref = findPreference(Constants.DISTRICT);
        sigunCode = jsonDistrict.optString(2);
        if(spinnerPref != null && jsonDistrict != null) {
            spinnerPref.setSummaryProvider((Preference.SummaryProvider<Preference>) preference -> {
                if(TextUtils.isEmpty(jsonDistrict.optString(0))) return getString(R.string.pref_entry_void);
                else return String.format("%s %s", jsonDistrict.optString(0), jsonDistrict.optString(1));
            });

            spinnerPref.setOnPreferenceClickListener(v -> {
                DialogFragment spinnerFragment = new SettingSpinnerFragment(spinnerPref, sigunCode);
                spinnerFragment.show(getChildFragmentManager(), "spinnerFragment");
                return true;
            });
        }

        favorite = findPreference(Constants.FAVORITE);
        room.favoriteModel().queryFirstFav().observe(this, data -> {
            String favoriteStn = getString(R.string.pref_no_favorite);
            String favoriteSvc = getString(R.string.pref_no_favorite);

            for(FavProviderDao.FirstSetFavorite provider : data) {
                if(provider.category == Constants.GAS) favoriteStn = provider.favoriteName;
                else if(provider.category == Constants.SVC) favoriteSvc = provider.favoriteName;
            }

            String summary = String.format("%-8s%s\n%-8s%s",
                    getString(R.string.pref_label_station), favoriteStn,
                    getString(R.string.pref_label_service), favoriteSvc);
            favorite.setSummaryProvider(preference -> summary);
        });

        Preference gasStation = findPreference(Constants.FAVORITE_GAS);
        Objects.requireNonNull(gasStation).setSummaryProvider(preference -> getString(R.string.pref_summary_gas));
        Preference svcCenter = findPreference(Constants.FAVORITE_SVC);
        Objects.requireNonNull(svcCenter).setSummaryProvider(preference -> getString(R.string.pref_summary_svc));


        SwitchPreferenceCompat switchGeofence = findPreference("carman_pref_geofence_notification");
        assert switchGeofence != null;
        checkGeofencePermState(switchGeofence);

        /*
        userImagePref = findPreference(PREF_USER_IMAGE);
        String userImg = mSettings.getString(PREF_USER_IMAGE, null);
        if(!TextUtils.isEmpty(userImg)) userImagePref.setUserIcon(Uri.parse(userImg));

        userImagePref.setOnPreferenceClickListener(view -> {
            if(TextUtils.isEmpty(mSettings.getString(PREF_USERNAME, null))) {
                final String msg = getString(R.string.pref_snackbar_edit_image);
                Snackbar.make(parentView, msg, Snackbar.LENGTH_SHORT).show();
                return false;
            }

            DialogFragment fragment = new ImageChooserFragment();
            getChildFragmentManager().setFragmentResultListener("requestMedia", fragment, (req, res) -> {
                if(req.matches("requestMedia")) {
                    selectImageMedia(res.getInt("mediaType"));
                }
            });
            fragment.show(getChildFragmentManager(), "imageMediaChooser");

            return true;
        });

         */
    }

    /*
     * Called immediately after onCreateView() has returned, but before any saved state has been
     * restored in to the view. This should be appropriate to have ViewModel be created and observed
     * for sharing data b/w fragments by getting getViewLifecycleOwner().
     */
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FragmentSharedModel fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        fragmentModel.getUserName().observe(getViewLifecycleOwner(), userName -> {
            //mSettings.edit().putString(PREF_USERNAME, userName).apply();
            log.i("user name: %s", userName);
            entity.auto_id = "01";
            entity.userName = userName;
            room.settingUserModel().updateUser(entity);
            //namePref.setSummary(userName);
        });

        // Observe whether the auto data in SettingAutoFragment has changed.
        fragmentModel.getAutoData().observe(getViewLifecycleOwner(), jsonAutoDataArray -> {
            mSettings.edit().putString(PREF_AUTODATA, jsonAutoDataArray.toString()).apply();
            mSettings.edit().putBoolean(Constants.AUTOCLUB_LOCK, false).apply();
            //makerName = parseAutoData(jsonString).get(0);
            //modelName = parseAutoData(jsonString).get(1);
            makerName = (jsonAutoDataArray.isNull(0))? null : jsonAutoDataArray.optString(0);
            modelName = (jsonAutoDataArray.isNull(1))? null : jsonAutoDataArray.optString(1);
            // The null value that JSONObject returns seems different than that of other regular
            // object. Thus, JSONObject.isNull(int) should be checked, then set the null value to it
            // if it is true. This is firmly at bug issue.
            if(!TextUtils.isEmpty(makerName)) {
                autoPref.setSummaryProvider(preference -> "Loading...");
                queryAutoMaker(makerName);
                autoPref.showProgressBar(true);
            } else autoPref.setSummaryProvider(pref -> getString(R.string.pref_entry_void));
        });

        // Observe whether the district has changed in the custom spinner list view. If any change
        // has been made, set summary and save it as JSONArray string in SharedPreferences.
        fragmentModel.getDefaultDistrict().observe(getViewLifecycleOwner(), dist -> {
            sigunCode = dist.get(2);
            spinnerPref.setSummaryProvider(pref -> String.format("%s %s", dist.get(0), dist.get(1)));
            JSONArray jsonArray = new JSONArray(dist);
            mSettings.edit().putString(Constants.DISTRICT, jsonArray.toString()).apply();
        });
    }

    // queryAutoMaker() defined in the parent fragment(SettingBaseFragment) queries the auto maker,
    // the oil of which implements this to get the registration number of the auto
    // maker and continues to call queryAutoModel() if an auto model exists. Otherwise, ends with
    // setting the summary.
    @Override
    public void queryAutoMakerSnapshot(DocumentSnapshot makershot) {
        // Upon completion of querying the auto maker, seqduentially re-query the auto model
        // with the auto make id from the snapshot.
        regMakerNum = String.valueOf(makershot.getLong("reg_maker"));
        String summary = String.format("%s (%s)", makerName, regMakerNum);
        setSpannedAutoSummary(autoPref, summary);
        // Hide the progressbar in the preference
        autoPref.showProgressBar(false);

        // If the automodel exisits, keep querying the model registration number. If not, hide the
        // progressbar when the automaker queries the number.
        if(!TextUtils.isEmpty(modelName)) queryAutoModel(makershot.getId(), modelName);
        else autoPref.showProgressBar(false);

    }
    // queryAutoModel() defined in the parent fragment(SettingBaseFragment) queries the auto model,
    // the oil of which implement the method to have the registration number of the auto model,
    // then set the summary.
    @Override
    public void queryAutoModelSnapshot(DocumentSnapshot modelshot) {
        // The auto preference summary depends on whether the model name is set because
        // queryAutoModel() would notify null to the listener w/o the model name.
        if(modelshot != null && modelshot.exists()) {
            String num = String.valueOf(modelshot.getLong("reg_model"));
            String summary = String.format("%s(%s)  %s(%s)", makerName, regMakerNum, modelName, num);
            setSpannedAutoSummary(autoPref, summary);

            // Hide the progressbar in the autodata preference when the auto data are succeessfully
            // retrieved.
            autoPref.showProgressBar(false);
        }
    }

    public void requestPermCallback(boolean result) {}

    @RequiresApi(api = Build.VERSION_CODES.S)
    public void requestPermCallback(Map<String, Boolean> result) {}

    public void selectImageMedia(int opt) {
        ImageMedia media = ImageMedia.values()[opt];
        switch(media) {
            case GALLERY:
                mGetContent.launch("image/*");
                break;

            case CAMERA: // Perm check required.
                final String perm = Manifest.permission.CAMERA;
                final String rationale = "permission required to use Camera";
                final Context context = parentView.getContext();

                permUtil.checkRuntimeSinglePerm(requireActivity(), perm, rationale, () -> {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US);
                    File tmpFile = new File(requireContext().getCacheDir(), sdf.format(new Date( )) + ".jpg" );
                    photoUri = FileProvider.getUriForFile(context, Constants.FILE_IMAGES, tmpFile);
                    mTakePicture.launch(photoUri);
                });
                break;

            case NO_IMAGE:
                uploadUserImage(null);
                break;
        }
    }

    // ActivityResult callback to pass the uri of an attached image, then get the image orientation
    // using the util class.
    private void getAttachedImageUriCallback(Uri uri) {
        if(uri == null) return;

        ApplyImageResourceUtil imgUtil = new ApplyImageResourceUtil(parentView.getContext());
        int orientation = imgUtil.getImageOrientation(uri);
        if(orientation != 0) uri = imgUtil.rotateBitmapUri(uri, orientation);

        Intent intent = new Intent(parentView.getContext(), CropImageActivity.class);
        intent.setData(uri);
        //intent.putExtra("requestCrop", REQUEST_CODE_CROP);
        cropImageResultLauncher.launch(intent);
    }

    // ActivityResult callback for taking camera
    private void getCameraImage(boolean isTaken) {
        if(isTaken) {
            Intent intent = new Intent(parentView.getContext(), CropImageActivity.class);
            intent.setData(photoUri);
            cropImageResultLauncher.launch(intent);
        }
    }

    // Callback method for cropImageResultLauncher, the intent of which get CropImageActivity
    // started.
    private void getCropImageResult(ActivityResult result) {
        if(result.getData() == null) return;
        Uri croppedImageUri = result.getData().getData();
        uploadUserImage(croppedImageUri);
        userImagePref.setProgressBarVisibility(View.VISIBLE);
    }

    public void uploadUserImage(Uri uri) {
        final StorageReference userImgRef = storage.getReference().child("user_pic/" + userId + ".png");
        if(uri == null) {
            userImgRef.delete().addOnSuccessListener(aVoid -> {
                final String msg = getString(R.string.pref_snackbar_image_deleted);
                Snackbar.make(parentView, msg, Snackbar.LENGTH_SHORT).show();

                userRef.update("user_pic", null).addOnSuccessListener(bVoid -> {
                    userImagePref.setUserIcon(null);
                    mSettings.edit().putString(PREF_USER_IMAGE, null).apply();
                    updateUserProfileToPost(null);

                }).addOnFailureListener(Throwable::printStackTrace);

            }).addOnFailureListener(Throwable::printStackTrace);

            return;
        }

        // Upload a new user image file to Firebase.Storage.
        UploadTask uploadTask = userImgRef.putFile(uri);
        uploadTask.addOnProgressListener(listener -> log.i("progresslistener"))
                .addOnSuccessListener(taskSnapshot -> log.i("task succeeded"))
                .addOnFailureListener(Throwable::printStackTrace);

        // On completing upload, return the download url which goes to Firebase.Firestore
        uploadTask.continueWithTask(task -> userImgRef.getDownloadUrl()).addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                Uri downloadUserImageUri = task.getResult();
                Map<String, String> uriUserImage = new HashMap<>();
                uriUserImage.put("user_pic", downloadUserImageUri.toString());

                // Update the "user_pic" field of the document in the "users" collection
                userRef.set(uriUserImage, SetOptions.merge()).addOnCompleteListener(userimgTask -> {
                    if(userimgTask.isSuccessful()) {
                        log.i("how to notify the custom preference change");
                        userImagePref.setProgressBarVisibility(View.GONE);
                        userImagePref.setUserIcon(uri);
                        mSettings.edit().putString(PREF_USER_IMAGE, uri.toString()).apply();

                        entity.userImage = uri.toString();
                        room.settingUserModel().updateUser(entity);
                    }
                });

                // Update the user image in the posting items wrtiiten by the user.
                updateUserProfileToPost(downloadUserImageUri);
            }
        });
    }

    // Query the posting board to match any post and update the user image.
    private void updateUserProfileToPost(Uri uri) {
        firestore.collection("user_post").whereEqualTo("user_id", userId).get()
                .addOnCompleteListener(postTask -> {
                    if(postTask.isSuccessful() && postTask.getResult() != null) {
                        for(QueryDocumentSnapshot document : postTask.getResult()) {
                            DocumentReference docRef = document.getReference();
                            if(uri == null) docRef.update("user_pic", null);
                            else docRef.update("user_pic", uri.toString());
                        }
                    }
                });
    }

    private void checkGeofencePermState(SwitchPreferenceCompat switchPref) {
        final String fineLocation = Manifest.permission.ACCESS_FINE_LOCATION;
        final int deny = PackageManager.PERMISSION_DENIED;

        if(ContextCompat.checkSelfPermission(requireContext(), fineLocation) == deny) {
            log.i("fine location permm denied");
            switchPref.setChecked(false);
            switchPref.setSummary(getString(R.string.perm_fine_location));
        } else {
           if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
               log.i("bg location perm check");
               String bgLocation = Manifest.permission.ACCESS_BACKGROUND_LOCATION;
               if(ContextCompat.checkSelfPermission(requireContext(), bgLocation) == deny) {
                   log.i("bg location perm denied");
                   switchPref.setChecked(false);
                   switchPref.setSummary(getString(R.string.perm_bg_location));
               } else {
                   if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                       log.i("post noti perm check");
                       final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
                       if(ContextCompat.checkSelfPermission(requireContext(), notiPerm) == deny) {
                           switchPref.setChecked(false);
                           switchPref.setSummary(getString(R.string.rationale_notification));
                       } else {
                           switchPref.setChecked(true);
                           switchPref.setSummary(R.string.pref_summary_geofence);
                       }
                   } else switchPref.setSummary(R.string.pref_summary_geofence);
               }

           } else switchPref.setSummary(R.string.pref_summary_geofence);

        }
    }

    /*
    private boolean checkLocationPermission() {
        boolean isGranted = false;
        String[] perms;

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            perms = new String[] {
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
            };

        } else {
            perms = new String[] {
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
            };
        }

        for (String perm : perms) {
            int grantResult = ContextCompat.checkSelfPermission(requireContext(), perm);
            if (grantResult == PackageManager.PERMISSION_DENIED) {
                isGranted = false;
                break;
            } else isGranted = true;
        }

        return isGranted;
    }
    */
    /*
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private void checkNotificationPermission(SwitchPreferenceCompat switchPref) {
        final String notiPerm = Manifest.permission.POST_NOTIFICATIONS;
        final int granted = ContextCompat.checkSelfPermission(requireActivity(), notiPerm);

        if (granted == PackageManager.PERMISSION_DENIED) {
            switchPref.setSummary(getString(R.string.pref_notiperm_required));
            switchPref.setChecked(false);
        }
    }

     */
}