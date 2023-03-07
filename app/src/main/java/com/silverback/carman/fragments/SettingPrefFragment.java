package com.silverback.carman.fragments;


import static com.silverback.carman.SettingActivity.PREF_AUTODATA;
import static com.silverback.carman.SettingActivity.PREF_AUTOMAKER;
import static com.silverback.carman.SettingActivity.PREF_AUTOMODEL;
import static com.silverback.carman.SettingActivity.PREF_AUTONAME;
import static com.silverback.carman.SettingActivity.PREF_FUELTYPE;
import static com.silverback.carman.SettingActivity.PREF_MILEAGE_YEAR;
import static com.silverback.carman.SettingActivity.PREF_ODOMETER;
import static com.silverback.carman.SettingActivity.PREF_USERNAME;
import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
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
import androidx.fragment.app.FragmentResultListener;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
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
import com.silverback.carman.database.SettingPreferenceDao;
import com.silverback.carman.database.SettingPreferenceEntity;
import com.silverback.carman.dialogs.ImageChooserFragment;
import com.silverback.carman.dialogs.SettingListDialog;
import com.silverback.carman.dialogs.SettingPrefDialog;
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
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.text.DecimalFormat;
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
    public interface AutoNameChangeListener {
        void onAutoNameChanged(String autoName);
    }

    // Objects
    private final AutoNameChangeListener autoNameCallback;
    private PermissionCheckUtil permUtil;
    private SettingPreferenceEntity entity;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;
    private DocumentReference userRef;
    private SharedPreferences mSettings;
    private Preference userNamePref, autoNamePref;
    private UserImagePreference userImagePref;
    private AutoDataPreference autoInfoPref;
    private SettingPrefDialog prefDlg;
    private SettingListDialog listDlg;
    private Preference spinnerPref;
    private Preference favorite;
    private FragmentSharedModel fragmentModel;
    private SettingPreferenceDao.SettingPreference parcel;
    private View parentView;
    private JSONArray jsonDistrict;
    private String sigunCode;
    private String regMakerNum;
    private String userId;
    private Uri photoUri;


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

    // Interface for passing preference value changed to the parent activity, which replace the
    // onSharedPreferenceChanged.
    public SettingPrefFragment(AutoNameChangeListener callback) {
        this.autoNameCallback = callback;
    }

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
        int autoId = requireArguments().getInt("autoId");
        parcel = requireArguments().getParcelable("preference");
        assert parcel != null;
        log.i("new auto in fragment: %s, %s, %s, %s", parcel.autoName, parcel.fuelType, parcel.totalMileage, parcel.avgMileage);


        try {jsonDistrict = new JSONArray(requireArguments().getString("district"));}
        catch(JSONException e) {e.printStackTrace();}

        firestore = FirebaseFirestore.getInstance();
        CarmanDatabase mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        entity = new SettingPreferenceEntity(autoId);
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        storage = FirebaseStorage.getInstance();
        userRef = firestore.collection("users").document(userId);
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        permUtil = PermissionCheckUtil.getInstance();
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.setPermissionLauncher(singleLauncher, multiLauncher);
        } else permUtil.setPermissionLauncher(singleLauncher, null);



        PreferenceCategory userInfo = findPreference("category_userinfo");
        String uri = mSettings.getString(PREF_USER_IMAGE, null);
        if(!TextUtils.isEmpty(uri)) {
            Uri userpic =  Uri.parse(mSettings.getString(PREF_USER_IMAGE, null));
            try(InputStream is = requireActivity().getContentResolver().openInputStream(userpic)) {
                Drawable userimg = Drawable.createFromStream(is, userpic.toString());
                assert userInfo != null;
                if(userimg != null) userInfo.setIcon(userimg);
            } catch(IOException e) {e.printStackTrace();}
        }



        // User name stored in SharedPreferences
        userNamePref = findPreference(PREF_USERNAME);
        String userName = mSettings.getString(PREF_USERNAME, getString(R.string.pref_entry_void));
        userNamePref.setSummary(userName);
        userNamePref.setOnPreferenceClickListener(view -> {
            SettingUserNameDialog userNameDialog = new SettingUserNameDialog(userName, userId);
            getChildFragmentManager().setFragmentResultListener("reqUserName", this, (req, res) -> {
                String result = res.getString("userName", getString(R.string.pref_entry_void));
                userNamePref.setSummary(result);
                mSettings.edit().putString(PREF_USERNAME, result).apply();
            });
            userNameDialog.show(getChildFragmentManager(), userNameDialog.getTag());
            return true;
        });

        // Auto name stored in Room
        autoNamePref = findPreference(PREF_AUTONAME);
        assert autoNamePref != null;
        autoNamePref.setSummary(parcel.autoName);
        entity.autoName = parcel.autoName;

        autoNamePref.setOnPreferenceClickListener(view -> {
            //showPreferenceDialog(autoNamePref, InputType.TYPE_CLASS_TEXT);
            prefDlg = new SettingPrefDialog(autoNamePref.getTitle().toString(), parcel.autoName, InputType.TYPE_CLASS_TEXT);
            getChildFragmentManager().setFragmentResultListener("reqPreference", this, (req, res) -> {
                String autoName = res.getString("prefValue");
                autoNamePref.setSummary(autoName);
                entity.autoName = autoName;
                autoNameCallback.onAutoNameChanged(autoName);
            });

            prefDlg.show(getChildFragmentManager(), prefDlg.getTag());
            return true;
        });


        // Auto spec data stored in Room. makerName and model name defined in SettingBaseFragment
        autoInfoPref = findPreference(PREF_AUTODATA);
        String jsonAutoInfo = parcel.autoInfo;
        makerName = mSettings.getString(PREF_AUTOMAKER, null);
        modelName = mSettings.getString(PREF_AUTOMODEL, null);
        if(TextUtils.isEmpty(makerName) || makerName.matches(getString(R.string.pref_entry_void))) {
            autoInfoPref.setSummaryProvider(pref -> getString(R.string.pref_entry_void));
        } else {
            autoInfoPref.showProgressBar(true);
            queryAutoMaker(makerName);
        }

        // EngineType(FuelType) custom list preference
        Preference engineTypePref = findPreference("engineType");
        assert engineTypePref != null;
        engineTypePref.setSummary(parcel.fuelType);
        engineTypePref.setOnPreferenceClickListener(preference -> {
            listDlg = new SettingListDialog(engineTypePref.getTitle(), engineTypePref.getSummary());
            getChildFragmentManager().setFragmentResultListener("preference", this, (req, res) -> {
                String fuelType = res.getString("value");
                engineTypePref.setSummary(fuelType);
                entity.fuelType = fuelType;
                getChildFragmentManager().beginTransaction().remove(listDlg);
            });

            listDlg.show(getChildFragmentManager(), listDlg.getTag());
            return true;
        });

        // Fuel type stored in Room
        ListPreference fuelTypePref = findPreference(PREF_FUELTYPE);
        assert fuelTypePref != null;
        fuelTypePref.setSummaryProvider((Preference.SummaryProvider<ListPreference>) pref -> {
            log.i("fueltype summary provider");
            if(!TextUtils.isEmpty(pref.getEntry())) {
                entity.fuelType = pref.getValue();
            }
            return pref.getEntry();
        });


        // Total Mileage preference
        Preference totalMileagePref = findPreference("totalMileage");
        assert totalMileagePref != null;
        totalMileagePref.setSummary(String.format("%s%4s", parcel.totalMileage, "km"));
        totalMileagePref.setOnPreferenceClickListener(preference -> {
            showPreferenceDialog(totalMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });

        /*
        // Total mileage stored in Room
        EditTextPreference etTotalMileage = findPreference(PREF_ODOMETER);
        assert etTotalMileage != null;
        etTotalMileage.setOnBindEditTextListener(editText -> {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER);
            editText.setSelection(editText.length());
            editText.setOnClickListener(v -> editText.setText(""));
            editText.addTextChangedListener(new NumberTextWatcher(editText));
        });

        etTotalMileage.setSummaryProvider(pref -> {
            log.i("parcel total: %s, %s", parcel.totalMileage, ((EditTextPreference)pref).getText());
            String summary = ((EditTextPreference)pref).getText();
            entity.totalMileage = summary;
            return String.format("%s%4s", summary, "km");
        });
        */

        Preference avgMileagePref = findPreference("avgMileage");
        assert avgMileagePref != null;
        avgMileagePref.setSummary(String.format("%s%4s", parcel.avgMileage, "km"));
        avgMileagePref.setOnPreferenceClickListener(preference -> {
            showPreferenceDialog(avgMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });



        // Average mileage stored in Room
        /*
        EditTextPreference etAvgMileage = findPreference(PREF_MILEAGE_YEAR);
        assert etAvgMileage != null;
        etAvgMileage.setOnBindEditTextListener(editText -> {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER);
            editText.setSelection(editText.length());
            editText.setOnClickListener(v -> editText.setText(""));
            editText.addTextChangedListener(new NumberTextWatcher(editText));

        });
        etAvgMileage.setSummaryProvider(preference -> {
            log.i("avg mileage summary provider");
            String summary = ((EditTextPreference)preference).getText();
            entity.avgMileage = summary;
            return String.format("%s%4s", summary, "km");
        });

         */

        // District(sigun and sido) of interest stored in SharedPreferences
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

        // Favorite station which has been stored in Room. Not allowed to change here.
        favorite = findPreference(Constants.FAVORITE);
        mRoom.favoriteModel().queryFirstFav().observe(this, data -> {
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

        // Simple preference to explain the preference and call the fragment.
        Preference gasStation = findPreference(Constants.FAVORITE_GAS);
        Objects.requireNonNull(gasStation).setSummaryProvider(preference -> getString(R.string.pref_summary_gas));
        Preference svcCenter = findPreference(Constants.FAVORITE_SVC);
        Objects.requireNonNull(svcCenter).setSummaryProvider(preference -> getString(R.string.pref_summary_svc));

        // Geofence on and off which requires location and notification permissions
        SwitchPreferenceCompat switchGeofence = findPreference("carman_pref_geofence_notification");
        assert switchGeofence != null;
        checkGeofencePermState(switchGeofence);

        // User image uri stored in SharedPreferences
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
            fragment.show(getChildFragmentManager(), fragment.getTag());
            return true;
        });

    }

    /*
     * Called immediately after onCreateView() has returned, but before any saved state has been
     * restored in to the view. This should be appropriate to have ViewModel be created and observed
     * for sharing data b/w fragments by getting getViewLifecycleOwner().
     */
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // update the room local db for the user(car) nickname field,  which has been changed in
        // SettingUserNameDialog and notify the parent activity of the change to update the new name
        // in the spinner.
        /*
        fragmentModel.getUserName().observe(getViewLifecycleOwner(), userName -> {
            //mSettings.edit().putString(PREF_USERNAME, userName).apply();
            //userNamePref.setSummary(userName);
        });
        */
        // Observe whether the auto data in SettingAutoFragment has changed.
        fragmentModel.getAutoData().observe(getViewLifecycleOwner(), jsonAutoDataArray -> {
            //mSettings.edit().putString(PREF_AUTODATA, jsonAutoDataArray.toString()).apply();
            //mSettings.edit().putBoolean(Constants.AUTOCLUB_LOCK, false).apply();
            entity.autoInfo = jsonAutoDataArray.toString();

            log.i("auto data preference: %s, %s", autoInfoPref, jsonAutoDataArray);


            //makerName = parseAutoData(jsonString).get(0);
            //modelName = parseAutoData(jsonString).get(1);
            makerName = (jsonAutoDataArray.isNull(0))? null : jsonAutoDataArray.optString(0);
            modelName = (jsonAutoDataArray.isNull(1))? null : jsonAutoDataArray.optString(1);
            // The null value that JSONObject returns seems different than that of other regular
            // object. Thus, JSONObject.isNull(int) should be checked, then set the null value to it
            // if it is true. This is firmly at bug issue.
            if(!TextUtils.isEmpty(makerName)) {
                autoInfoPref.setSummaryProvider(preference -> "Loading...");
                queryAutoMaker(makerName);
                autoInfoPref.showProgressBar(true);
            } else autoInfoPref.setSummaryProvider(pref -> getString(R.string.pref_entry_void));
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
        setSpannedAutoSummary(autoInfoPref, summary);
        // Hide the progressbar in the preference
        autoInfoPref.showProgressBar(false);

        // If the automodel exisits, keep querying the model registration number. If not, hide the
        // progressbar when the automaker queries the number.
        if(!TextUtils.isEmpty(modelName)) queryAutoModel(makershot.getId(), modelName);
        else autoInfoPref.showProgressBar(false);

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
            setSpannedAutoSummary(autoInfoPref, summary);

            // Hide the progressbar in the autodata preference when the auto data are succeessfully
            // retrieved.
            autoInfoPref.showProgressBar(false);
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
        assert croppedImageUri != null;

        try(InputStream is = requireActivity().getContentResolver().openInputStream(croppedImageUri)) {
            Drawable userimg = Drawable.createFromStream(is, croppedImageUri.toString());
            PreferenceCategory userInfo = findPreference("category_userinfo");
            assert userInfo != null;
            if(userimg != null) userInfo.setIcon(userimg);

        } catch(IOException e) {e.printStackTrace();}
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

                        //entity.userImage = uri.toString();
                        //mRoom.settingPreferenceModel().updatePreference(entity);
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



    public void showPreferenceDialog(Preference preference, int inputType) {
        String title = Objects.requireNonNull(preference.getTitle()).toString();
        String summary = Objects.requireNonNull(preference.getSummary()).toString();
        prefDlg = new SettingPrefDialog(title, summary, inputType);

        getChildFragmentManager().setFragmentResultListener("preference", this, (req, res) -> {
            String result = res.getString("value");
            preference.setSummary(result);
            switch(preference.getKey()){
                case "carman_pref_carname":
                    entity.autoName = result;
                    preference.setSummary(result);
                    break;
                case "totalMileage":
                    entity.totalMileage = result;
                    preference.setSummary(String.format("%s%4s", result, "km"));
                    break;
                case "avgMileage":
                    entity.avgMileage = result;
                    preference.setSummary(String.format("%s%4s", result, "km"));
                    break;

            }
            getChildFragmentManager().beginTransaction().remove(prefDlg);
        });

        prefDlg.show(getChildFragmentManager(), prefDlg.getTag());

    }


    public SettingPreferenceEntity getPreferenceEntity() {
        return entity;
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