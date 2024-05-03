package com.silverback.carman.dialogs;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.BlendModeColorFilterCompat;
import androidx.core.graphics.BlendModeCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.SigunSpinnerAdapter;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.databinding.DialogRegisterServiceBinding;
import com.silverback.carman.threads.DistSpinnerTask;
import com.silverback.carman.threads.GeocoderReverseTask;
import com.silverback.carman.threads.GeocoderTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.threads.ThreadTask;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.OpinetViewModel;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


public class ServiceRegisterDialog extends DialogFragment implements
        AdapterView.OnItemSelectedListener, TextWatcher {

    private DialogRegisterServiceBinding binding;
    private SharedPreferences mSettings;
    private FirebaseFirestore firestore;
    private FragmentSharedModel fragmentModel;
    private DistSpinnerTask spinnerTask;
    private GeocoderReverseTask geoReverseTask;
    private GeocoderTask geocoderTask;
    private ThreadTask locationTask;
    private OpinetViewModel opinetModel;
    private LocationViewModel locationModel;
    private SigunSpinnerAdapter sigunAdapter;
    private AlertDialog dialog;
    private Location mLocation;
    private PermissionCheckUtil permUtil;
    private String mAddress;
    private String svcName;
    private String distCode;
    private String userName;
    private String company;

    private int mSidoItemPos, mSigunItemPos, tmpSigunPos;
    private boolean isLocationFetched;
    private boolean isRegistered;
    private int GEOFENCE_RADIUS, MAX_COMMENT_LENGTH;

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getSettingResultBack);

    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> permLauncher2 = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    private ServiceRegisterDialog() {}

    public static ServiceRegisterDialog newInstance(String name, String distCode) {
        ServiceRegisterDialog dialogFragment = new ServiceRegisterDialog();
        Bundle args = new Bundle();
        args.putString("provider", name);
        args.putString("distCode", distCode);
        dialogFragment.setArguments(args);
        return dialogFragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        svcName = requireArguments().getString("provider");
        distCode = requireArguments().getString("distCode");

        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        firestore = FirebaseFirestore.getInstance();

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        locationModel = new ViewModelProvider(this).get(LocationViewModel.class);

        GEOFENCE_RADIUS = (int)FirebaseRemoteConfig.getInstance().getLong("geofence_radius");
        MAX_COMMENT_LENGTH = (int)FirebaseRemoteConfig.getInstance().getLong("post_comment_length");


    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogRegisterServiceBinding.inflate(getLayoutInflater());
        setCancelable(false);

        userName = mSettings.getString(Constants.USER_NAME, null);
        binding.tvRegisterTitle.setText(svcName);
        binding.tvCommentLength.setText(String.format("%s/%s", 0, MAX_COMMENT_LENGTH));
        createDistrictSpinners();

        ArrayAdapter<CharSequence> companyAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.svc_company, R.layout.spinner_settings_entry);
        companyAdapter.setDropDownViewResource(R.layout.spinner_settings_dropdown);

        binding.spinnerSido.setOnItemSelectedListener(this);
        binding.spinnerSigun.setOnItemSelectedListener(this);
        binding.spinnerCompany.setOnItemSelectedListener(this);
        binding.btnCurrentLocation.setOnClickListener(view -> checkPermission());
        binding.etServiceComment.addTextChangedListener(this);

        binding.expenseBtnResetRatingbar.setOnClickListener(view -> binding.rbService.setRating(0f));
        binding.rbService.setOnRatingBarChangeListener((rb, rating, user) -> {
            if(TextUtils.isEmpty(userName) && rating > 0) {
                binding.rbService.setRating(0f);
                createUserName();
            }
        });

        binding.etServiceComment.addTextChangedListener(this);
        binding.etServiceComment.setOnFocusChangeListener((view, b) -> {
            if(b && TextUtils.isEmpty(userName)) {
                createUserName();
                view.clearFocus();
            }
        });

        dialog = new AlertDialog.Builder(requireContext())
                .setView(binding.getRoot())
                .setPositiveButton(R.string.dialog_btn_confirm, null)
                .setNegativeButton(R.string.dialog_btn_cancel, null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            Button btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btn.setOnClickListener(view -> {
                binding.progbarRegister.setVisibility(View.VISIBLE);
                fetchGeocoderLocation();
            });
        });

        return dialog;
    }

    @Override
    public void onPause() {
        if(spinnerTask != null) spinnerTask = null;
        if(locationTask != null) locationTask = null;
        if(geoReverseTask != null) geoReverseTask = null;
        if(geocoderTask != null) geocoderTask = null;
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
        if(parent == binding.spinnerCompany) {
            company = parent.getItemAtPosition(pos).toString();

        } else if(parent == binding.spinnerSido) {
            spinnerTask = ThreadManager.loadDistSpinnerTask(getContext(), opinetModel, pos);
            if(pos != mSidoItemPos) mSigunItemPos = 0;

        } else tmpSigunPos = pos;
    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {}

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int coussssnt) {
        SpannableString ss = new SpannableString(String.format("%s/%s", s.length(), MAX_COMMENT_LENGTH));
        if(s.length() <= MAX_COMMENT_LENGTH - 10) {
            binding.tvCommentLength.setText(String.format("%s/%s", s.length(), MAX_COMMENT_LENGTH));
        } else if(s.length() > MAX_COMMENT_LENGTH - 10 && s.length() <= MAX_COMMENT_LENGTH) {
            ss.setSpan(new ForegroundColorSpan(Color.RED),
                    0, (int)Math.log10(MAX_COMMENT_LENGTH) + 1,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            );

            binding.tvCommentLength.setText(ss);

        } else {
            binding.etServiceComment.setText(s.toString().substring(0, s.length() - 1));
            binding.etServiceComment.setSelection(s.length() - 1);
            binding.etServiceComment.setEnabled(false);

            final String msg = getString(R.string.dialog_memo_limit);
            Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_INDEFINITE);
            snackbar.setActionTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            snackbar.setAction(getString(R.string.confirm), v -> {
                binding.etServiceComment.setEnabled(true);
                snackbar.dismiss();
            });
            snackbar.show();
        }
    }

    @Override
    public void afterTextChanged(Editable s) {}

    private void createDistrictSpinners() {
        String sidoCode = distCode.substring(0, 2);
        String sigunCode = distCode.substring(2, 4);
        mSidoItemPos = Integer.parseInt(sidoCode) - 1;
        mSigunItemPos = Integer.parseInt(sigunCode) -1;

        ArrayAdapter<CharSequence> sidoAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.sido_name, R.layout.spinner_settings_entry);
        sidoAdapter.setDropDownViewResource(R.layout.spinner_settings_dropdown);
        binding.spinnerSido.setAdapter(sidoAdapter);
        binding.spinnerSido.setSelection(mSidoItemPos);

        ArrayAdapter<CharSequence> svcAdapter = ArrayAdapter.createFromResource (
                requireContext(), R.array.svc_company, R.layout.spinner_service_name
        );
        svcAdapter.setDropDownViewResource(R.layout.spinner_service_name_dropdown);
        binding.spinnerCompany.setAdapter(svcAdapter);


        opinetModel.getSpinnerDataList().observe(this, sigunList -> {
            sigunAdapter = new SigunSpinnerAdapter(getContext());
            sigunAdapter.addSigunList(sigunList);
            binding.spinnerSigun.setAdapter(sigunAdapter);
            binding.spinnerSigun.setSelection(mSigunItemPos);
        });


    }

    private void setReverseGeocoderAddrs() {
        binding.progbarLocation.setVisibility(View.VISIBLE);
        locationTask = ThreadManager.fetchLocationTask(getContext(), locationModel);
        locationModel.getLocation().observe(this, location -> {
            isLocationFetched = true;
            mLocation = location;
            geoReverseTask = ThreadManager.startReverseGeocoderTask(getContext(), locationModel, location);
        });

        locationModel.getLocationException().observe(this, msg -> {
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
            isLocationFetched = false;
            binding.progbarLocation.setVisibility(View.GONE);
        });

        locationModel.getAddress().observe(this, address -> {
            binding.rootviewRegister.removeView(binding.progbarLocation);
            mAddress = address;
            final String[] arrAddrs = TextUtils.split(address, "\\s+");
            final StringBuilder strbldr = new StringBuilder();
            for(int i = 2; i < arrAddrs.length; i++) strbldr.append(arrAddrs[i]).append(" ");

            binding.tvSido.setVisibility(View.VISIBLE);
            binding.tvSigun.setVisibility(View.VISIBLE);
            binding.spinnerSido.setVisibility(View.GONE);
            binding.spinnerSigun.setVisibility(View.GONE);

            binding.tvSido.setText(arrAddrs[0]);
            binding.tvSigun.setText(arrAddrs[1]);
            binding.etAddrsDetail.setText(strbldr.toString());
            binding.progbarLocation.setVisibility(View.GONE);
        });

        locationModel.getGeocoderException().observe(this, msg ->
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show()
        );
    }


    private void fetchGeocoderLocation() {
        if(isLocationFetched && mLocation != null && mAddress != null) registerService();
        else {
            mAddress = binding.spinnerSido.getSelectedItem() + " "
                    + sigunAdapter.getItem(tmpSigunPos).getAreaName() + " "
                    + binding.etAddrsDetail.getText();

            geocoderTask = ThreadManager.getInstance().startGeocoderTask(
                    getContext(), locationModel, mAddress);

            locationModel.getGeocoderLocation().observe(this, location -> {
                mLocation = location;
                registerService();
            });

            locationModel.getGeocoderException().observe(this, msg ->
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show()
            );
        }
    }

    private boolean checkGeofenceArea(GeoPoint geoPoint) {
        if(mLocation == null || geoPoint == null) return false;
        Location geoLocation = new Location("geopoint");
        geoLocation.setLatitude(geoPoint.getLatitude());
        geoLocation.setLongitude(geoPoint.getLongitude());
        return mLocation.distanceTo(geoLocation) < GEOFENCE_RADIUS;
    }

    private void registerService() {
        isRegistered = false;
        binding.progbarRegister.setVisibility(View.VISIBLE);

        final int color = ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark);
        ColorFilter filter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(color, BlendModeCompat.SRC_ATOP);
        binding.progbarRegister.getIndeterminateDrawable().setColorFilter(filter);


        if(TextUtils.isEmpty(binding.etAddrsDetail.getText())) {

            final String msg = getString(R.string.svc_no_addrs_detail);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            binding.rootviewRegister.removeView(binding.progbarRegister);
            return;
        }

        Map<String, Object> svcData = new HashMap<>();
        svcData.put("svc_name", svcName);
        svcData.put("phone", binding.etPhone.getText().toString());
        svcData.put("address", mAddress);
        svcData.put("company", company);
        svcData.put("geopoint", new GeoPoint(mLocation.getLatitude(), mLocation.getLongitude()));

        final CollectionReference colRef = firestore.collection("svc_station");
        colRef.whereEqualTo("svc_company", company).whereEqualTo("svc_name", svcName).get()
                .addOnSuccessListener(snapshot -> {
                    if(!snapshot.isEmpty()) {
                        for(QueryDocumentSnapshot doc : snapshot) {
                            GeoPoint geoPoint = (GeoPoint)doc.get("geopoint");
                            isRegistered = checkGeofenceArea(geoPoint);
                            uploadServiceComment(doc.getId());
                            break;
                        }
                    }

                    if(!isRegistered) {
                        colRef.add(svcData).addOnSuccessListener(docRef -> {
                            final String comment = binding.etServiceComment.getText().toString();
                            if(binding.rbService.getRating() > 0 || !comment.isEmpty()) {
                                String docId = docRef.getId();
                                uploadServiceComment(docId);
                            } else {
                                FavProviderEntity svcEntity = createFavServiceModel(docRef.getId());
                                fragmentModel.getRegisteredSvcEntity().setValue(svcEntity);
                                dialog.dismiss();
                            }

                        }).addOnFailureListener(e -> {
                            String msg = getString(R.string.err_upload);
                            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        });
                    }

                    binding.progbarRegister.setVisibility(View.GONE);

                }).addOnFailureListener(e -> dialog.dismiss());
    }

    private FavProviderEntity createFavServiceModel(String docId) {
        FavProviderEntity svcEntity = new FavProviderEntity();
        svcEntity.stationId = docId;
        svcEntity.addrsNew = mAddress;
        svcEntity.addrsOld = mAddress;
        svcEntity.stationName = svcName;
        svcEntity.latitude = mLocation.getLatitude();
        svcEntity.longitude = mLocation.getLongitude();

        return svcEntity;
    }

    private void uploadServiceComment(String docId) {
        FavProviderEntity svcEntity = createFavServiceModel(docId);
        fragmentModel.getRegisteredSvcEntity().setValue(svcEntity);

        WriteBatch batch = firestore.batch();
        DocumentReference docRef = firestore.collection("svc_eval").document(docId);
        if(binding.rbService.getRating() > 0) {
            Map<String, Object> ratingData = new HashMap<>();
            ratingData.put("eval_num", FieldValue.increment(1));
            ratingData.put("eval_sum", FieldValue.increment(binding.rbService.getRating()));
            batch.set(docRef, ratingData, SetOptions.merge());
        }

        if(!binding.etServiceComment.getText().toString().isEmpty()) {
            DocumentReference commentRef = docRef.collection("comment").document();
            Map<String, Object> commentData = new HashMap<>();
            commentData.put("timestamp", FieldValue.serverTimestamp());
            commentData.put("name", mSettings.getString(Constants.USER_NAME, null));
            commentData.put("comments", binding.etServiceComment.getText().toString());
            commentData.put("rating", binding.rbService.getRating());
            batch.set(commentRef, commentData);
        }

        batch.commit().addOnCompleteListener(task -> {
            binding.progbarRegister.setVisibility(View.GONE);
            if(task.isSuccessful()) dialog.dismiss();
            else Snackbar.make(binding.getRoot(), "Fail to upload", Snackbar.LENGTH_SHORT).show();
        });
    }

    private void checkPermission() {
        if(permUtil == null) permUtil = PermissionCheckUtil.getInstance();
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PermissionCheckUtil.getInstance().setPermissionLauncher(permLauncher, permLauncher2);
        } else permUtil.setPermissionLauncher(permLauncher, null);

        final String rationale = getString(R.string.perm_fine_location);
        final String[] perms = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.checkRuntimeMultiPerm(requireActivity(),
                    perms, rationale, this::setReverseGeocoderAddrs);
        } else {
            permUtil.checkRuntimeSinglePerm(requireActivity(),
                    perms[0], rationale, this::setReverseGeocoderAddrs);
        }
    }

    private void requestPermCallback(boolean result) {
        try {
            if(!result) throw new SecurityException();
        } catch(SecurityException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {}

    private void createUserName() {
        final String msg = getString(R.string.board_msg_username);
        Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG);
        snackbar.setAction(R.string.board_msg_action_setting, v -> {
            Intent intent = new Intent(requireActivity(), SettingActivity.class);
            intent.putExtra("caller", Constants.REQ_EXPENSE_SETTING_USERNAME);
            activityResultLauncher.launch(intent);
        }).show();
    }

    private void getSettingResultBack(ActivityResult result) {
        if (result.getData() == null) return;
        if (result.getResultCode() == Constants.REQ_EXPENSE_SETTING_USERNAME) {
            userName = result.getData().getStringExtra("userName");
        }
    }
}
