package com.silverback.carman.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.coords.GeoTrans;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseEntity;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.database.GasManagerEntity;
import com.silverback.carman.databinding.FragmentGasManagerBinding;
import com.silverback.carman.dialogs.ExpenseFavoriteDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.StationFavRunnable;
import com.silverback.carman.threads.StationFavTask;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.utils.NumberTextWatcher;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;
import com.silverback.carman.viewmodels.StationViewModel;

import java.lang.reflect.Type;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ExpenseGasFragment extends Fragment implements View.OnClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseGasFragment.class);

    private FragmentManager fm;
    private FragmentGasManagerBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private StationGasRunnable.GasStationItem stnInfo;
    private StationFavRunnable.Info favInfo;
    private StationViewModel stnListModel;
    private LocationViewModel locationModel;
    private FragmentSharedModel fragmentModel;
    private FavoriteGeofenceHelper geofenceHelper;
    private LocationTask locationTask;
    private StationGasTask stnListTask;
    private StationFavTask stnFavTask;
    private SharedPreferences mSettings;
    private SimpleDateFormat sdf;
    private DecimalFormat df;
    private Calendar calendar;
    private PermissionCheckUtil permUtil;
    private String stnName, stnId;
    private String userName;
    private CharSequence literPrice;
    private long geoTime;
    private int geoPrice;
    private boolean isGeofenceIntent, isFavoriteGas;
    private int category;
    private int autoId;
    private int totalMileage;
    private int GEOFENCE_RADIUS, MAX_FAVORITE;

    @Keep
    public ExpenseGasFragment() {}

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getSettingResultBack);

    private final ActivityResultLauncher<String> singlePermLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> multiPermLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        this.autoId = requireArguments().getInt("autoId");
        this.totalMileage = requireArguments().getInt("totalMileage");
        final String action = requireActivity().getIntent().getAction();

        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            isGeofenceIntent = true;
            stnName = requireActivity().getIntent().getStringExtra(Constants.GEO_NAME);
            stnId = requireActivity().getIntent().getStringExtra(Constants.GEO_ID);
            geoTime = requireActivity().getIntent().getLongExtra(Constants.GEO_TIME, -1);
            geoPrice = requireActivity().getIntent().getIntExtra(Constants.GEO_OILPRICE, 0);
            category = requireActivity().getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);
        } else isGeofenceIntent = false;

        firestore = FirebaseFirestore.getInstance();
        mRoom = CarmanDatabase.getDatabaseInstance(requireContext());
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        fm = getParentFragmentManager();

        calendar = Calendar.getInstance(Locale.getDefault());
        df = (DecimalFormat) NumberFormat.getInstance();
        df.applyPattern("#,###");
        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        stnListModel = new ViewModelProvider(requireActivity()).get(StationViewModel.class);
        locationModel = new ViewModelProvider(requireActivity()).get(LocationViewModel.class);

        userName = mSettings.getString(Constants.USER_NAME, null);
        GEOFENCE_RADIUS= (int)FirebaseRemoteConfig.getInstance().getLong("geofence_radius");
        MAX_FAVORITE = (int) FirebaseRemoteConfig.getInstance().getLong("max_fav_stations");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentGasManagerBinding.inflate(inflater, container, false);
        requireActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);

        if(isGeofenceIntent && category == Constants.GAS) initGeofenceIntentAction();

        long visitTime = (isGeofenceIntent)? geoTime : System.currentTimeMillis();
        binding.tvGasDatetime.setText(sdf.format(visitTime));

        totalMileage = mRoom.settingPreferenceModel().getTotalMileage(autoId);
        binding.tvGasMileage.setText(df.format(totalMileage));

        binding.etLiterPrice.setOnFocusChangeListener((v, hasFocus) -> setLiterPriceByFocus(hasFocus));
        binding.etLiterPrice.addTextChangedListener(new NumberTextWatcher(binding.etLiterPrice));
        binding.btnGasFavorite.setOnClickListener(imgbtn -> setGasFavorite());
        binding.btnResetRatingbar.setOnClickListener(view -> binding.rbGasStation.setRating(0f));
        binding.imgbtnGasSearch.setOnClickListener(view -> checkLocationPermByVersion());
        binding.tvGasMileage.setOnClickListener(this);
        binding.tvGasPayment.setOnClickListener(this);
        binding.tvCarwash.setOnClickListener(this);
        binding.tvExtraPayment.setOnClickListener(this);

        binding.tvExtraExpenseStmts.setOnClickListener(v -> {
            String title = getString(R.string.gas_hint_extra_expense);
            int maxLength = (int)FirebaseRemoteConfig.getInstance().getLong("memo_length_misc");
            ((ExpenseActivity) requireActivity()).showMemoPad(getChildFragmentManager(), v, title, maxLength);

            getChildFragmentManager().setFragmentResultListener("memoPad", this, (req, res) -> {
                if(!TextUtils.isEmpty(res.getString("memo"))) {
                    binding.tvExtraExpenseStmts.setText(res.getString("memo"));
                } else binding.tvExtraExpenseStmts.setHint(title);
            });
        });

        binding.rbGasStation.setOnRatingBarChangeListener((rb, rating, user) -> {
            if(TextUtils.isEmpty(userName) && rating > 0) {
                binding.rbGasStation.setRating(0f);
                createUserName();
            }
        });

        binding.tvGasComment.setOnClickListener(v -> {
            if(TextUtils.isEmpty(userName)) createUserName();
            else {
                String title = getString(R.string.gas_station_comment);
                int maxLength = (int)FirebaseRemoteConfig.getInstance().getLong("memo_length_comment");
                ((ExpenseActivity) requireActivity()).showMemoPad(getChildFragmentManager(), v, title, maxLength);

                getChildFragmentManager().setFragmentResultListener("memoPad", this, (req, res) -> {
                    if(!TextUtils.isEmpty(res.getString("memo"))) {
                        binding.tvGasComment.setText(res.getString("memo"));
                    } else binding.tvGasComment.setHint(title);
                });
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if(!isGeofenceIntent) checkLocationPermByVersion();
        else return;

        locationModel.getLocation().observe(getViewLifecycleOwner(), location -> {

            log.i("Location of gas station: %s", location);
            String[] defaultParams = ((ExpenseActivity)requireActivity()).getNearStationParams();
            defaultParams[1] = String.valueOf(GEOFENCE_RADIUS);

            stnListTask = ThreadManager.startGasStationTask(stnListModel, location, defaultParams);
            stnListModel.getCurrentStation().observe(getViewLifecycleOwner(), info -> {
                if(info != null) this.stnInfo = info;
                binding.pbSearchStation.setVisibility(View.GONE);
                binding.btnGasFavorite.setVisibility(View.VISIBLE);
                binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
            });

            stnListModel.getGasExceptionMessage().observe(getViewLifecycleOwner(), msg -> {
                binding.pbSearchStation.setVisibility(View.GONE);
                binding.btnGasFavorite.setVisibility(View.VISIBLE);
                binding.imgbtnGasSearch.setVisibility(View.VISIBLE);

                String err = getString(R.string.err_no_server);
                Snackbar.make(binding.getRoot(), err, Snackbar.LENGTH_INDEFINITE)
                        .setGestureInsetBottomIgnored(true)
                        .setActionTextColor(Color.WHITE)
                        .setAction(R.string.btn_confirm, v -> {})
                        .show();
            });

            stnListModel.getFavStationInfo().observe(getViewLifecycleOwner(), info -> {
                this.favInfo = info;
                setCurrentStation(stnInfo);
            });
        });

        locationModel.getLocationException().observe(getViewLifecycleOwner(), msg -> {
            Toast.makeText(getContext(), msg, Toast.LENGTH_LONG).show();
            binding.pbSearchStation.setVisibility(View.GONE);
            binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
        });

        fragmentModel.getCustomDateAndTime().observe(getViewLifecycleOwner(), calendar -> {
            this.calendar = calendar;
            binding.tvGasDatetime.setText(sdf.format(calendar.getTimeInMillis()));
        });

        fragmentModel.getFavoriteGasEntity().observe(getViewLifecycleOwner(), entity -> {
            binding.etStationName.setText(entity.stationName);
            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
            stnId = entity.stationId;
            isFavoriteGas = true;

            stnFavTask = ThreadManager.startFavTask(stnId, stnListModel);
            stnListModel.getFavStationInfo().observe(getViewLifecycleOwner(), data -> {
                String fuelCode = mSettings.getString(Constants.FUEL, "B027");
                List<StationFavRunnable.OilPrice> priceList = data.oilPriceList;
                for(StationFavRunnable.OilPrice price : priceList) {
                    if(fuelCode.matches(price.getOilCode())) {
                        binding.etLiterPrice.setText(this.literPrice = df.format(price.getPrice()));
                        break;
                    }
                }

                if(isFavoriteGas) updateFavroiteProvider(data);
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        fragmentModel.getCurrentFragment().setValue(Constants.GAS);
        if(!isGeofenceIntent) binding.tvGasDatetime.setText(sdf.format(System.currentTimeMillis()));
    }

    @Override
    public void onPause() {
        super.onPause();
        fragmentModel.getCurrentFragment().removeObservers(this);
        if(locationTask != null) locationTask = null;
        if(stnFavTask != null) stnFavTask = null;
        if(stnListTask != null) stnListTask = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onClick(View v) {
        if(v instanceof EditText) v.setFocusable(false);
        String title = null;
        String type = null;

        if(v == binding.tvGasMileage) {
            title = getString(R.string.stat_dlg_mileage);
            type = "distance";
        } else if (v == binding.tvGasPayment) {
            title = getString(R.string.stat_spinner_gas);
            type = "payment";
        } else if (v == binding.tvCarwash) {
            title = getString(R.string.main_feed_pager_wash);
            type = "payment";
        } else if (v == binding.tvExtraPayment) {
            title = getString(R.string.gas_label_expense_misc);
            type = "payment";
        }
        ((ExpenseActivity)requireActivity()).showNumberPad(this, fm, v, title, type);
    }

    private void initLocationTask() {
        locationTask = ThreadManager.fetchLocationTask(getActivity(), locationModel);

        binding.etStationName.getText().clear();
        binding.pbSearchStation.setVisibility(View.VISIBLE);
        binding.imgbtnGasSearch.setVisibility(View.GONE);
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);
        binding.btnGasFavorite.setVisibility(View.GONE);
    }

    private void initGeofenceIntentAction() {
        isFavoriteGas = true;
        binding.etStationName.setText(stnName);
        binding.etLiterPrice.setText(this.literPrice = df.format(geoPrice));
        binding.btnGasDatetime.setVisibility(View.GONE);
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
    }

    private void setCurrentStation(StationGasRunnable.GasStationItem info) {
        if(info != null) {
            this.stnInfo = info;
            stnName = info.stnName;
            stnId = info.stnId;
            binding.etStationName.setText(stnName);
            binding.etLiterPrice.setText(this.literPrice = String.valueOf(info.gasPrice));

            mRoom.favoriteModel().findFavStation(stnName, stnId, Constants.GAS).observe(
                    getViewLifecycleOwner(), stnName -> {
                        binding.btnGasFavorite.setVisibility(View.VISIBLE);
                        if (TextUtils.isEmpty(stnName)) {
                            isFavoriteGas = false;
                            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);
                        } else {
                            isFavoriteGas = true;
                            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
                        }
                    });
        }
    }

    private void setLiterPriceByFocus(boolean hasFocus) {
        if(hasFocus) binding.etLiterPrice.getText().clear();
        else {
            if(TextUtils.isEmpty(binding.etLiterPrice.getText())) {
                binding.etLiterPrice.setText(literPrice);
            }
        }
    }

    private void setGasFavorite() {
        if(isGeofenceIntent) {
            String msg = getString(R.string.msg_noti_favorite);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return;
        }

        if(TextUtils.isEmpty(stnName)) {
            ExpenseFavoriteDialog.newInstance(getString(R.string.exp_title_fav_gas), Constants.GAS)
                    .show(requireActivity().getSupportFragmentManager(), null);

            mRoom.favoriteModel().queryFavProviders(Constants.GAS).observe(
                    getViewLifecycleOwner(), favList -> {});

        } else if(isFavoriteGas) {
            String msg = getString(R.string.gas_snackbar_alert_remove_favorite);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setGestureInsetBottomIgnored(true).setActionTextColor(Color.WHITE)
                    .setAction(R.string.confirm, v -> removeFavGasStation())
                    .show();

        } else {
            int placeholder = mRoom.favoriteModel().countFavoriteNumber(Constants.GAS);
            if (placeholder > MAX_FAVORITE) {
                final String msg = getString(R.string.exp_snackbar_favorite_limit);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                        .setGestureInsetBottomIgnored(true).show();

            } else addFavGasStation(placeholder);
        }

    }

    private void removeFavGasStation() {
        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(stnName, stnId);
        mRoom.favoriteModel().deleteProvider(entity);
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);

        firestore.collection("gas_eval").document(stnId).get().addOnSuccessListener(doc -> {
            if(doc.exists()) doc.getReference().update("favorite_num", FieldValue.increment(-1));
        }).addOnFailureListener(Throwable::printStackTrace);

        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
        geofenceHelper.removeFavoriteGeofence(stnId);
        isFavoriteGas = false;
    }

    private void addFavGasStation(int placeholder) {
        FavProviderEntity entity = createGasFavoriteModel(placeholder);
        mRoom.favoriteModel().insertProvider(entity);

        isFavoriteGas = true;
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
        String msg = getString(R.string.gas_snackbar_favorite_added);
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                .setGestureInsetBottomIgnored(true)
                .show();

        boolean isGeofence = mSettings.getBoolean(Constants.GEOFENCE_SWITCH, false);
        if(isGeofence) {
            if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
            geofenceHelper.addFavoriteGeofence(entity);
        }

        firestore.collection("gas_eval").document(stnId).get().addOnSuccessListener(doc -> {
            if(doc.exists()) doc.getReference().update("favorite_num", FieldValue.increment(1));
            else {
                Map<String, Integer> favorite = new HashMap<>();
                favorite.put("favorite_num", 1);
                firestore.collection("gas_eval").document(stnId).set(favorite);
            }
        }).addOnFailureListener(Throwable::printStackTrace);
    }

    private FavProviderEntity createGasFavoriteModel(int placeHolder) {
        FavProviderEntity entity = new FavProviderEntity();
        entity.stationName = stnInfo.stnName;
        entity.category = category;
        entity.stationId = stnInfo.stnId;
        entity.company = stnInfo.stnCompany;
        entity.addrsNew = favInfo.addrsNew;
        entity.placeHolder = placeHolder;

        GeoPoint katecPoint = new GeoPoint(stnInfo.x, stnInfo.y);
        GeoPoint geoPoint = GeoTrans.convert(GeoTrans.KATEC, GeoTrans.GEO, katecPoint);
        entity.longitude = geoPoint.getX();
        entity.latitude = geoPoint.getY();

        Gson gson = new Gson();
        Type type = new TypeToken<List<StationFavRunnable.OilPrice>>(){}.getType();
        entity.oilPrices = gson.toJson(favInfo.oilPriceList, type);
        entity.prevPrices = entity.oilPrices;

        return entity;
    }

    public int saveGasData(String userId, int autoId) {
        if(!doEmptyCheck()) return -1;

        ExpenseBaseEntity baseEntity = new ExpenseBaseEntity();
        GasManagerEntity gasEntity = new GasManagerEntity();

        baseEntity.autoId = autoId;
        baseEntity.dateTime = calendar.getTimeInMillis();
        baseEntity.category = 0;
        baseEntity.mileage = Integer.parseInt(binding.tvGasMileage.getText().toString().replaceAll(",", ""));

        gasEntity.stnName = binding.etStationName.getText().toString();
        gasEntity.stnId = stnId;
        gasEntity.gasPayment = Integer.parseInt(binding.tvGasPayment.getText().toString().replaceAll(",", ""));
        gasEntity.gasAmount = Integer.parseInt(binding.tvGasAmount.getText().toString().replaceAll(",", ""));
        gasEntity.unitPrice = Integer.parseInt(binding.etLiterPrice.getText().toString().replaceAll(",", ""));
        gasEntity.washPayment = Integer.parseInt(binding.tvCarwash.getText().toString().replaceAll(",", ""));
        gasEntity.extraPayment = Integer.parseInt(binding.tvExtraPayment.getText().toString().replaceAll(",", ""));
        gasEntity.extraDetail = binding.tvExtraExpenseStmts.getText().toString();
        baseEntity.totalExpense = gasEntity.gasPayment + gasEntity.washPayment + gasEntity.extraPayment;

        long rowId = mRoom.gasManagerModel().insertBoth(baseEntity, gasEntity);
        if(rowId >= 0) {
            int mileage = Integer.parseInt(binding.tvGasMileage.getText().toString().replace(",", ""));
            if(mileage > totalMileage) mRoom.settingPreferenceModel().updateTotalMileage(autoId, mileage);

            uploadComment(userId);
            return baseEntity.totalExpense;

        } else return 0;

    }

    private void uploadComment(String userId) {
        WriteBatch gasBatch = firestore.batch();
        boolean isRating = binding.rbGasStation.getRating() > 0;
        boolean isComment = TextUtils.isEmpty(binding.tvGasComment.getText());
        if(!isRating && !isComment) return;

        if(isRating) {
            Map<String, Object> ratingData = new HashMap<>();
            ratingData.put("eval_num", FieldValue.increment(1));
            ratingData.put("eval_sum", FieldValue.increment(binding.rbGasStation.getRating()));

            DocumentReference ratingRef = firestore.collection("gas_eval").document(stnId);
            gasBatch.set(ratingRef, ratingData, SetOptions.merge());
        }

        if(!isComment) {
            Map<String, Object> commentData = new HashMap<>();
            commentData.put("timestamp", FieldValue.serverTimestamp());
            commentData.put("userId", userId);
            commentData.put("name", userName);
            commentData.put("comments", binding.tvGasComment.getText().toString());
            commentData.put("rating", binding.rbGasStation.getRating());

            DocumentReference docRef = firestore.collection("gas_eval").document(stnId);
            gasBatch.update(docRef, "comment_num", FieldValue.increment(1));

            DocumentReference commentRef = docRef.collection("comments").document(userId);
            gasBatch.set(commentRef, commentData);
        }

        gasBatch.commit().addOnCompleteListener(task -> {});
    }

    private boolean doEmptyCheck() {
        if(TextUtils.isEmpty(binding.etStationName.getText())) {
            String msg = getResources().getString(R.string.toast_station_name);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
            return false;
        }

        if(TextUtils.isEmpty(binding.etLiterPrice.getText())) {
            String msg = getResources().getString(R.string.toast_unit_price);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
            binding.etLiterPrice.requestFocus();
            return false;
        }

        if(binding.tvGasPayment.getText().toString().equals("0")) {
            String msg = getResources().getString(R.string.toast_payment);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
            return false;
        }

        return true;
    }


    private void updateFavroiteProvider(StationFavRunnable.Info info) {
        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(info.stationName, info.stationId);
        if(entity == null) return;

        entity.prevPrices = entity.oilPrices;
        Gson gson = new Gson();
        Type type = new TypeToken<List<StationFavRunnable.OilPrice>>(){}.getType();
        entity.oilPrices = gson.toJson(info.oilPriceList, type);

        mRoom.favoriteModel().updateFavoriteProvider(entity);
    }

    private void createUserName() {
        String msg = getString(R.string.board_msg_username);
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG)
                .setActionTextColor(Color.WHITE)
                .setGestureInsetBottomIgnored(true)
                .setAction(R.string.board_msg_action_setting, v -> {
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

    private void checkLocationPermByVersion() {
        if(permUtil == null) permUtil = PermissionCheckUtil.getInstance();
        final String rationale = getString(R.string.perm_fine_location);
        final String[] permissions = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.setPermissionLauncher(singlePermLauncher, multiPermLauncher);
            permUtil.checkRuntimeMultiPerm(
                    getActivity(), permissions, rationale, this::initLocationTask
            );

        } else {
            permUtil.setPermissionLauncher(singlePermLauncher, null);
            permUtil.checkRuntimeSinglePerm(
                    getActivity(), permissions[0], rationale, this::initLocationTask
            );
        }
    }

    private void requestPermCallback(boolean isGranted) {
        if(isGranted) initLocationTask();
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {
        boolean isGranted = false;
        for(Boolean b : result.values()) isGranted = b;
        if(isGranted) initLocationTask();
    }

    public void calculateGasAmount() {
        if(TextUtils.isEmpty(binding.etLiterPrice.getText())) {
            Toast.makeText(getActivity(), R.string.toast_unit_price, Toast.LENGTH_SHORT).show();
        } else if(!TextUtils.isEmpty(binding.etLiterPrice.getText()) &&
                !TextUtils.isEmpty(binding.tvGasPayment.getText())) {
            try {
                final String unitPrice = binding.etLiterPrice.getText().toString();
                final String payment = binding.tvGasPayment.getText().toString();
                int price = Objects.requireNonNull(df.parse(unitPrice)).intValue();
                int paid = Objects.requireNonNull(df.parse(payment)).intValue();
                String gasAmount = String.valueOf(paid / price);
                binding.tvGasAmount.setText(gasAmount);
            } catch(ParseException | NullPointerException e) {
                StackTraceElement[] elements = e.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                }
            }
        }
    }
}
