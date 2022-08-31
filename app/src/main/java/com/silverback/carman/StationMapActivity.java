package com.silverback.carman;

import android.Manifest;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.appbar.AppBarLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.naver.maps.geometry.LatLng;
import com.naver.maps.geometry.Tm128;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.LocationTrackingMode;
import com.naver.maps.map.MapFragment;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.NaverMapOptions;
import com.naver.maps.map.OnMapReadyCallback;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.util.FusedLocationSource;
import com.silverback.carman.adapters.StationMapAdapter;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.coords.GeoTrans;
import com.silverback.carman.databinding.ActivityStationMapBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationGasRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class StationMapActivity extends BaseActivity implements OnMapReadyCallback {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapActivity.class);

    public enum STATION { GAS, SVC, EV, HYDRO }

    // Objects
    private ActivityStationMapBinding binding;
    //private StationGasRunnable.Item gasStationInfo;
    //private StationEvRunnable.Item evStationInfo;
    private FirebaseFirestore firestore;
    private Query queryComment;
    private DocumentSnapshot document;
    private FusedLocationSource fusedLocationSource;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private double lng, lat;
    private StationMapAdapter commentAdapter;
    private ActionBar actionBar;

    //@SuppressWarnings("ConstantConditions")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStationMapBinding.inflate(getLayoutInflater());
        View rootView = binding.getRoot();
        setContentView(rootView);
        // Intent data from MainActivity
        //stnId = getIntent().getStringExtra("gasStationId");
        // Set ToolBar as ActionBar and attach Home Button and title on it.
        setSupportActionBar(binding.tbMap);
        actionBar = getSupportActionBar();
        assert actionBar != null;
        actionBar.setDisplayHomeAsUpEnabled(true);

        // Instantiate Objects
        firestore = FirebaseFirestore.getInstance();
        fusedLocationSource = new FusedLocationSource(this, 100);//Naver api for getting the current position

        // Create RecyclerView for displayimg comments
        binding.recyclerComments.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerComments.setItemViewCacheSize(20);
        binding.recyclerComments.setDrawingCacheEnabled(true);

        // Call Naver map to MapFragment. Select alternatively either MapFragment or MapView.
        // When using MapView instead, the activity lifecycle should be considered.

        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            switch(category) {
                case 0: // GAS
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    StationGasRunnable.Item gasItem = getIntent().getParcelableExtra("gasInfo");
                    if(gasItem != null) {
                        showGasStationInfo(gasItem);
                    }

                    break;
                case 2: // EV
                    actionBar.setTitle(getString(R.string.map_title_ev));
                    Bundle evBundle = getIntent().getExtras();
                    if(evBundle != null) showEvStationInfo(evBundle);
                    break;

                case 3: // Hydro
                    actionBar.setTitle(getString(R.string.map_title_hydro));
                    Bundle hydroBundle = getIntent().getExtras();
                    if(hydroBundle != null) showHydroStationInfo(hydroBundle);
                    break;
            }

            createNaverMap();


        }

        // Retrieve the station data from Firestore.
        /*
        DocumentReference docRef = firestore.collection("gas_station").document(stnId);
        docRef.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                log.i("gas station map:%s", task.getResult());
                this.document = task.getResult();
                //if(document.exists()) dispStationInfo();
            }
        });
        */


        /*
        firestore.collection("gas_eval").document(stnId).collection("comments")
                .orderBy("timestamp", Query.Direction.DESCENDING).get()
                .addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        log.i("gas evaluation");
                        List<DocumentSnapshot> snapshotList = new ArrayList<>();
                        for(DocumentSnapshot document : task.getResult()) {
                            snapshotList.add(document);
                        }

                        commentAdapter = new StationMapAdapter(snapshotList);
                        binding.recyclerComments.setAdapter(commentAdapter);
                    }
                }).addOnFailureListener(e -> {});
        */




        // When the fab is clicked, connect to a navigation which is opted between Tmap and
        // KakaoNavi as an installed app is first applied.
        /*
        fabNavi.setOnClickListener(view ->
                naviHelper = new ConnectNaviHelper(StationMapActivity.this, stnName, longitude, latitude)
        );
        */

        //StationViewModel stnListModel = ViewModelProviders.of(this).get(StationViewModel.class);

        /*
         * Handling task results
         * To be notified when the task succeeds, attach on an OnSuccessListener
         * To be notified when the task fails, attach on an OnFailureListener
         * To handle success and failure in the same listener, attach an OnCompleteListener.
         */
        // Retrive the gas station data from Firestore with the station id.
        /*
        firestore.collection("gas_station").document(stnId).get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();
                if(snapshot != null && snapshot.exists()) {
                    // Translate the boolean values to Strings.

                    String carwash = (snapshot.getBoolean("carwash"))?
                            getString(R.string.map_value_ok):getString(R.string.map_value_not_ok);
                    String service = (snapshot.getBoolean("service"))?
                            getString(R.string.map_value_yes):getString(R.string.map_value_no);
                    String cvs = (snapshot.getBoolean("cvs"))?
                            getString(R.string.map_value_yes):getString(R.string.map_value_no);

                    // Set the String values to TextViews
                    stnName = snapshot.getString("stn_name");
                    binding.tvServiceItem.setText(snapshot.getString("stn_name"));
                    binding.tvAddress.setText(String.format("%s%15s", snapshot.getString("new_addrs"), snapshot.getString("phone")));
                    //binding.tvCarwashPayment.setText(String.format("%s%5s", getString(R.string.map_cardview_wash), carwash));
                    //binding.tvService.setText(String.format("%s%5s", getString(R.string.map_cardview_service), service));
                    //binding.tvCvs.setText(String.format("%s%5s", getString(R.string.map_cardview_cvs), cvs));

                    xCoord = snapshot.getDouble("katec_x");
                    yCoord = snapshot.getDouble("katec_y");

                    // Convert KATEC to longitude and latitude to locate the station in the Google map.
                    GeoPoint katec_pt = new GeoPoint(xCoord, yCoord);
                    GeoPoint in_pt = GeoTrans.convert(GeoTrans.KATEC, GeoTrans.GEO, katec_pt);
                    longitude = in_pt.getX();
                    latitude = in_pt.getY();


                    // Obtain the SupportMapFragment and get notified when the map is ready to be used.
                    SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                            .findFragmentById(R.id.google_map);

                    if(mapFragment != null) mapFragment.getMapAsync(this);

                }
            } else {
                log.e("Read the FireStore failed: %s", task.getException());
            }


        });
        */

        // Retrive comments on the gas station from "comments" collection which is contained in
        // a station document.

        /*
        // When the fab is clicked, connect to a navigation which is opted between Tmap and
        // KakaoNavi as an installed app is first applied.
        fabNavi.setOnClickListener(view ->
                naviHelper = new ConnectNaviHelper(StationMapActivity.this, stnName, longitude, latitude)
        );
         */

    }

    @Override
    public void onResume() {
        super.onResume();
        //String title = mSettings.getString(Constants.USER_NAME, null);
        //if(title != null) getSupportActionBar().setTitle(title);

        // When returning from the navigation, the navigation instance should be killed and garbage
        // collected.
        //if(naviHelper != null) naviHelper = null;
    }

    @Override
    public void onPause() {
        super.onPause();
        getSupportFragmentManager().beginTransaction().remove(mapFragment);
        naverMap = null;
        log.i("map fragment: %s", mapFragment);
    }

    @Override
    public void getPermissionResult(Boolean isPermitted) {}


    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == android.R.id.home) {
            //setResult(Activity.RESULT_CANCELED);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        this.naverMap = naverMap;
        naverMap.setLocationSource(fusedLocationSource);
        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        final String rationale = "permission required to access location";
        checkRuntimePermission(binding.getRoot(), perm, rationale, () -> {
            naverMap.setLocationTrackingMode(LocationTrackingMode.Follow);
            //double x = document.getDouble("katec_x");
            //double y = document.getDouble("katec_y");
            //double x = lng; //gasStationInfo.getX();
            //double y = lat; //gasStationInfo.getY();
            if(lng != -1 || lat != -1)  displayMap(lng, lat);
        });


    }

    private void createNaverMap() {
        mapFragment = (MapFragment)getSupportFragmentManager().findFragmentById(R.id.frame_map);
        if(mapFragment == null) {
            NaverMapOptions options = new NaverMapOptions()
                    .mapType(NaverMap.MapType.Navi)
                    .locationButtonEnabled(true)
                    .scrollGesturesEnabled(true)
                    .zoomGesturesEnabled(true);

            mapFragment = MapFragment.newInstance(options);
            getSupportFragmentManager().beginTransaction().add(R.id.frame_map, mapFragment).commit();
        }

        mapFragment.getMapAsync(this);
    }

    private void displayMap(double x, double y) throws NullPointerException {
        Tm128 tm128 = new Tm128(x, y);
        LatLng coords = tm128.toLatLng();

        CameraUpdate cameraUpdate = CameraUpdate.scrollAndZoomTo(coords, 15);
        naverMap.moveCamera(cameraUpdate);

        Marker marker = new Marker();
        marker.setPosition(coords);
        marker.setWidth(60);
        marker.setHeight(90);
        marker.setMap(naverMap);
    }
    
    private void showGasStationInfo(StationGasRunnable.Item item) {
        binding.viewFlipperMap.setDisplayedChild(0);
        final String stnId = item.getStnId();
        this.lng = item.getX();
        this.lat = item.getY();
        queryComment = firestore.collection("gas_eval").document(stnId).collection("comments")
                .orderBy("timestamp", Query.Direction.DESCENDING);

        queryComment.get().addOnCompleteListener(querySnapshot -> {
            if(querySnapshot.isSuccessful()) {
                List<DocumentSnapshot> snapshotList = new ArrayList<>();
                for(DocumentSnapshot document : querySnapshot.getResult()) snapshotList.add(document);
                commentAdapter = new StationMapAdapter(item, snapshotList);
                binding.recyclerComments.setAdapter(commentAdapter);
            }
        });
    }

    private void showEvStationInfo(Bundle extras) {
        binding.viewFlipperMap.setDisplayedChild(1);
        // Disable the collapsingtoolbar scrolling
        /*
        AppBarLayout.LayoutParams params = (AppBarLayout.LayoutParams)binding.collapsingToolbar.getLayoutParams();
        params.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(params);
        */
        // Translate into the katec coordinates which Naver map requires.
        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));

        binding.inclEv.tvEvName.setText(extras.getString("name"));
        binding.inclEv.tvEvAddrs.setText(extras.getString("addrs"));
        binding.inclEv.tvEvBiz.setText(extras.getString("company"));

        String access = (extras.getBoolean("limitYn"))?
                extras.getString("limitDetail"): getString(R.string.map_value_no);
        binding.inclEv.tvAccessLimit.setText(access);

        String parking = (extras.getBoolean("parkingFree"))?
                getString(R.string.map_value_yes) : getString(R.string.map_value_no);
        binding.inclEv.tvParking.setText(parking);

        String charger = extras.getString("location");
        if(TextUtils.isEmpty(charger) || Objects.requireNonNull(charger).matches("null"))
            binding.inclEv.tvChgrLocation.setText(getString(R.string.map_ev_void));
        else binding.inclEv.tvChgrLocation.setText(charger);
    }

    private void showHydroStationInfo(Bundle extras) {
        binding.viewFlipperMap.setDisplayedChild(2);
        // Disable the collapsingtoolbar scrolling
        AppBarLayout.LayoutParams params = (AppBarLayout.LayoutParams)binding.collapsingToolbar.getLayoutParams();
        params.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(params);

        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));
    }

    // Translate into the katec coordinates which Naver map requires.
    private void convMapCoord(double x, double y) {
        GeoPoint in_pt = new GeoPoint(x, y);
        GeoPoint tm_pt = GeoTrans.convert(GeoTrans.GEO, GeoTrans.TM, in_pt);
        GeoPoint katec_pt = GeoTrans.convert(GeoTrans.TM, GeoTrans.KATEC, tm_pt);
        this.lng = (double) katec_pt.getX();
        this.lat = (double) katec_pt.getY();
    }
}
