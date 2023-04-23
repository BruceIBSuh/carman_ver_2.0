package com.silverback.carman.fragments;


import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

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
import com.silverback.carman.BaseActivity;
import com.silverback.carman.ExpenseActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.ExpenseSvcItemAdapter;
import com.silverback.carman.dialogs.MemoPadDialog;
import com.silverback.carman.dialogs.ServiceRegisterDialog;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseEntity;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.database.ServiceManagerEntity;
import com.silverback.carman.database.ServicedItemEntity;
import com.silverback.carman.databinding.FragmentServiceManagerBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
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

public class ExpenseServiceFragment extends Fragment implements ExpenseSvcItemAdapter.OnParentFragmentListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseServiceFragment.class);

    private FragmentServiceManagerBinding binding;
    private SharedPreferences mSettings;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private Calendar calendar;

    private MemoPadDialog memoPad;
    private ServiceRegisterDialog serviceRegisterDialog;

    private FragmentManager fm;
    private FragmentSharedModel fragmentModel;
    private LocationViewModel locationModel;
    private FavoriteGeofenceHelper geofenceHelper;
    private ExpenseSvcItemAdapter mAdapter;
    private DecimalFormat df;
    private SimpleDateFormat sdf;
    private JSONArray jsonServiceArray;
    private Location svcLocation;
    private FavProviderEntity svcEntity;

    private int itemPos;
    private int serviceTotal;
    private boolean isGeofenceIntent; // check if this has been launched by Geofence.
    private boolean isSvcFavorite;
    //private String userName;
    private String svcId;
    private String svcName;
    private String geoSvcName;
    //private float svcRating;
    private long geoTime;
    private int category;
    private int autoId;
    private int totalMileage;
    //private Location mPrevLocation;


    public ExpenseServiceFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        firestore = FirebaseFirestore.getInstance();
        calendar = Calendar.getInstance(Locale.getDefault());
        sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        df = BaseActivity.getDecimalFormatInstance();
        memoPad = new MemoPadDialog();
        fm = getParentFragmentManager();

        // ViewModels
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        locationModel = new ViewModelProvider(requireActivity()).get(LocationViewModel.class);

        this.autoId = requireArguments().getInt("autoId");
        this.totalMileage = requireArguments().getInt("totalMileage");
        // Geofence notification initiates the activity
        String action = requireActivity().getIntent().getAction();
        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            isGeofenceIntent = true;
            geoSvcName = requireActivity().getIntent().getStringExtra(Constants.GEO_NAME);
            geoTime = requireActivity().getIntent().getLongExtra(Constants.GEO_TIME, -1);
            category = requireActivity().getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);
        }


    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentServiceManagerBinding.inflate(inflater);

        // Set the action and the visit time separately if the fragment is initiated by Geofence
        if(isGeofenceIntent && category == Constants.SVC) setSvcGeofenceAction();
        long visitTime = (isGeofenceIntent)? geoTime : System.currentTimeMillis();

        // Option for selecting the last service period based on mileage or lapse of the time.
        String period = mSettings.getString(Constants.SERVICE_PERIOD, getString(R.string.pref_svc_period_mileage));
        int option = (Objects.equals(period, getString(R.string.pref_svc_period_mileage)))? 0 : 1;

        binding.tvServiceDate.setText(sdf.format(visitTime));
        binding.tvSvcPayment.setText("0");
        //binding.tvSvcMileage.setText(mSettings.getString(PREF_ODOMETER, "0"));
        //totalMileage = mRoom.settingPreferenceModel().queryTotalMileage(autoId);
        binding.tvSvcMileage.setText(df.format(totalMileage));

        binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_off);
        binding.radioMileage.setChecked(option == 0);
        binding.radioMonth.setChecked(option == 1);

        // Service items which is saved in the settings as JSONArray type.
        String jsonServiceItems = mSettings.getString(Constants.SERVICE_ITEMS, null);
        try {jsonServiceArray = new JSONArray(jsonServiceItems);}
        catch (JSONException e) { e.printStackTrace();}

        binding.recyclerServiceItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerServiceItems.setHasFixedSize(true);
        //int divColor = requireContext().getColor(R.color.recyclerDivider);
        int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_EXPENSE, 0, divColor);
        binding.recyclerServiceItems.addItemDecoration(divider);

        // Create the recyclerview adapter w/ the initial data set.
        mAdapter = new ExpenseSvcItemAdapter(requireContext(), jsonServiceArray, option, this);

        // TUNING REQUIRED
        binding.recyclerServiceItems.setAdapter(mAdapter);
        getLatestServiceData();

        // Event handler
        binding.btnRegisterService.setOnClickListener(v -> registerFavService());
        binding.radioGroupPeriod.setOnCheckedChangeListener(this::switchServiceSpanType);
        binding.btnSvcFavorite.setOnClickListener(v -> setServiceFavorite());


        binding.tvSvcMileage.setOnClickListener(v -> ((ExpenseActivity)requireActivity())
                .showNumberPad(fm, binding.tvSvcMileage, getString(R.string.stat_dlg_mileage), "distance")
        );

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reset the time to the current time if a custom time has been set in ExpenseGasFragment
        binding.tvServiceDate.setText(sdf.format(System.currentTimeMillis()));

        // To sync the fragment w/ the viewpager in the top frame. MUST be declared here, not in
        // onViewCreated.
        fragmentModel.getCurrentFragment().setValue(ExpenseActivity.Category.SVC.ordinal());

    }

    @Override
    public void onPause() {
        super.onPause();
        // When clicking the save button, prevent the observer from invoking the method, which
        // occasionally
        if(serviceRegisterDialog != null) serviceRegisterDialog = null;
        fragmentModel.getCurrentFragment().removeObservers(this);
    }


    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        locationModel.getLocation().observe(getViewLifecycleOwner(), currentLocation -> {
            if(currentLocation != null) setCurrentStation(currentLocation);
        });

        // Share a value b/w fragments  w/ DatePickerDialogFragment
        fragmentModel.getCustomDateAndTime().observe(getViewLifecycleOwner(), calendar -> {
            this.calendar = calendar;
            binding.tvServiceDate.setText(sdf.format(calendar.getTimeInMillis()));
        });

        // Share a value b/w  fragments w/ NumberPadDialog
        fragmentModel.getNumpadValue().observe(getViewLifecycleOwner(), data -> {
            final int viewId = data.keyAt(0);
            final int value = data.valueAt(0);
            if(viewId == R.id.tv_item_cost) {
                mAdapter.notifyItemChanged(itemPos, data);
                serviceTotal += value;
                binding.tvSvcPayment.setText(df.format(serviceTotal));
            }

            /*
            if(viewId == R.id.tv_svc_mileage) binding.tvSvcMileage.setText(df.format(value));
            else if(viewId == R.id.tv_item_cost) {
                mAdapter.notifyItemChanged(itemPos, data);
                serviceTotal += data.valueAt(0);
                binding.tvSvcPayment.setText(df.format(serviceTotal));
            }
             */
        });

        // Share a value b/w fragments w/ MemoPadDialog
        /*
        fragmentModel.getMemoPadValue().observe(getViewLifecycleOwner(), data -> {
            mAdapter.notifyItemChanged(itemPos, data);
        });

         */

        // Get the favorite station data when selecing an favorite one in FavoriteListFragment.
        fragmentModel.getFavoriteSvcEntity().observe(getViewLifecycleOwner(), entity -> {
            svcName = entity.stationName;
            svcId = entity.stationId;

            binding.etServiceProvider.setText(svcName);
            binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
            isSvcFavorite = true;
        });

        // Get FavProviderEntity data from ServiceRegisterDialog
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


    // Implement ExpenseSvcItemAdapter.OnParentFragmentListener to pop up NumberPadFragmnet and
    // intput the amount of expense in each service item.
    @Override
    public void setItemPosition(int position) {
        itemPos = position;
    }

    @Override
    public void addItemCost(String itemName, View v) {
        ((ExpenseActivity)requireActivity()).showNumberPad(fm, v, itemName, "payment");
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
        } catch(ParseException e) { e.printStackTrace();}

        return 0;
    }

    // Implement the method of ExpenseSvcItemAdapter.OnParentFragmentListener to get the initial
    // time to have the service history unless a specific service time is provided.
    @Override
    public long getInitTime() {
        return mSettings.getLong("install_time", System.currentTimeMillis());
    }

    @Override
    public void setItemMemoTitle(String itemName, View view) {
        String memo = ((TextView)view).getText().toString();
        Bundle args = new Bundle();
        args.putString("title", itemName);
        args.putString("memo", memo);
        //args.putInt("viewId", view.getId());
        memoPad.setArguments(args);
        memoPad.show(getChildFragmentManager(), memoPad.getTag());
        getChildFragmentManager().setFragmentResultListener("requestMemo", this, (req, res) -> {
            mAdapter.notifyItemChanged(itemPos, res.getString("memo"));
        });
    }
    /*
    public void showServiceItemMemo(View itemView) {
        if(memoPad.isAdded()) return;
        Bundle args = new Bundle();
        String value = ((TextView)itemView).getText().toString();
        args.putInt("viewId", itemView.getId());
        args.putString("memo", value);
        memoPad.setArguments(args);
        memoPad.show(getSupportFragmentManager(), "memoPad");
    }

     */



    // Get the service item name saved in the settings, then query data w/ the name from the room,
    // passing it to the service item recyclerview adapter. Sync issue might occur.
    private void getLatestServiceData()  {
        String name = null;
        for(int i = 0; i < jsonServiceArray.length(); i++) {
            final int position = i;
            try { name = jsonServiceArray.optJSONObject(i).getString("name");}
            catch(JSONException e) { e.printStackTrace(); }

            mRoom.serviceManagerModel().loadServiceData(name).observe(getViewLifecycleOwner(), data -> {
                if(data != null) {
                    log.i("data item name : %s, %s, %s", position, data.dateTime, data.mileage);
                    mAdapter.setLatestService(position, data);
                    //mAdapter.notifyItemChanged(position, data);
                }
            });
        }
    }

    // Fetch the current location and query any favorite station within the geofence radius from
    // the room so as to fill in the data.
    private void setCurrentStation(Location currentLocation) {
        mRoom.favoriteModel().queryFavProviders(Constants.SVC).observe(getViewLifecycleOwner(), favList-> {
            for(FavProviderEntity entity : favList) {
                Location favLocation = new Location("favLocation");
                favLocation.setLatitude(entity.latitude);
                favLocation.setLongitude(entity.longitude);
                if(currentLocation.distanceTo(favLocation) < Constants.GEOFENCE_RADIUS) {
                    this.svcEntity = entity;
                    binding.etServiceProvider.setText(entity.stationName);
                    binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
                    isSvcFavorite = true;
                    break;
                }
            }
        });
    }

    // In case the fragment is initiated by the geofence action.
    private void setSvcGeofenceAction() {
        binding.etServiceProvider.setText(geoSvcName);
        binding.etServiceProvider.clearFocus();
        isSvcFavorite = true;

        binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);
        binding.btnResetDatetime.setVisibility(View.GONE);
    }

    // Implement RadioGroup.setOnCheckedChangeListener to opt b/w mildage and date.
    private void switchServiceSpanType(RadioGroup group, int checkedId) {
        if(checkedId == R.id.radio_mileage) mAdapter.setSvcPeriodOption(0);
        else if(checkedId == R.id.radio_month) mAdapter.setSvcPeriodOption(1);
    }

    // Pop up the register dialog fragment to have the station data unless it is a favorite one.
    private void registerFavService() {
        svcName = binding.etServiceProvider.getText().toString();
        if(TextUtils.isEmpty(svcName)) {
            Snackbar.make(binding.getRoot(), R.string.svc_msg_empty_name, Snackbar.LENGTH_SHORT).show();
            return;
        }

        if(isSvcFavorite) {
            String msg = getString(R.string.svc_msg_already_registered);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
        } else {
            String district = mSettings.getString(Constants.DISTRICT, null);
            try {
                JSONArray jsonArray = new JSONArray(district);
                String distCode = (String)jsonArray.get(2);
                serviceRegisterDialog = ServiceRegisterDialog.newInstance(svcName, distCode);
                serviceRegisterDialog.show(getChildFragmentManager(), null);

            } catch(JSONException e) { e.printStackTrace(); }
        }
    }

    // Register the service center with the favorite list and the geofence.
    public void setServiceFavorite() {
        if(isGeofenceIntent) return;
        // Retrieve a service center from the favorite list, the value of which is sent via
        // fragmentSharedModel.getFavoriteSvcEntity()
        if(TextUtils.isEmpty(binding.etServiceProvider.getText())) {
            FavoriteListFragment.newInstance(getString(R.string.exp_title_fav_svc), Constants.SVC)
                    .show(requireActivity().getSupportFragmentManager(), null);

        } else if(isSvcFavorite) {
            String msg = getString(R.string.svc_snackbar_alert_remove_favorite);
            Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT);
            snackbar.setAction(R.string.confirm, view -> {
                final String name = svcEntity.stationName;
                final String id = svcEntity.stationId;

                // Delete the favorite entity from the room
                FavProviderEntity entity = mRoom.favoriteModel().findFavoriteProvider(name, id);
                mRoom.favoriteModel().deleteProvider(entity);

                // Decrease the favorite number from Firestore
                firestore.collection("svc_eval").document(svcId).get().addOnSuccessListener(doc -> {
                    if(doc.exists()) {
                        doc.getReference().update("favorite_num", FieldValue.increment(-1));
                    }
                }).addOnFailureListener(Throwable::printStackTrace);

                // Remove the favorite from Geofence.
                if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
                geofenceHelper.removeFavoriteGeofence(svcId);

                binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_off);
                isSvcFavorite = false;

            }).show();

        // Add the service center with the favorite list and geofence as far as it has been
        // already registered in ServiceRegisterDialog.
        } else {
            if (TextUtils.isEmpty(svcId)) {
                binding.etServiceProvider.clearFocus();
                String msg = getString(R.string.svc_msg_registration);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();

            } else {
                // Check if the total number of the service favorites are out of the max limit.
                // placeholder starts from 0.
                int placeholder = mRoom.favoriteModel().countFavoriteNumber(Constants.SVC);
                if (placeholder > Constants.MAX_FAVORITE) {
                    final String msg = getString(R.string.exp_snackbar_favorite_limit);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                } else {
                    // Insert the registered service center into Room
                    svcEntity.placeHolder = placeholder;
                    mRoom.favoriteModel().insertProvider(svcEntity);

                    isSvcFavorite = true;
                    binding.btnSvcFavorite.setImageResource(R.drawable.ic_favorite_on);

                    String msg = getString(R.string.svc_msg_add_favorite);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();

                    // Register with Geofence if Geofence has been granted(background location)
                    boolean isGeofence = mSettings.getBoolean(SettingActivity.PREF_GEOFENCE_NOTI, false);
                    if(isGeofence) {
                        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
                        geofenceHelper.addFavoriteGeofence(svcEntity);
                    } else log.i("geofencing not allowed");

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
            }
        }

    }

    public int saveServiceData(int autoId) {
        if(!doEmptyCheck()) return 0;

        ExpenseBaseEntity baseEntity = new ExpenseBaseEntity();
        ServiceManagerEntity serviceEntity = new ServiceManagerEntity();
        ServicedItemEntity checkedItem;
        List<ServicedItemEntity> itemEntityList = new ArrayList<>();

        baseEntity.autoId = autoId;
        baseEntity.dateTime = calendar.getTimeInMillis();
        baseEntity.mileage = Integer.parseInt(binding.tvSvcMileage.getText().toString().replaceAll(",", ""));;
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

        // Insert data into both ExpenseBaseEntity and ServiceManagerEntity at the same time
        // using @Transaction in ServiceManagerDao.
        long rowId = mRoom.serviceManagerModel().insertAll(baseEntity, serviceEntity, itemEntityList);
        if(rowId >= 0) {
            // Update the odometer mileage as long as a new mileage is larger than the previous one
            // to prevent the mileage update when inputting the past data w/ the past mileage
            int mileage = Integer.parseInt(binding.tvSvcMileage.getText().toString().replace(",", ""));
            if(mileage > totalMileage) mRoom.settingPreferenceModel().updateTotalMileage(autoId, mileage);
            /*
            String odometer = Objects.requireNonNull(mSettings.getString(PREF_ODOMETER, null)).replace(",", "");
            if(baseEntity.mileage > Integer.parseInt(odometer)) {
                mSettings.edit().putString(PREF_ODOMETER, binding.tvSvcMileage.getText().toString()).apply();
            }
             */

            //fragmentModel.getTotalExpenseByCategory().setValue(serviceTotal);
            return baseEntity.totalExpense;

        } else return 0;
    }

    private boolean doEmptyCheck() {
        if(TextUtils.isEmpty(binding.etServiceProvider.getText())) {
            String msg = getString(R.string.svc_snackbar_stnname);
            //Toast.makeText(getActivity(), msg, Toast.LENGTH_SHORT).show();
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
            binding.etServiceProvider.requestFocus();
            return false;
        }

        if(TextUtils.isEmpty(binding.tvSvcMileage.getText())) {
            Snackbar.make(binding.getRoot(), R.string.svc_snackbar_mileage, Snackbar.LENGTH_SHORT).show();
            binding.tvSvcMileage.requestFocus();
            return false;
        }

        if(binding.tvSvcPayment.getText().toString().equals("0")) {
            Snackbar.make(binding.getRoot(), R.string.svc_snackbar_cost, Snackbar.LENGTH_SHORT).show();

        }

        return true;
    }



}
