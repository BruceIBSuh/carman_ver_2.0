package com.silverback.carman.fragments;


import static com.silverback.carman.SettingActivity.PREF_AUTODATA;
import static com.silverback.carman.SettingActivity.PREF_AUTONAME;
import static com.silverback.carman.SettingActivity.PREF_GEOFENCE_NOTI;
import static com.silverback.carman.SettingActivity.PREF_USERNAME;
import static com.silverback.carman.SettingActivity.PREF_USER_IMAGE;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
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
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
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
import com.silverback.carman.dialogs.ImageChooserFragment;
import com.silverback.carman.dialogs.SettingEditDialog;
import com.silverback.carman.dialogs.SettingListDialog;
import com.silverback.carman.dialogs.SettingDistSpinnerDialog;
import com.silverback.carman.dialogs.SettingUserNameDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.views.AutoDataPreference;
import com.silverback.carman.views.CarmanSwitchPreference;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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

    // Objects
    private CarmanDatabase room;
    private final PreferenceChangeListener preferenceCallback;
    private PermissionCheckUtil permUtil;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;
    private DocumentReference userRef;
    private SharedPreferences mSettings;
    private PreferenceCategory userInfo;
    private Preference userNamePref, autoNamePref;
    private Preference fuelPreference, totalMileagePref, avgMileagePref;
    private AutoDataPreference autoInfoPref;
    private SettingEditDialog settingEditDialog;
    private SettingListDialog settingListDialog;
    private Preference spinnerPref;
    private Preference favorite;
    private FragmentSharedModel fragmentModel;
    private SettingPreferenceDao.SettingPreference autoPref;
    private View parentView;
    private JSONArray jsonDistrict;
    private String sigunCode;
    private String regMakerNum;
    private String userId;
    private int autoId;
    private String empty, unitKM;
    private String[] arrFuelCode, arrFuelName;
    private Uri photoUri;
    private DecimalFormat df;

    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::getAttachedImageUriCallback);
    private final ActivityResultLauncher<Uri> mTakePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), this::getCameraImage);
    private final ActivityResultLauncher<Intent> cropImageResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getCroppedImageResult);
    private final ActivityResultLauncher<String> singleLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);
    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    private enum ImageMedia { GALLERY, CAMERA, NO_IMAGE }

    public interface PreferenceChangeListener {
        void onAutoPreferenceChanged(Preference preference, Object obj);
    }

    // Interface for passing preference value changed to the parent activity, which replace the
    // onSharedPreferenceChanged.
    public SettingPrefFragment(PreferenceChangeListener callback) {
        this.preferenceCallback = callback;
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
        autoId = requireArguments().getInt("autoId", -1);
        autoPref = requireArguments().getParcelable("autoData");

        try {jsonDistrict = new JSONArray(requireArguments().getString("district"));}
        catch(JSONException e) {e.printStackTrace();}

        this.empty = getString(R.string.pref_entry_void);
        this.unitKM = getString(R.string.unit_km);
        this.arrFuelCode = getResources().getStringArray(R.array.spinner_fuel_code);
        this.arrFuelName = getResources().getStringArray(R.array.spinner_fuel_name);

        firestore = FirebaseFirestore.getInstance();
        room = CarmanDatabase.getDatabaseInstance(getContext());
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        storage = FirebaseStorage.getInstance();
        userRef = firestore.collection("users").document(userId);

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        df = new DecimalFormat("#,###");
        df.setDecimalSeparatorAlwaysShown(false);

        permUtil = PermissionCheckUtil.getInstance();
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.setPermissionLauncher(singleLauncher, multiLauncher);
        } else permUtil.setPermissionLauncher(singleLauncher, null);

        // UserInfo preference category, setting the user image using Glide
        userInfo = findPreference("category_userinfo");
        String uri = mSettings.getString(PREF_USER_IMAGE, null);
        if(!TextUtils.isEmpty(uri)) glideUserImageToIcon(Uri.parse(uri));

        // UserImage preference
        Preference userImgPref = findPreference("userImage");
        Objects.requireNonNull(userImgPref).setOnPreferenceClickListener(pref -> {
            DialogFragment fragment = new ImageChooserFragment();
            getChildFragmentManager().setFragmentResultListener("requestMedia", fragment, (req, res) -> {
                if(req.matches("requestMedia")) selectImageMedia(res.getInt("mediaType"));
            });
            fragment.show(getChildFragmentManager(), fragment.getTag());
            return true;
        });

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

        log.i("auto name in SettingPrefFragment: %s", autoPref.autoName);
        autoNamePref = findPreference(PREF_AUTONAME);
        assert autoNamePref != null;
        autoNamePref.setSummary(autoPref.autoName);
        autoNamePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(autoNamePref, InputType.TYPE_CLASS_TEXT);
            return true;
        });


        // Auto data stored in Room. makerName and model name parsed by parseAutoData which is
        // defined in SettingBaseFragment. The initial default should be
        autoInfoPref = findPreference(PREF_AUTODATA);
        assert autoInfoPref != null;
        if(!TextUtils.isEmpty(autoPref.autoInfo)) {
            log.i("initial autoinfo: %s", autoPref.autoInfo);
            // Create List<String> autoInfoList defined in SettingBaseFragment
            parseAutoData(autoPref.autoInfo);
            //queryAutoMaker(autoInfoList.get(AutoInfo.Maker.ordinal()));
            if(autoInfoList.size() > 0) {
                queryAutoMaker(autoInfoList.get(0));
                autoInfoPref.showProgressBar(true);
            }

        } else autoInfoPref.setSummaryProvider(pref -> empty);

        // FuelType custom list preference
        fuelPreference = findPreference("fuelType");
        assert fuelPreference != null;
        for(int i = 0; i < arrFuelCode.length; i++) {
            if(arrFuelCode[i].equals(autoPref.fuelType)) {
                fuelPreference.setSummary(arrFuelName[i]);
                break;
            }
        }

        fuelPreference.setOnPreferenceClickListener(preference -> {
            settingListDialog = new SettingListDialog(fuelPreference);
            settingListDialog.show(getChildFragmentManager(), settingListDialog.getTag());

            getChildFragmentManager().setFragmentResultListener("preference", this, (req, res) -> {
                final String fuelName = res.getString("fuelName");
                final String fuelCode = res.getString("fuelCode");

                fuelPreference.setSummary(fuelName);
                preferenceCallback.onAutoPreferenceChanged(fuelPreference, fuelCode);
                getChildFragmentManager().beginTransaction().remove(settingListDialog);
            });

            return true;
        });

        // Total Mileage preference
        totalMileagePref = findPreference("totalMileage");
        assert totalMileagePref != null;
        totalMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.totalMileage), unitKM));
        totalMileagePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(totalMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });

        avgMileagePref = findPreference("avgMileage");
        assert avgMileagePref != null;
        avgMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.avgMileage), unitKM));
        avgMileagePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(avgMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });

        // District(sigun and sido) of interest stored in SharedPreferences
        spinnerPref = findPreference(Constants.DISTRICT);
        sigunCode = jsonDistrict.optString(2);
        if(spinnerPref != null && jsonDistrict != null) {
            spinnerPref.setSummaryProvider((Preference.SummaryProvider<Preference>) preference -> {
                if(TextUtils.isEmpty(jsonDistrict.optString(0))) return getString(R.string.pref_entry_void);
                else return String.format("%s %s", jsonDistrict.optString(0), jsonDistrict.optString(1));
            });

            spinnerPref.setOnPreferenceClickListener(v -> {
                //DialogFragment spinnerFragment = new SettingDistSpinnerDialog(spinnerPref, sigunCode);
                DialogFragment spinnerFragment = new SettingDistSpinnerDialog(sigunCode);
                spinnerFragment.show(getChildFragmentManager(), spinnerFragment.getTag());
                return true;
            });
        }

        // Favorite station which has been stored in Room. Not allowed to change here.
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

        Preference versionPref = findPreference("carman_app_version");
        assert versionPref != null;
        final String version = getPackageVersionName();
        versionPref.setSummary(version);

        // Simple preference to explain the preference and call the fragment.
        /*
        Preference gasStation = findPreference(Constants.FAVORITE_GAS);
        Objects.requireNonNull(gasStation).setSummaryProvider(preference -> getString(R.string.pref_summary_gas));
        Preference svcCenter = findPreference(Constants.FAVORITE_SVC);
        Objects.requireNonNull(svcCenter).setSummaryProvider(preference -> getString(R.string.pref_summary_svc));
        */
        // Geofence on and off which requires location and notification permissions
    }

    /*
     * Called immediately after onCreateView() has returned, but before any saved state has been
     * restored in to the view. This should be appropriate to have ViewModel be created and observed
     * for sharing data b/w fragments by getting getViewLifecycleOwner().
     */
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Observe whether the auto data in SettingAutoFragment has changed.
         fragmentModel.getAutoData().observe(this.getViewLifecycleOwner(), jsonArray -> {
             if(jsonArray == null || jsonArray.isNull(0)) {
                autoInfoPref.setSummaryProvider(pref -> empty);
                preferenceCallback.onAutoPreferenceChanged(autoInfoPref, null);
            } else {
                autoInfoList = new ArrayList<>();
                for(int i = 0; i < jsonArray.length(); i++) {
                    autoInfoList.add(jsonArray.optString(i));
                }

                // Query the registered number and save the data in the room by the autoId.
                autoInfoPref.showProgressBar(true);
                queryAutoMaker(jsonArray.optString(0));
                preferenceCallback.onAutoPreferenceChanged(autoInfoPref, jsonArray.toString());
            }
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
    public void setAutoMakerSnapshot(DocumentSnapshot makershot) {
        // Upon completion of querying the auto maker, seqduentially re-query the auto model
        // with the auto make id from the snapshot.
        regMakerNum = String.valueOf(makershot.getLong("reg_maker"));
        // If the automodel exisits, keep querying the model registration number. If not, hide the
        // progressbar when the automaker queries the number.
        String modelValue = autoInfoList.get(AutoInfo.Model.ordinal());
        if(!TextUtils.isEmpty(modelValue) && !modelValue.equals(empty)) {
            queryAutoModel(makershot.getId(), modelValue);
        } else {
            String summary = String.format("%s [ %s ]", makershot.getId(), regMakerNum);
            setSpannedAutoSummary(autoInfoPref, summary);
            autoInfoPref.showProgressBar(false);
        }
    }
    // queryAutoModel() defined in the parent fragment(SettingBaseFragment) queries the auto model,
    // the oil of which implement the method to have the registration number of the auto model,
    // then set the summary.
    @Override
    public void setAutoModelSnapshot(DocumentSnapshot modelshot) {
        // The auto preference summary depends on whether the model name is set because
        // queryAutoModel() would notify null to the listener w/o the model name.
        if(modelshot != null && modelshot.exists()) {
            String num = String.valueOf(modelshot.getLong("reg_model"));
            log.i("automodel number: %s", num);
            String summary = String.format("%s [ %s ] %7s [ %s ]",
                    autoInfoList.get(AutoInfo.Maker.ordinal()), regMakerNum, modelshot.getId(), num);
            setSpannedAutoSummary(autoInfoPref, summary);
            autoInfoPref.showProgressBar(false);
        }
    }

    private void updatePreferenceSummary(Preference preference, int inputType) {
        String title = Objects.requireNonNull(preference.getTitle()).toString();
        String summary = Objects.requireNonNull(preference.getSummary()).toString();

        settingEditDialog = new SettingEditDialog(title, summary, inputType);
        settingEditDialog.show(getChildFragmentManager(), settingEditDialog.getTag());
        getChildFragmentManager().setFragmentResultListener("preference", this, (req, res) -> {
            final String result = res.getString("summary");
            switch(preference.getKey()){
                case "carman_pref_autoname":
                    preference.setSummary(result);
                    preferenceCallback.onAutoPreferenceChanged(preference, result);
                    break;
                case "totalMileage":
                case "avgMileage":
                    preference.setSummary(String.format("%s%4s", result, "km"));
                    assert result != null;
                    int mileage = Integer.parseInt(result.replace(",",""));
                    preferenceCallback.onAutoPreferenceChanged(preference, mileage);
                    break;
                default:break;
            }

            getChildFragmentManager().beginTransaction().remove(settingEditDialog);
        });

    }

    // When the spinner changes and another auto comes in, reset the auto data to each preferences
    // in the same fragment.
    public void updateAutoInfo(SettingPreferenceDao.SettingPreference preference) {
        this.autoPref = preference;
        autoInfoPref.setSummaryProvider(summary -> "");
        autoNamePref.setSummary(autoPref.autoName);

        if(!TextUtils.isEmpty(autoPref.autoInfo)) {
            parseAutoData(autoPref.autoInfo);
            autoInfoPref.showProgressBar(true);
            queryAutoMaker(autoInfoList.get(AutoInfo.Maker.ordinal()));
        } else autoInfoPref.setSummaryProvider(summary -> empty);

        for(int i = 0; i < arrFuelCode.length; i++) {
            if(arrFuelCode[i].equals(autoPref.fuelType)) {
                fuelPreference.setSummary(arrFuelName[i]);
                break;
            }
        }

        avgMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.avgMileage), unitKM));
        totalMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.totalMileage), unitKM));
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
    private void getCroppedImageResult(ActivityResult result) {
        if(result.getData() == null) return;
        Uri croppedImageUri = result.getData().getData();
        uploadUserImage(croppedImageUri);

        //userImagePref.setProgressBarVisibility(View.VISIBLE);
        assert croppedImageUri != null;
        glideUserImageToIcon(croppedImageUri);
    }

    private void glideUserImageToIcon(Uri uri) {
        final float scale = requireContext().getResources().getDisplayMetrics().density;
        final int size = (int)(Constants.ICON_SIZE_PREFERENCE * scale + 0.5f);
        Glide.with(this).load(uri).override(size)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .fitCenter()
                .circleCrop()
                .into(new CustomTarget<Drawable>() {
                    @Override
                    public void onResourceReady(@NonNull Drawable res,
                                                @Nullable Transition<? super Drawable> transition) {
                        userInfo.setIcon(res);
                    }
                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    public void uploadUserImage(Uri uri) {
        final StorageReference userImgRef = storage.getReference().child("user_pic/" + userId + ".png");
        if(uri == null) {
            userImgRef.delete().addOnSuccessListener(aVoid -> {
                final String msg = getString(R.string.pref_snackbar_image_deleted);
                Snackbar.make(parentView, msg, Snackbar.LENGTH_SHORT).show();

                userRef.update("user_pic", null).addOnSuccessListener(bVoid -> {
                    //userImagePref.setUserIcon(null);
                    mSettings.edit().putString(PREF_USER_IMAGE, null).apply();
                    updatePostUserImage(null);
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
                        //userImagePref.setProgressBarVisibility(View.GONE);
                        //userImagePref.setUserIcon(uri);
                        mSettings.edit().putString(PREF_USER_IMAGE, uri.toString()).apply();
                    }
                });

                // Update the user image in the posting items wrtiiten by the user.
                updatePostUserImage(downloadUserImageUri);
            }
        });
    }

    // Query the posting board to match any post and update the user image.
    private void updatePostUserImage(Uri uri) {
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

    // Starting from API level 33 the getPackageInfo(String, int) method of PackageManager class
    // is deprecated. Refactor required to use PackageInfoCompat.
    private String getPackageVersionName() {
        PackageInfo packageInfo;
        try {
            if(Build.VERSION.SDK_INT > Build.VERSION_CODES.TIRAMISU) {
                packageInfo = requireActivity().getPackageManager().getPackageInfo(
                        requireActivity().getPackageName(), PackageManager.PackageInfoFlags.of(0));
            } else {
                packageInfo = requireActivity().getPackageManager().getPackageInfo(
                        requireActivity().getPackageName(), 0);
            }

            return packageInfo.versionName;

        } catch(PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return null;
        }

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