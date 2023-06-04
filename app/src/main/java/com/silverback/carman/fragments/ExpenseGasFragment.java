package com.silverback.carman.fragments;


import static com.silverback.carman.SettingActivity.PREF_GEOFENCE_NOTI;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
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

    //private static final int REQUEST_PERM_BACKGROUND_LOCATION = 1000;
    private FragmentManager fm;
    private FragmentGasManagerBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private DocumentReference docref;

    private StationGasRunnable.Item stnInfo;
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

    // Fields
    private Location mPrevLocation;
    private TextView targetView; //reference to a clicked view which is used in ViewModel
    private String stnName, stnId;// stnCode, stnAddrs;
    private String userName;
    private String geoStnName, geoStnId;
    private long geoTime;
    private int geoPrice;
    private boolean isGeofenceIntent, isFavoriteGas;
    private int category;
    private int autoId;
    private int totalMileage;

    // Constructor
    public ExpenseGasFragment() {
        // Required empty public constructor
    }

    // Getting preference values from SettingActivity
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
        log.i("autoId in GasFragment: %s", autoId);

        // The parent activity gets started by tabbing the Geofence notification w/ the pendingintent
        // that contains the station id, name, geofencing time, and category. The data will fill out
        // the gas or service form acoording to the transferred category.
        final String action = requireActivity().getIntent().getAction();
        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            log.i("geofencing initiated");
            isGeofenceIntent = true;
            geoStnName = requireActivity().getIntent().getStringExtra(Constants.GEO_NAME);
            geoStnId = requireActivity().getIntent().getStringExtra(Constants.GEO_ID);
            geoTime = requireActivity().getIntent().getLongExtra(Constants.GEO_TIME, -1);
            geoPrice = requireActivity().getIntent().getIntExtra(Constants.GEO_OILPRICE, 0);
            category = requireActivity().getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);

        } else isGeofenceIntent = false;

        // Instantiate objects
        firestore = FirebaseFirestore.getInstance();
        mRoom = CarmanDatabase.getDatabaseInstance(requireContext());
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        fm = getParentFragmentManager();

        calendar = Calendar.getInstance(Locale.getDefault());
        //df = ((BaseActivity)requireActivity()).getDecimalFormat();
        df = (DecimalFormat) NumberFormat.getInstance();
        df.applyPattern("#,###");
        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        stnListModel = new ViewModelProvider(requireActivity()).get(StationViewModel.class);
        locationModel = new ViewModelProvider(requireActivity()).get(LocationViewModel.class);

        // Initialize fields
        userName = mSettings.getString(Constants.USER_NAME, null);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentGasManagerBinding.inflate(inflater, container, false);
        // Check if it's possible to change the soft input mode on the fragment basis. Seems not work.
        requireActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);

        // In case the activity and this fragment get started by tabbing the geofence notification,
        // the pendingintent passes the name, id, time.
        if(isGeofenceIntent && category == Constants.GAS) getGeofenceIntentAction();

        long visitTime = (isGeofenceIntent)? geoTime : System.currentTimeMillis();
        binding.tvGasDatetime.setText(sdf.format(visitTime));

        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);
        totalMileage = mRoom.settingPreferenceModel().getTotalMileage(autoId);
        binding.tvGasMileage.setText(df.format(totalMileage));
        //binding.tvGasPayment.setText(mSettings.getString(Constants.PAYMENT, "0"));

        // Attach the event listener
        binding.btnGasFavorite.setOnClickListener(imgbtn -> setGasFavorite());
        binding.etGasUnitPrice.addTextChangedListener(new NumberTextWatcher(binding.etGasUnitPrice));
        binding.btnResetRatingbar.setOnClickListener(view -> binding.rbGasStation.setRating(0f));
        binding.imgbtnGasSearch.setOnClickListener(view -> checkLocationPermByVersion());

        binding.tvGasMileage.setOnClickListener(this);
        binding.tvGasPayment.setOnClickListener(this);
        binding.tvCarwash.setOnClickListener(this);
        binding.tvExtraPayment.setOnClickListener(this);
        // Set the click event which pops up the NumberPad dialog.
        /*
        FragmentManager fm = getParentFragmentManager();
        binding.tvGasMileage.setOnClickListener(v -> {
            binding.tvGasMileage.setFocusable(false);
            ((ExpenseActivity)requireActivity()).showNumberPad
                    (fm, binding.tvGasMileage, getString(R.string.stat_dlg_mileage), "distance");
        });
        binding.tvGasMileage.setOnClickListener(v -> ((ExpenseActivity)requireActivity()).
                showNumberPad(fm, binding.tvGasMileage, getString(R.string.stat_dlg_mileage), "distance"));
        binding.tvGasPayment.setOnClickListener(v -> ((ExpenseActivity)requireActivity()).
                showNumberPad(fm, binding.tvGasPayment, getString(R.string.stat_spinner_gas), "payment"));
        binding.tvCarwash.setOnClickListener(v -> ((ExpenseActivity)requireActivity()).
                showNumberPad(fm, binding.tvCarwash, getString(R.string.main_feed_pager_wash), "payment"));
        binding.tvExtraPayment.setOnClickListener(v -> ((ExpenseActivity)requireActivity()).
                showNumberPad(fm, binding.tvExtraPayment, getString(R.string.gas_label_expense_misc), "payment"));
        */
        // Manager the comment and the rating bar which should be allowed to make as long as the
        // nick name(vehicle name) has been created.
        binding.rbGasStation.setOnRatingBarChangeListener((rb, rating, user) -> {
            if(TextUtils.isEmpty(userName) && rating > 0) {
                binding.rbGasStation.setRating(0f);
                createUserName();
            }
        });

        binding.etGasComment.setOnFocusChangeListener((view, b) -> {
            if(b && TextUtils.isEmpty(userName)) {
                createUserName();
                view.clearFocus();
            }
        });

        return binding.getRoot();
    }

    @Override
    //public void onActivityCreated(Bundle savedInstanceState) {
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        checkLocationPermByVersion();
        locationModel.getLocation().observe(getViewLifecycleOwner(), location -> {
            log.i("locaiton fetched");
            if(isGeofenceIntent) return;

            // mPrevLocation is used for preventing frequent request for location. Location requests
            // should be allowed out of the given distance.
            //if(mPrevLocation == null || location.distanceTo(mPrevLocation) > Constants.UPDATE_DISTANCE) {
                String[] defaultParams = ((ExpenseActivity)requireActivity()).getNearStationParams();
                //defaultParams[1] = Constants.MIN_RADIUS;
                defaultParams[1] = String.valueOf(Constants.GEOFENCE_RADIUS);
                mPrevLocation = location;

                // Fetch the station within the radius.
                log.i("near station price fetching");
                stnListTask = ThreadManager.startGasStationTask(stnListModel, location, defaultParams);
                stnListModel.getCurrentStation().observe(getViewLifecycleOwner(), info -> {
                    // Check if any station is found within the geofence radius of the current location
                    if(info != null) this.stnInfo = info;
                    else {
                        binding.pbSearchStation.setVisibility(View.GONE);
                        binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
                        //binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);
                    }
                });

                // Exception handling when the retrofit2 failed becuase of a network problem.
                stnListModel.getGasExceptionMessage().observe(getViewLifecycleOwner(), msg -> {
                    log.e("retrofit failed: %s", msg);
                    binding.pbSearchStation.setVisibility(View.GONE);
                    binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
                    String err = getString(R.string.err_no_server);
                    Snackbar snackbar = Snackbar.make(binding.getRoot(), err, Snackbar.LENGTH_INDEFINITE);
                    snackbar.setAction(R.string.btn_confirm, v -> {});
                    snackbar.show();
                });

                stnListModel.getFavStationInfo().observe(getViewLifecycleOwner(), info -> {
                    this.favInfo = info;
                    setCurrentStation(stnInfo);
                });

            //} else {
                //binding.pbSearchStation.setVisibility(View.GONE);
                //binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
            //}
        });

        locationModel.getLocationException().observe(getViewLifecycleOwner(), msg -> {
            Toast.makeText(getContext(), msg, Toast.LENGTH_LONG).show();
            binding.pbSearchStation.setVisibility(View.GONE);
            binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
        });

        /*
        fragmentModel.getNumpadValue().observe(getViewLifecycleOwner(), data -> {
            targetView = binding.getRoot().findViewById(data.keyAt(0));
            if(targetView != null) {
                targetView.setText(df.format(data.valueAt(0)));
                calculateGasAmount();
            }
        });
        */

        fragmentModel.getCustomDateAndTime().observe(getViewLifecycleOwner(), calendar -> {
            this.calendar = calendar;
            binding.tvGasDatetime.setText(sdf.format(calendar.getTimeInMillis()));
        });

        // Under the condition that no currnet station is fetched because of not within GEOFENCE_RADIUS,
        // the user can have the favorite station list when clicking the favorite button.
        // In doing so, this fragment communicates w/ FavoriteListFragment to retrieve a favorite
        // station picked out of FavoriteListFragment using FragmentSharedModel. With the station id,
        // StationFavTask gets started to have the gas price.
        fragmentModel.getFavoriteGasEntity().observe(getViewLifecycleOwner(), entity -> {
            binding.etStationName.setText(entity.stationName);
            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
            stnId = entity.stationId;
            isFavoriteGas = true;

            stnFavTask = ThreadManager.startFavTask(stnId, stnListModel);
            stnListModel.getFavStationInfo().observe(getViewLifecycleOwner(), data -> {
                // Refactor required for the fuel based on the auto id.
                //String fuelCode = mRoom.settingPreferenceModel().queryFuelType(autoId);
                String fuelCode = mSettings.getString(Constants.FUEL, "B027");
                //assert fuelCode != null;

                List<StationFavRunnable.OilPrice> priceList = data.oilPriceList;
                for(StationFavRunnable.OilPrice price : priceList) {
                    if(fuelCode.matches(price.getOilCode())) {
                        binding.etGasUnitPrice.setText(df.format(price.getPrice()));
                        break;
                    }
                }

                if(isFavoriteGas) updateFavroiteProvider(data);
                binding.etGasUnitPrice.setCursorVisible(false);
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // To sync the fragment w/ the viewpager in the top frame.
        fragmentModel.getCurrentFragment().setValue(Constants.GAS);
        if(!isGeofenceIntent) {
            binding.tvGasDatetime.setText(sdf.format(System.currentTimeMillis()));
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // When clicking the save button, prevent the observer from invoking the method, which
        // occasionally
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


    /*
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return true;
    }
     */

    private void setCurrentStation(StationGasRunnable.Item info) {
        if(info != null) {
            this.stnInfo = info;
            stnName = info.stnName;
            stnId = info.stnId;
            binding.etStationName.setText(stnName);
            binding.etGasUnitPrice.setText(String.valueOf(info.gasPrice));
            binding.etGasUnitPrice.setCursorVisible(false);

            // Query to check if the fetched current station registered with the favorite list
            // in the room, by which the image button background is set.
            mRoom.favoriteModel().findFavStation(stnName, stnId, Constants.GAS).observe(
                    getViewLifecycleOwner(), stnName -> {
                        if (TextUtils.isEmpty(stnName)) {
                            isFavoriteGas = false;
                            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);
                        } else {
                            isFavoriteGas = true;
                            binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
                        }

                    binding.pbSearchStation.setVisibility(View.GONE);
                    binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
                });
        }
    }

    public void setGasFavorite() {
        if(isGeofenceIntent) return;

        if(TextUtils.isEmpty(stnName)) {
            FavoriteListFragment.newInstance(getString(R.string.exp_title_fav_gas), Constants.GAS)
                    .show(requireActivity().getSupportFragmentManager(), null);

            // TEST CODING TO CHECK IF THE PLACEHOLDER IS POSITIONED IN THE RIGET WAY
            mRoom.favoriteModel().queryFavProviders(Constants.GAS).observe(getViewLifecycleOwner(), favList -> {
                for(FavProviderEntity fav : favList) {
                    log.i("favorite gas provider: %s, %s", fav.stationName, fav.placeHolder);
                }
            });

        } else if(isFavoriteGas) {
            String msg = getString(R.string.gas_snackbar_alert_remove_favorite);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setActionTextColor(Color.WHITE)
                    .setAction(R.string.confirm, view -> removeFavStation())
                    .show();

        } else {
            int placeholder = mRoom.favoriteModel().countFavoriteNumber(Constants.GAS);
            if (placeholder > Constants.MAX_FAVORITE) {
                final String msg = getString(R.string.exp_snackbar_favorite_limit);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            } else addFavStation(placeholder);
        }

    }

    private void removeFavStation() {
        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(stnName, stnId);
        mRoom.favoriteModel().deleteProvider(entity);
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_off);

        // Dcrease the favorite_num field of Firestore
        firestore.collection("gas_eval").document(stnId).get().addOnSuccessListener(doc -> {
            if(doc.exists()) doc.getReference().update("favorite_num", FieldValue.increment(-1));
        }).addOnFailureListener(Throwable::printStackTrace);

        // Remove the favorite station from Geofence
        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
        geofenceHelper.removeFavoriteGeofence(stnId);
        isFavoriteGas = false;
    }

    private void addFavStation(int placeholder) {
        // Bug here to get an addrs from Fav
        FavProviderEntity entity = createGasFavoriteModel(placeholder);
        mRoom.favoriteModel().insertProvider(entity);

        isFavoriteGas = true;
        //binding.btnGasFavorite.setBackgroundResource(R.drawable.ic_favorite_on);
        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
        String msg = getString(R.string.gas_snackbar_favorite_added);
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();

        // AS far as Geofence is allowed(Background location permission granted), add the
        // current station to Geofence.
        boolean isGeofence = mSettings.getBoolean(PREF_GEOFENCE_NOTI, false);
        if(isGeofence) {
            if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
            geofenceHelper.addFavoriteGeofence(entity);
        } //else log.i("geofencing not allowed");

        // Add/update the field of favorite number of the gas_eval collection in Firestore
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

        // Translate the katec into the geo data.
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

    // Not only save the form data in the Room, but also upload the station rating and comment data
    // to Firestor. The local db and Firestore should be refactored to sync as long as the user gets
    // logged in.
    // @return value: total expense which is passed to MainActivity to show in the content feed.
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
        gasEntity.unitPrice = Integer.parseInt(binding.etGasUnitPrice.getText().toString().replaceAll(",", ""));
        gasEntity.washPayment = Integer.parseInt(binding.tvCarwash.getText().toString().replaceAll(",", ""));
        gasEntity.extraPayment = Integer.parseInt(binding.tvExtraPayment.getText().toString().replaceAll(",", ""));
        gasEntity.extraDetail = binding.etExtraExpense.getText().toString();
        baseEntity.totalExpense = gasEntity.gasPayment + gasEntity.washPayment + gasEntity.extraPayment;

        // Insert the data to the db.
        long rowId = mRoom.gasManagerModel().insertBoth(baseEntity, gasEntity);
        if(rowId >= 0) {
            //mSettings.edit().putString(PREF_ODOMETER, binding.tvGasMileage.getText().toString()).apply();
            int mileage = Integer.parseInt(binding.tvGasMileage.getText().toString().replace(",", ""));
            if(mileage > totalMileage) mRoom.settingPreferenceModel().updateTotalMileage(autoId, mileage);

            //fragmentModel.getTotalExpenseByCategory().postValue(baseEntity.totalExpense);
            uploadComment(userId);
            return baseEntity.totalExpense;

        } else return 0;

    }

    // Batch to upload the station rating and comment to Firestore.
    public void uploadComment(String userId) {
        WriteBatch gasBatch = firestore.batch();
        boolean isRating = binding.rbGasStation.getRating() > 0;
        boolean isComment = TextUtils.isEmpty(binding.etGasComment.getText());
        if(!isRating && !isComment) return;

        if(isRating) {
            Map<String, Object> ratingData = new HashMap<>();
            ratingData.put("eval_num", FieldValue.increment(1));
            ratingData.put("eval_sum", FieldValue.increment(binding.rbGasStation.getRating()));

            DocumentReference ratingRef = firestore.collection("gas_eval").document(stnId);
            gasBatch.set(ratingRef, ratingData, SetOptions.merge());
        }

        // Add rating or comments to the Firestore, if any.
        if(!isComment) {
            Map<String, Object> commentData = new HashMap<>();
            commentData.put("timestamp", FieldValue.serverTimestamp());
            commentData.put("userId", userId);
            commentData.put("name", userName);
            commentData.put("comments", binding.etGasComment.getText().toString());
            commentData.put("rating", binding.rbGasStation.getRating());

            DocumentReference commentRef = firestore.collection("gas_eval").document(stnId)
                    .collection("comments").document(userId);
            gasBatch.set(commentRef, commentData);
        }

        gasBatch.commit().addOnCompleteListener(task -> {
            if(task.isSuccessful()) log.i("Comments successfully uploaded");
            else log.e("Failed to save the form data");
        });
    }

    // Method to make an empty check. When successfully fetching the gas station and the price,
    // those 2 values automatically fill the views. In this case, only the payment value will be
    // checked.
    private boolean doEmptyCheck() {
        log.i("Empty Check");
        // Check if the gas station name is empty
        if(TextUtils.isEmpty(binding.etStationName.getText())) {
            String msg = getResources().getString(R.string.toast_station_name);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return false;
        }

        // Check if the gas unit price is empty
        if(TextUtils.isEmpty(binding.etGasUnitPrice.getText())) {
            String msg = getResources().getString(R.string.toast_unit_price);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            binding.etGasUnitPrice.requestFocus();
            return false;
        }

        // Check if the payment is empty.
        log.i("payment: %s", binding.tvGasPayment.getText());
        if(binding.tvGasPayment.getText().toString().equals("0")) {
            String msg = getResources().getString(R.string.toast_payment);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    // Calculate an gas amount loaded with a given payment and unit price.  Unless a unit price is
    // given, toast a message to ask for inputting the price.
    //@SuppressWarnings("ConstantConditions")
    public void calculateGasAmount() {
        if(TextUtils.isEmpty(binding.etGasUnitPrice.getText())) {
            Toast.makeText(getActivity(), R.string.toast_unit_price, Toast.LENGTH_SHORT).show();
        } else if(!TextUtils.isEmpty(binding.etGasUnitPrice.getText()) &&
                !TextUtils.isEmpty(binding.tvGasPayment.getText())) {
            try {
                // Convert Number to the primitive int type.
                final String unitPrice = binding.etGasUnitPrice.getText().toString();
                final String payment = binding.tvGasPayment.getText().toString();
                int price = Objects.requireNonNull(df.parse(unitPrice)).intValue();
                int paid = Objects.requireNonNull(df.parse(payment)).intValue();
                String gasAmount = String.valueOf(paid/price);
                binding.tvGasAmount.setText(gasAmount);
            } catch(ParseException | NullPointerException e) {
                e.printStackTrace();
            }
        }
    }

    // The parent activity is started by GeofenceIntent notification.
    private void getGeofenceIntentAction() {
        binding.etStationName.setText(geoStnName);
        binding.etGasUnitPrice.setText(df.format(geoPrice));
        stnId = geoStnId;
        isFavoriteGas = true;

        binding.btnGasFavorite.setImageResource(R.drawable.ic_favorite_on);
        binding.pbSearchStation.setVisibility(View.GONE);
        binding.btnGasDatetime.setVisibility(View.GONE);
        /*
        switch(category) {
            case Constants.GAS:
                binding.tvStationName.setText(geoStnName);
                binding.etGasUnitPrice.setText(df.format(geoPrice));
                stnId = geoStnId;
                isFavoriteGas = true;

                binding.btnGasFavorite.setBackgroundResource(R.drawable.btn_favorite_selected);
                binding.pbSearchStation.setVisibility(View.GONE);
                binding.btnGasDatetime.setVisibility(View.GONE);

                // Task to fetch the gas price of a station with the station ID.
                //favPriceTask = ThreadManager.startFavTask(stnId, stnListModel);
                break;
            case Constants.SVC:
                binding.pbSearchStation.setVisibility(View.GONE);
                binding.imgbtnGasSearch.setVisibility(View.VISIBLE);
                break;

            default: break;
        }

         */
    }

    private void updateFavroiteProvider(StationFavRunnable.Info info) {
        log.i("update fav station in GasManager");
        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(info.stationName, info.stationId);
        entity.prevPrices = entity.oilPrices;
        Gson gson = new Gson();
        Type type = new TypeToken<List<StationFavRunnable.OilPrice>>(){}.getType();
        entity.oilPrices = gson.toJson(info.oilPriceList, type);

        mRoom.favoriteModel().updateFavoriteProvider(entity);
    }

    private void createUserName() {
        Snackbar snackbar = Snackbar.make(
                binding.getRoot(), getString(R.string.board_msg_username), Snackbar.LENGTH_LONG);
        snackbar.setAction(R.string.board_msg_action_setting, v -> {
            Intent intent = new Intent(requireActivity(), SettingActivity.class);
            intent.putExtra("caller", Constants.REQUEST_EXPENSE_SETTING_USERNAME);
            activityResultLauncher.launch(intent);
        }).show();
    }

    private void getSettingResultBack(ActivityResult result) {
        log.i("getSettingResultBack: %s", result.getResultCode());
        if (result.getData() == null) return;
        if (result.getResultCode() == Constants.REQUEST_EXPENSE_SETTING_USERNAME) {
            userName = result.getData().getStringExtra("userName");
        }
    }

    // Invoked when the gas station find button initially clicks for granting the locaiton permission.
    private void checkLocationPermByVersion() {
        if(permUtil == null) permUtil = PermissionCheckUtil.getInstance();

        final String rationale = getString(R.string.perm_fine_location);
        final String[] permissions = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil.setPermissionLauncher(singlePermLauncher, multiPermLauncher);
            permUtil.checkRuntimeMultiPerm(requireActivity(), permissions, rationale, this::initLocation);

        } else {
            permUtil.setPermissionLauncher(singlePermLauncher, null);
            permUtil.checkRuntimeSinglePerm(requireActivity(), permissions[0], rationale, this::initLocation);
        }
    }

    private void requestPermCallback(boolean isGranted) {
        log.i("request permission callback: %s", isGranted);
        if(isGranted) initLocation();
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void requestPermCallback(Map<String, Boolean> result) {
        boolean isGranted = false;
        for(Boolean b : result.values()) isGranted = b;

        log.i("request Multi Permission callback: %s", isGranted);
        if(isGranted) initLocation();
    }

    private void initLocation() {
        locationTask = ThreadManager.fetchLocationTask(requireActivity(), locationModel);
        binding.pbSearchStation.setVisibility(View.VISIBLE);
        binding.imgbtnGasSearch.setVisibility(View.GONE);
    }



}
