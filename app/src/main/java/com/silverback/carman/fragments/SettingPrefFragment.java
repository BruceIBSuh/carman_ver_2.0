package com.silverback.carman.fragments;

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
import android.util.Log;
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
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.CropImageActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderDao;
import com.silverback.carman.database.SettingPreferenceDao;
import com.silverback.carman.dialogs.FullSizeDialogUtil;
import com.silverback.carman.dialogs.ImageChooserFragment;
import com.silverback.carman.dialogs.SettingDistSpinnerDialog;
import com.silverback.carman.dialogs.SettingEditDialog;
import com.silverback.carman.dialogs.SettingListDialog;
import com.silverback.carman.dialogs.SettingUserNameDialog;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.views.AutoDataPreference;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class SettingPrefFragment extends SettingBaseFragment {

    private final PreferenceChangeListener preferenceCallback;
    private PermissionCheckUtil permUtil;
    private FirebaseStorage storage;
    private DocumentReference userRef;
    private SharedPreferences mSettings;
    private DialogFragment imgChooserDialog;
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
    private int regMakerNum;
    private String userId;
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

    @SuppressWarnings("deprecation")
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        userId = requireArguments().getString("userId");

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            autoPref = requireArguments().getParcelable("autoData", SettingPreferenceDao.SettingPreference.class);
        } else autoPref = requireArguments().getParcelable("autoData");


        try {jsonDistrict = new JSONArray(requireArguments().getString("district"));}
        catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        this.empty = getString(R.string.pref_entry_void);
        this.unitKM = getString(R.string.unit_km);
        this.arrFuelCode = getResources().getStringArray(R.array.spinner_fuel_code);
        this.arrFuelName = getResources().getStringArray(R.array.spinner_fuel_name);

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        CarmanDatabase mRoom = CarmanDatabase.getDatabaseInstance(getContext());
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

        userInfo = findPreference("category_userinfo");
        String uri = mSettings.getString(Constants.USER_IMAGE, null);
        if(!TextUtils.isEmpty(uri)) glideUserImageToIcon(Uri.parse(uri));

        Preference userImgPref = findPreference("userImage");
        Objects.requireNonNull(userImgPref).setOnPreferenceClickListener(pref -> {
            if(imgChooserDialog == null || !imgChooserDialog.isAdded()) {
                imgChooserDialog = ImageChooserFragment.getInstance();
            }

            Bundle args = new Bundle();
            args.putBoolean("isYoutubeVisible", false);
            imgChooserDialog.setArguments(args);
            imgChooserDialog.show(getChildFragmentManager(), imgChooserDialog.getTag());
            getChildFragmentManager().setFragmentResultListener("requestMedia", imgChooserDialog, (req, res) -> {
                if(req.matches("requestMedia")) selectImageMedia(res.getInt("mediaType"));
            });

            return true;
        });

        userNamePref = findPreference(Constants.USER_NAME);
        String userName = mSettings.getString(Constants.USER_NAME, getString(R.string.pref_entry_void));
        userNamePref.setSummary(userName);
        userNamePref.setOnPreferenceClickListener(view -> {
            SettingUserNameDialog userNameDialog = new SettingUserNameDialog(userName, userId);
            userNameDialog.show(getChildFragmentManager(), userNameDialog.getTag());
            getChildFragmentManager().setFragmentResultListener("reqUserName", this, (req, res) -> {
                String result = res.getString("userName", getString(R.string.pref_entry_void));
                userNamePref.setSummary(result);
                mSettings.edit().putString(Constants.USER_NAME, result).apply();
            });
            return true;
        });

        autoNamePref = findPreference(Constants.AUTO_NAME);
        assert autoNamePref != null;
        autoNamePref.setSummary(autoPref.autoName);
        autoNamePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(autoNamePref, InputType.TYPE_CLASS_TEXT);
            return true;
        });

        autoInfoPref = findPreference(Constants.AUTO_DATA);
        assert autoInfoPref != null;
        if(!TextUtils.isEmpty(autoPref.autoInfo)) {
            parseAutoData(autoPref.autoInfo);
            if(!autoInfoList.isEmpty()) {
                queryAutoMaker(autoInfoList.get(0));
                autoInfoPref.showProgressBar(true);
            }
        } else autoInfoPref.setSummaryProvider(pref -> empty);


        fuelPreference = findPreference(Constants.FUEL_TYPE);
        assert fuelPreference != null;
        if( Arrays.asList(arrFuelCode).contains(autoPref.fuelType)) {
            for(int i = 0; i < arrFuelCode.length; i++) {
                if(arrFuelCode[i].equals(autoPref.fuelType)) {
                    fuelPreference.setSummary(arrFuelName[i]);
                    break;
                }
            }
        } else fuelPreference.setSummary(autoPref.fuelType);

        fuelPreference.setOnPreferenceClickListener(preference -> {
            if(Arrays.asList(arrFuelCode).contains(autoPref.fuelType)) {
                settingListDialog = new SettingListDialog(fuelPreference);
                settingListDialog.show(getChildFragmentManager(), settingListDialog.getTag());

                getChildFragmentManager().setFragmentResultListener("preference", getViewLifecycleOwner(), (req, res) -> {
                    final String fuelName = res.getString("fuelName");
                    final String fuelCode = res.getString("fuelCode");

                    fuelPreference.setSummary(fuelName);
                    preferenceCallback.onAutoPreferenceChanged(fuelPreference, fuelCode);
                    getChildFragmentManager().beginTransaction().remove(settingListDialog).commit();
                });

            } else {
                Snackbar.make(requireView(), getString(R.string.setting_msg_change_fuel), Snackbar.LENGTH_SHORT).show();
            }

            return true;

        });

        totalMileagePref = findPreference(Constants.TOTAL_MILEAGE);
        assert totalMileagePref != null;
        totalMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.totalMileage), unitKM));
        totalMileagePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(totalMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });

        avgMileagePref = findPreference(Constants.AVG_MILEAGE);
        assert avgMileagePref != null;
        avgMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.avgMileage), unitKM));
        avgMileagePref.setOnPreferenceClickListener(preference -> {
            updatePreferenceSummary(avgMileagePref, InputType.TYPE_CLASS_NUMBER);
            return true;
        });

        spinnerPref = findPreference(Constants.DISTRICT);
        sigunCode = jsonDistrict.optString(2);
        if(spinnerPref != null && jsonDistrict != null) {
            spinnerPref.setSummaryProvider((Preference.SummaryProvider<Preference>) preference -> {
                if(TextUtils.isEmpty(jsonDistrict.optString(0))) return getString(R.string.pref_entry_void);
                else return String.format("%s %s", jsonDistrict.optString(0), jsonDistrict.optString(1));
            });

            spinnerPref.setOnPreferenceClickListener(v -> {
                DialogFragment spinnerFragment = new SettingDistSpinnerDialog(sigunCode);
                spinnerFragment.show(getChildFragmentManager(), spinnerFragment.getTag());
                return true;
            });
        }

        favorite = findPreference(Constants.FAVORITE);
        assert mRoom != null;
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

        Preference versionPref = findPreference("carman_app_version");
        assert versionPref != null;
        final String version = getPackageVersionName();
        versionPref.setSummary(version);

        Preference licensePref = findPreference("carman_app_license");
        assert licensePref != null;
        licensePref.setOnPreferenceClickListener(v -> {
            showLicenseContent();
            return true;
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fragmentModel.getAutoData().observe(this.getViewLifecycleOwner(), jsonArray -> {
            if(jsonArray == null || jsonArray.isNull(0)) {
                autoInfoPref.setSummaryProvider(pref -> empty);
                fuelPreference.setSummary(getString(R.string.general_spinner_gasoline));
                autoPref.fuelType = "B027";
                preferenceCallback.onAutoPreferenceChanged(autoInfoPref, null);

            } else {
                autoInfoList = new ArrayList<>();
                for(int i = 0; i < jsonArray.length(); i++) {
                    autoInfoList.add(jsonArray.optString(i));
                }

                autoInfoPref.showProgressBar(true);
                queryAutoMaker(jsonArray.optString(0));
                preferenceCallback.onAutoPreferenceChanged(autoInfoPref, jsonArray.toString());

                String engineType = autoInfoList.get(AutoInfo.Engine.ordinal());
                if(!TextUtils.isEmpty(engineType)) {
                    String fuelName = null;
                    String fuelCode = null;
                    if(engineType.equals(getString(R.string.pref_auto_gasoline))) {
                        fuelName = getString(R.string.general_spinner_gasoline);
                        fuelCode = "B027";
                    } else if(engineType.equals(getString(R.string.pref_auto_diesel))) {
                        fuelName = getString(R.string.general_spinner_diesel);
                        fuelCode = "D047";
                    } else if(engineType.equals(getString(R.string.pref_auto_elec))) {
                        fuelName = getString(R.string.pref_auto_elec);
                        fuelCode = fuelName;
                    } else if(engineType.equals(getString(R.string.pref_auto_hydro))) {
                        fuelName = getString(R.string.pref_auto_hydro);
                        fuelCode = fuelName;
                    } else if(engineType.equals(getString(R.string.pref_auto_hybrid))) {
                        fuelName = getString(R.string.pref_auto_hybrid);
                        fuelCode = fuelName;
                    } else if(engineType.equals("LPG")) {
                        fuelName = "LPG";
                        fuelCode = "K015";
                    }

                    if(!TextUtils.isEmpty(fuelName) ) {
                        autoPref.fuelType = fuelCode;
                        mSettings.edit().putString(Constants.FUEL_TYPE, fuelCode).apply();
                        fuelPreference.setSummary(fuelName);
                    }

                    preferenceCallback.onAutoPreferenceChanged(fuelPreference, fuelCode);
                }
            }
        });

        fragmentModel.getDefaultDistrict().observe(getViewLifecycleOwner(), dist -> {
            sigunCode = dist.get(2);
            spinnerPref.setSummaryProvider(pref -> String.format("%s %s", dist.get(0), dist.get(1)));
            JSONArray jsonArray = new JSONArray(dist);
            mSettings.edit().putString(Constants.DISTRICT, jsonArray.toString()).apply();
        });
    }

    @Override
    public void setAutoMakerSnapshot(DocumentSnapshot makershot) {
        if(makershot == null) {
            autoInfoPref.showProgressBar(false);
            autoInfoPref.setSummaryProvider(pref -> empty);
            return;
        }

        String modelValue = autoInfoList.get(AutoInfo.Model.ordinal());
        regMakerNum = (int)oAutoMakerData.regMaker;

        if(!TextUtils.isEmpty(modelValue) && !modelValue.equals(empty)) {
            queryAutoModel(makershot, modelValue);
        } else {
            String summary = String.format("%s [ %s ]", oAutoMakerData.autoMaker.get(0), regMakerNum);
            setSpannedAutoSummary(autoInfoPref, summary);
            autoInfoPref.showProgressBar(false);
        }
    }

    @Override
    public void setAutoModelSnapshot(DocumentSnapshot modelshot) {
        if(modelshot != null && modelshot.exists()) {
            int regModel = (int)oAutoModelData.regModel;
            String summary = String.format("%s [ %s ] %10s [ %s ]",
                    autoInfoList.get(AutoInfo.Maker.ordinal()), regMakerNum,
                    oAutoModelData.autoModel.get(0), (int)oAutoModelData.regModel );
            setSpannedAutoSummary(autoInfoPref, summary);
        } else {
            String summary = String.format("%s [ %s ]", oAutoMakerData.autoMaker.get(0), regMakerNum);
            setSpannedAutoSummary(autoInfoPref, summary);
        }

        autoInfoPref.showProgressBar(false);
    }

    private void updatePreferenceSummary(Preference preference, int inputType) {
        String title = Objects.requireNonNull(preference.getTitle()).toString();
        String summary = Objects.requireNonNull(preference.getSummary()).toString();

        settingEditDialog = new SettingEditDialog(title, summary, inputType);
        settingEditDialog.show(getChildFragmentManager(), settingEditDialog.getTag());

        getChildFragmentManager().setFragmentResultListener("preference", this, (req, res) -> {
            final String result = res.getString("summary");
            switch (preference.getKey()) {
                case Constants.AUTO_NAME -> {
                    preference.setSummary(result);
                    preferenceCallback.onAutoPreferenceChanged(preference, result);
                }

                case Constants.TOTAL_MILEAGE , Constants.AVG_MILEAGE -> {
                    preference.setSummary(String.format("%s%4s", result, "km"));
                    assert result != null;
                    int mileage = Integer.parseInt(result.replace(",", ""));
                    preferenceCallback.onAutoPreferenceChanged(preference, mileage);
                }

                default -> {}
            }

            getChildFragmentManager().beginTransaction().remove(settingEditDialog).commit();
        });

    }

    public void updateAutoInfo(SettingPreferenceDao.SettingPreference preference) {
        this.autoPref = preference;
        autoInfoPref.setSummaryProvider(summary -> null);
        autoNamePref.setSummary(autoPref.autoName);

        if(!TextUtils.isEmpty(autoPref.autoInfo)) {
            parseAutoData(autoPref.autoInfo);
            autoInfoPref.showProgressBar(true);
            queryAutoMaker(autoInfoList.get(AutoInfo.Maker.ordinal()));
        } else {
            autoInfoPref.setSummaryProvider(summary -> empty);
            autoPref.fuelType = "B027";
        }

        if(Arrays.asList(arrFuelCode).contains(autoPref.fuelType)) {
            for(int i = 0; i < arrFuelCode.length; i++) {
                if(arrFuelCode[i].equals(autoPref.fuelType)) {
                    fuelPreference.setSummary(arrFuelName[i]);
                    break;
                }
            }
        } else {
            autoPref.fuelType = preference.fuelType;
            fuelPreference.setSummary(autoPref.fuelType);
        }

        avgMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.avgMileage), unitKM));
        totalMileagePref.setSummary(String.format("%s%4s", df.format(autoPref.totalMileage), unitKM));
    }


    public void requestPermCallback(boolean result) {}

    @RequiresApi(api = Build.VERSION_CODES.S)
    public void requestPermCallback(Map<String, Boolean> result) {}

    public void selectImageMedia(int opt) {
        ImageMedia media = ImageMedia.values()[opt];
        switch (media) {
            case GALLERY -> mGetContent.launch("image/*");

            case CAMERA -> {
                final String perm = Manifest.permission.CAMERA;
                final String rationale = "permission required to use Camera";
                final Context context = parentView.getContext();
                permUtil.checkRuntimeSinglePerm(requireActivity(), perm, rationale, () -> {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US);
                    File tmpFile = new File(requireContext().getCacheDir(), sdf.format(new Date()) + ".jpg");
                    photoUri = FileProvider.getUriForFile(context, Constants.FILE_IMAGES, tmpFile);
                    mTakePicture.launch(photoUri);
                });
            }

            case NO_IMAGE -> uploadUserImage(null);
        }
    }

    private void getAttachedImageUriCallback(Uri uri) {
        if(uri == null) return;

        ApplyImageResourceUtil imgUtil = new ApplyImageResourceUtil(parentView.getContext());
        int orientation = imgUtil.getImageOrientation(uri);
        if(orientation != 0) uri = imgUtil.rotateBitmapUri(uri, orientation);

        Intent intent = new Intent(parentView.getContext(), CropImageActivity.class);
        intent.setData(uri);
        cropImageResultLauncher.launch(intent);
    }

    private void getCameraImage(boolean isTaken) {
        if(isTaken) {
            Intent intent = new Intent(parentView.getContext(), CropImageActivity.class);
            intent.setData(photoUri);
            cropImageResultLauncher.launch(intent);
        }
    }

    private void getCroppedImageResult(ActivityResult result) {
        if(result.getData() == null) return;
        byte[] byteCroppedImage = result.getData().getByteArrayExtra("byteArray");
        uploadUserImage(byteCroppedImage);
    }

    private void glideUserImageToIcon(Uri uri) {
        final float scale = requireContext().getResources().getDisplayMetrics().density;
        final int size = (int)(Constants.ICON_SIZE_PREFERENCE * scale);// + 0.5f);
        Glide.with(this).load(uri).override(size)
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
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

    public void uploadUserImage(byte[] byteCroppedImg) {
        final StorageReference userImgRef = storage.getReference().child("user_pic/" + userId + ".jpg");
        if(byteCroppedImg == null) {
            userImgRef.delete().addOnSuccessListener(aVoid ->
                    userRef.update("user_pic", null).addOnSuccessListener(bVoid -> {
                        mSettings.edit().putString(Constants.USER_IMAGE, null).apply();
                        userInfo.setIcon(R.drawable.ic_user_blank);
                    }).addOnFailureListener(Throwable::printStackTrace));

        } else {
            userImgRef.putBytes(byteCroppedImg).addOnSuccessListener(uploadTask ->
                    userImgRef.getDownloadUrl().addOnCompleteListener(downloadTask -> {
                        if(downloadTask.isSuccessful()) {
                            Uri uri = downloadTask.getResult();
                            userRef.update("user_pic", uri.toString()).addOnSuccessListener(aVoid -> {
                                glideUserImageToIcon(uri);
                                mSettings.edit().putString(Constants.USER_IMAGE, uri.toString()).apply();
                            });
                        }
                     }))
                    .addOnFailureListener(Throwable::printStackTrace);
        }
    }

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
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }

            return null;
        }
    }

    private void showLicenseContent() {
        String title = getString(R.string.pref_title_license);
        String fileName = FirebaseRemoteConfig.getInstance().getString("pref_license");
        String path = "admin_docs/" + fileName;

        File extFileDir;
        File[] extFilesDirs = ContextCompat.getExternalFilesDirs(requireContext().getApplicationContext(), null);
        if(extFilesDirs.length > 0) extFileDir = extFilesDirs[0];
        else extFileDir = requireContext().getExternalFilesDir(null);

        boolean hasFileSaved = false;
        assert extFileDir != null;

        for(File f : Objects.requireNonNull(extFileDir.listFiles())) {
            if(f.getName().equals(fileName)) {
                hasFileSaved = true;
                readFileFromStorage(f, title);
                break;
            }
        }

        if(!hasFileSaved) {
            for(File f : Objects.requireNonNull(extFileDir.listFiles())) {
                String[] name = f.getName().split("[(_\\d).]+");
                if(fileName.contains(name[0])) {
                    if(f.delete()) break;
                }
            }

            File file = new File(extFileDir, fileName);
            storage.getReference().child(path).getFile(file).addOnSuccessListener(task ->
                    readFileFromStorage(file, title)
            );
        }

    }

    private void readFileFromStorage(File file, String title) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = new FileInputStream(file);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {

            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }

            FullSizeDialogUtil dialog = FullSizeDialogUtil.getInstance(title, sb.toString(), false);
            dialog.show(requireActivity().getSupportFragmentManager(), dialog.getTag());

        } catch (IOException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

}