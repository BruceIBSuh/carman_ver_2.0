package com.silverback.carman.fragments;


import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.BaseActivity;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.ExpenseSvcItemAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseEntity;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.database.ServiceManagerEntity;
import com.silverback.carman.database.ServicedItemEntity;
import com.silverback.carman.databinding.FragmentServiceManagerBinding;
import com.silverback.carman.dialogs.ExpenseFavoriteDialog;
import com.silverback.carman.dialogs.ServiceRegisterDialog;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ExpenseServiceFragment extends Fragment implements
        ExpenseSvcItemAdapter.OnParentFragmentListener {

    private FragmentServiceManagerBinding binding;
    private SharedPreferences mSettings;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private Calendar calendar;
    private ServiceRegisterDialog serviceRegisterDialog;
    private FragmentManager fm;
    private FragmentSharedModel fragmentModel;
    private LocationTask locationTask;
    private LocationViewModel locationModel;
    private FavoriteGeofenceHelper geofenceHelper;
    private ExpenseSvcItemAdapter mAdapter;
    private DecimalFormat df;
    private SimpleDateFormat sdf;
    private JSONArray jsonServiceArray;
    private FavProviderEntity svcEntity;
    private int itemPos;
    private int serviceTotal;
    private boolean isGeofenceIntent;
    private boolean isSvcFavorite;
    private String svcId;
    private String svcName;
    private long geoTime;
    private int category;
    private int autoId;
    private int totalMileage;
    private int GEOFENCE_RADIUS, MAX_FAVORITE;

    @Keep
    public ExpenseServiceFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        firestore = FirebaseFirestore.getInstance();
        calendar = Calendar.getInstance(Locale.getDefault());
        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        df = BaseActivity.getDecimalFormatInstance();
        fm = getParentFragmentManager();

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        locationModel = new ViewModelProvider(requireActivity()).get(LocationViewModel.class);

        this.autoId = requireArguments().getInt("autoId");
        this.totalMileage = requireArguments().getInt("totalMileage");
        final String action = requireActivity().getIntent().getAction();

        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            isGeofenceIntent = true;
            svcName = requireActivity().getIntent().getStringExtra(Constants.GEO_NAME);
            svcId = requireActivity().getIntent().getStringExtra(Constants.GEO_ID);
            geoTime = requireActivity().getIntent().getLongExtra(Constants.GEO_TIME, -1);
            category = requireActivity().getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);
        } else isGeofenceIntent = false;

        GEOFENCE_RADIUS = (int) FirebaseRemoteConfig.getInstance().getLong("geofence_radius");
        MAX_FAVORITE = (int) FirebaseRemoteConfig.getInstance().getLong("max_fav_stations");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentServiceManagerBinding.inflate(inflater);
        if(isGeofenceIntent && category == Constants.SVC) initSvcGeofenceAction();
        else {
            locationTask = ThreadManager.fetchLocationTask(requireActivity(), locationModel);
            binding.pbSearchStation.setVisibility(View.VISIBLE);
        }

        long visitTime = (isGeofenceIntent)? geoTime : System.currentTimeMillis();
        binding.tvServiceDate.setText(sdf.format(visitTime));

        String period = mSettings.getString(Constants.SERVICE_PERIOD, getString(R.string.pref_svc_period_mileage));
        int option = (Objects.equals(period, getString(R.string.pref_svc_period_mileage)))? 0 : 1;

        binding.tvServiceDate.setText(sdf.format(visitTime));
        binding.tvSvcPayment.setText("0");

        totalMileage = mRoom.settingPreferenceModel().getTotalMileage(autoId);
        binding.tvSvcMileage.setText(df.format(totalMileage));

        binding.radioMileage.setChecked(option == 0);
        binding.radioMonth.setChecked(option == 1);

        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        try {jsonServiceArray = new JSONArray(jsonServiceItems);}
        catch (JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        binding.recyclerServiceItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerServiceItems.setHasFixedSize(true);
        int divColor = ContextCompat.getColor(requireContext(), R.color.bgDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_EXPENSE, 0, divColor);
        binding.recyclerServiceItems.addItemDecoration(divider);
        mAdapter = new ExpenseSvcItemAdapter(requireContext(), jsonServiceArray, option, this);
        binding.recyclerServiceItems.setAdapter(mAdapter);
        getLatestServiceData();

        binding.btnRegisterService.setOnClickListener(v -> registerFavService());
        binding.radioGroupPeriod.setOnCheckedChangeListener(this::switchServiceSpanType);
        binding.btnSvcFavorite.setOnClickListener(v -> setServiceFavorite());
        binding.tvSvcMileage.setOnClickListener(v -> ((ExpenseActivity)requireActivity())
                .showNumberPad(this, fm, binding.tvSvcMileage, getString(R.string.stat_dlg_mileage), "distance")
        );

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.tvServiceDate.setText(sdf.format(System.currentTimeMillis()));
        fragmentModel.getCurrentFragment().setValue(Constants.SVC);
    }

    @Override
    public void onPause() {
        super.onPause();
        fragmentModel.getCurrentFragment().removeObservers(this);
        if(serviceRegisterDialog != null) serviceRegisterDialog = null;
        if(locationTask != null) locationTask = null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if(isGeofenceIntent) return;

        locationModel.getLocation().observe(getViewLifecycleOwner(), currentLocation -> {
            binding.pbSearchStation.setVisibility(View.GONE);
            binding.btnRegisterService.setVisibility(View.VISIBLE);
            if(currentLocation != null) setCurrentStation(currentLocation);
        });

        fragmentModel.getCustomDateAndTime().observe(getViewLifecycleOwner(), calendar -> {
            this.calendar = calendar;
            binding.tvServiceDate.setText(sdf.format(calendar.getTimeInMillis()));
        });

        fragmentModel.getFavoriteSvcEntity().observe(getViewLifecycleOwner(), entity -> {
            this.svcName = entity.stationName;
            this.svcId = entity.stationId;

            isSvcFavorite = true;
            binding.etServiceProvider.setText(svcName);
            binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
        });

        fragmentModel.getRegisteredSvcEntity().observe(getViewLifecycleOwner(), data -> {
            this.svcEntity = data;
            this.svcEntity.category = Constants.SVC;
            this.svcId = data.stationId;
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }



    @Override
    public void addItemCost(String itemName, View v) {
        ((ExpenseActivity)requireActivity()).showNumberPad(this, fm, v, itemName, "payment");
    }

    @Override
    public void subtractCost(int value) {
        serviceTotal -= value;
        binding.tvSvcPayment.setText(df.format(serviceTotal));
    }

    @Override
    public int getCurrentMileage() {
        try {
            Number num = df.parse(binding.tvSvcMileage.getText().toString());
            if(num != null) return num.intValue();
        } catch(ParseException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }}

        return 0;
    }

    @Override
    public long getInitTime() {
        return mSettings.getLong("install_time", System.currentTimeMillis());
    }

    @Override
    public void setItemPosition(int position) {
        itemPos = position;
    }

    @Override
    public void setServiceItemMemo(String itemName, View view, int position) {
        int maxLength = (int)FirebaseRemoteConfig.getInstance().getLong("memo_length_misc");
        ((ExpenseActivity)requireActivity()).showMemoPad(getChildFragmentManager(), view, itemName, maxLength);

        getChildFragmentManager().setFragmentResultListener("memoPad", this, (req, res) ->
                mAdapter.notifyItemChanged(position, res.getString("memo"))
        );
    }

    private void initSvcGeofenceAction() {
        isSvcFavorite = true;
        binding.etServiceProvider.setText(svcName);
        binding.etServiceProvider.clearFocus();
        binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
        binding.btnResetDatetime.setVisibility(View.GONE);
        binding.btnRegisterService.setVisibility(View.GONE);
    }

    public void setTotalServicePayment(int payment) {
        mAdapter.notifyItemChanged(itemPos, payment);
        serviceTotal += payment;
        binding.tvSvcPayment.setText(df.format(serviceTotal));

    }

    private void getLatestServiceData()  {
        String name = null;
        for(int i = 0; i < jsonServiceArray.length(); i++) {
            final int position = i;

            try { name = jsonServiceArray.optJSONObject(i).getString("name");}
            catch(JSONException e) {
                StackTraceElement[] elements = e.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                }
            }

            mRoom.serviceManagerModel().loadServiceData(autoId, name).observe(getViewLifecycleOwner(), data -> {
                if(data != null) mAdapter.setLatestService(position, data);
            });
        }
    }

    private void setCurrentStation(Location currentLocation) {
        mRoom.favoriteModel().queryFavProviders(Constants.SVC).observe(getViewLifecycleOwner(), favList-> {
            for(FavProviderEntity entity : favList) {
                Location favLocation = new Location("favLocation");
                favLocation.setLatitude(entity.latitude);
                favLocation.setLongitude(entity.longitude);
                if(currentLocation.distanceTo(favLocation) < GEOFENCE_RADIUS) {
                    this.svcEntity = entity;
                    this.svcName = entity.stationName;
                    this.svcId = entity.stationId;
                    binding.etServiceProvider.setText(entity.stationName);
                    binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
                    isSvcFavorite = true;
                    break;
                }
            }
        });
    }

    private void switchServiceSpanType(RadioGroup group, int checkedId) {
        if(checkedId == R.id.radio_mileage) mAdapter.setSvcPeriodOption(0);
        else if(checkedId == R.id.radio_month) mAdapter.setSvcPeriodOption(1);
    }

    private void registerFavService() {
        svcName = binding.etServiceProvider.getText().toString();

        if(TextUtils.isEmpty(svcName)) {
            String msg = getString(R.string.svc_msg_empty_name);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setGestureInsetBottomIgnored(true)
                    .show();
            return;
        }

        if(isSvcFavorite) {
            String msg = getString(R.string.svc_msg_already_registered);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setGestureInsetBottomIgnored(true)
                    .show();
        } else {
            String district = mSettings.getString(Constants.DISTRICT, null);
            try {
                JSONArray jsonArray = new JSONArray(district);
                String distCode = (String)jsonArray.get(2);
                serviceRegisterDialog = ServiceRegisterDialog.newInstance(svcName, distCode);
                serviceRegisterDialog.show(getChildFragmentManager(), null);
            } catch(JSONException e) {
                StackTraceElement[] elements = e.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                }
            }
        }
    }

    public void setServiceFavorite() {
        if(isGeofenceIntent) {
            String msg =  getString(R.string.msg_noti_favorite);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setGestureInsetBottomIgnored(true).show();
            return;
        }

        if(TextUtils.isEmpty(binding.etServiceProvider.getText())) {
            ExpenseFavoriteDialog.newInstance(getString(R.string.exp_title_fav_svc), Constants.SVC)
                    .show(requireActivity().getSupportFragmentManager(), null);

        } else if(isSvcFavorite) {
            String msg = getString(R.string.svc_snackbar_alert_remove_favorite);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT)
                    .setGestureInsetBottomIgnored(true)
                    .setActionTextColor(requireContext().getColor(android.R.color.white))
                    .setAction(R.string.confirm, v -> removeFavSvcStation())
                    .show();

        } else {
            if (TextUtils.isEmpty(svcId)) {
                binding.etServiceProvider.clearFocus();
                String msg = getString(R.string.svc_msg_registration);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
            } else {
                int placeholder = mRoom.favoriteModel().countFavoriteNumber(Constants.SVC);
                if (placeholder > MAX_FAVORITE) {
                    final String msg = getString(R.string.exp_snackbar_favorite_limit);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
                } else addFavSvcStation(placeholder);

            }
        }
    }

    private void removeFavSvcStation() {
        final String name = svcEntity.stationName;
        final String id = svcEntity.stationId;

        FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(name, id);
        mRoom.favoriteModel().deleteProvider(entity);

        firestore.collection("svc_eval").document(id).get().addOnSuccessListener(doc -> {
            if(doc.exists()) {
                doc.getReference().update("favorite_num", FieldValue.increment(-1));
            }
        }).addOnFailureListener(Throwable::printStackTrace);

        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
        geofenceHelper.removeFavoriteGeofence(svcId);

        binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_off);
        isSvcFavorite = false;
    }

    private void addFavSvcStation(int placeholder) {
        svcEntity.placeHolder = placeholder;
        mRoom.favoriteModel().insertProvider(svcEntity);

        isSvcFavorite = true;
        binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);

        String msg = getString(R.string.svc_msg_add_favorite);
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();

        boolean isGeofence = mSettings.getBoolean(Constants.GEOFENCE_SWITCH, false);
        if(isGeofence) {
            if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
            geofenceHelper.addFavoriteGeofence(svcEntity);
        }

        final String svcId = svcEntity.stationId;
        firestore.collection("svc_eval").document(svcId).get().addOnSuccessListener(doc -> {
            if(doc.exists()) {
                doc.getReference().update("favorite_num", FieldValue.increment(1));
            } else {
                Map<String, Integer> favorite = new HashMap<>();
                favorite.put("favorite_num", 1);
                firestore.collection("svc_eval").document(svcId).set(favorite);
            }
        }).addOnFailureListener(Throwable::printStackTrace);
    }

    public int saveServiceData(int autoId) {
        if(!doEmptyCheck()) return 0;

        ExpenseBaseEntity baseEntity = new ExpenseBaseEntity();
        ServiceManagerEntity serviceEntity = new ServiceManagerEntity();
        ServicedItemEntity checkedItem;
        List<ServicedItemEntity> itemEntityList = new ArrayList<>();

        baseEntity.autoId = autoId;
        baseEntity.dateTime = calendar.getTimeInMillis();
        baseEntity.mileage = Integer.parseInt(binding.tvSvcMileage.getText().toString().replaceAll(",", ""));
        baseEntity.category = Constants.SVC;
        baseEntity.totalExpense = serviceTotal;
        serviceEntity.serviceCenter = binding.etServiceProvider.getText().toString();
        serviceEntity.serviceAddrs = (svcEntity != null) ? svcEntity.addrsNew : null;

        for(int i = 0; i < mAdapter.arrCheckedState.length; i++) {
            if(mAdapter.arrCheckedState[i]) {
                checkedItem = new ServicedItemEntity();
                checkedItem.itemName = jsonServiceArray.optJSONObject(i).optString("name");
                checkedItem.itemPrice = mAdapter.arrItemCost[i];
                checkedItem.itemMemo = mAdapter.arrItemMemo[i];

                itemEntityList.add(checkedItem);
            }
        }

        long rowId = mRoom.serviceManagerModel().insertAll(baseEntity, serviceEntity, itemEntityList);
        if(rowId >= 0) {
            int mileage = Integer.parseInt(binding.tvSvcMileage.getText().toString().replace(",", ""));
            if(mileage > totalMileage) mRoom.settingPreferenceModel().updateTotalMileage(autoId, mileage);
            return baseEntity.totalExpense;
        } else return 0;
    }

    public boolean doEmptyCheck() {
        if(TextUtils.isEmpty(binding.etServiceProvider.getText())) {
            String msg = getString(R.string.svc_snackbar_stnname);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).setGestureInsetBottomIgnored(false).show();
            binding.etServiceProvider.requestFocus();
            return false;
        }

        if(TextUtils.isEmpty(binding.tvSvcMileage.getText())) {
            String msg = getString(R.string.svc_snackbar_mileage);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
            binding.tvSvcMileage.requestFocus();
            return false;
        }

        if(binding.tvSvcPayment.getText().toString().equals("0")) {
            String msg = getString(R.string.svc_snackbar_cost);
            Snackbar.make(binding.getRoot(),msg, Snackbar.LENGTH_SHORT).setGestureInsetBottomIgnored(true).show();
        }

        return true;
    }
}
