package com.silverback.carman;


import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.annotation.UiThread;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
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
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.MultiTypePostingItem;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.utils.RecyclerDividerUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class StationMapActivity extends BaseActivity implements OnMapReadyCallback {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapActivity.class);

    public enum STATION { GAS, SVC, EV, HYDRO }
    public enum ItemType { STATION_INFO, COMMENT, AD }

    // Objects
    private PermissionCheckUtil permUtil;
    private ActivityStationMapBinding binding;
    private FirebaseFirestore firestore;
    private FusedLocationSource fusedLocationSource;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private StationMapAdapter commentAdapter;
    private AppBarLayout.LayoutParams params;
    private int mapScale;
    private double lng, lat;
    private List<MultiTypeCommentItem> multiTypeCommentItemList;

    public static class MultiTypeCommentItem {
        private StationGasRunnable.Item stnInfo;
        private DocumentSnapshot snapshot;
        private int viewType;

        public MultiTypeCommentItem(StationGasRunnable.Item stnInfo, int viewType) {
            this.stnInfo = stnInfo;
            this.viewType = viewType;
        }

        public MultiTypeCommentItem(DocumentSnapshot snapshot, int viewType) {
            this.snapshot = snapshot;
            this.viewType = viewType;
        }

        public MultiTypeCommentItem(int viewType) {
            this.viewType = viewType;
        }

        public StationGasRunnable.Item getStationInfo() { return this.stnInfo; }
        public DocumentSnapshot getDocument() { return this.snapshot; }
        public int getViewType() { return this.viewType; }
        public int getViewId() { return this.hashCode(); }
    }

    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> permLaucher2 = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);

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
        ActionBar actionBar = getSupportActionBar();
        assert actionBar != null;
        actionBar.setDisplayHomeAsUpEnabled(true);
        params = (AppBarLayout.LayoutParams)binding.collapsingToolbar.getLayoutParams();

        // Instantiate Objects
        firestore = FirebaseFirestore.getInstance();
        fusedLocationSource = new FusedLocationSource(this, 100);//Naver api for getting the current position

        // TEST CODING FOR MULTI TYPE
        multiTypeCommentItemList = new ArrayList<>();

        // Recyclerview for displaying the station info as Header, ADs and station comments.
        LinearLayoutManager layout = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        final int divColor = getColor(R.color.recyclerDivider);
        RecyclerDividerUtil divider = new RecyclerDividerUtil(Constants.DIV_HEIGHT_MAP, 0, divColor);
        binding.recyclerComments.setHasFixedSize(false);
        binding.recyclerComments.setLayoutManager(layout);
        binding.recyclerComments.addItemDecoration(divider);
        binding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerComments.setItemViewCacheSize(20);
        binding.recyclerComments.setDrawingCacheEnabled(true);


        // Call Naver map to MapFragment. Select alternatively either MapFragment or MapView.
        // When using MapView instead, the activity lifecycle should be considered.
        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            STATION stn = STATION.values()[category];
            switch(stn) {
                case GAS:
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    StationGasRunnable.Item gasItem = getIntent().getParcelableExtra("gasInfo");
                    if(gasItem != null) showGasStationInfo(gasItem);
                    mapScale = 13;

                    break;
                case EV:
                    actionBar.setTitle(getString(R.string.map_title_ev));
                    Bundle evBundle = getIntent().getExtras();
                    if(evBundle != null) showEvStationInfo(evBundle);
                    mapScale = 14;
                    break;

                case HYDRO:
                    actionBar.setTitle(getString(R.string.map_title_hydro));
                    Bundle hydroBundle = getIntent().getExtras();
                    if(hydroBundle != null) showHydroStationInfo(hydroBundle);
                    mapScale = 10;
                    break;
            }

            createNaverMap();
        }

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil = new PermissionCheckUtil(permLauncher, permLaucher2);
        } else permUtil = new PermissionCheckUtil(permLauncher, null);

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
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @UiThread
    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        this.naverMap = naverMap;
        naverMap.setLayerGroupEnabled(NaverMap.LAYER_GROUP_TRAFFIC, false);
        naverMap.setLocationSource(fusedLocationSource);

        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        final String rationale = "permission required to access location";
        permUtil.checkRuntimePermission(binding.getRoot(), perm, rationale, () -> {
            naverMap.setLocationTrackingMode(LocationTrackingMode.Follow);
            if(lng != -1 || lat != -1)  displayMap(lng, lat);
        });
    }

    private void requestPermCallback(boolean result) {
        log.i("callback result: %s", result);
    }

    private void requestPermCallback(Map<String, Boolean> result) {
        log.i("callback result: %s", result);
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

        CameraUpdate cameraUpdate = CameraUpdate.scrollAndZoomTo(coords, mapScale);
        naverMap.moveCamera(cameraUpdate);

        Marker marker = new Marker();
        marker.setPosition(coords);
        marker.setWidth(60);
        marker.setHeight(90);
        marker.setMap(naverMap);
    }

    private void showGasStationInfo(StationGasRunnable.Item item) {
        binding.viewFlipperMap.setDisplayedChild(0);

        // TEST CODE FOR MULTI TYPE STATION INFO
        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentItemList.add(new MultiTypeCommentItem(item, stnInfoItemType));

        final String stnId = item.stnId;
        this.lng = item.x;
        this.lat = item.y;
        log.i("station id in the map:%s", stnId);
        Query queryComment = firestore.collection("gas_eval")
                .document(stnId).collection("comments")
                .orderBy("timestamp", Query.Direction.DESCENDING);

        queryComment.get().addOnCompleteListener(querySnapshot -> {
            if(querySnapshot.isSuccessful()) {
                List<DocumentSnapshot> snapshotList = new ArrayList<>();
                for(DocumentSnapshot document : querySnapshot.getResult()) {
                    snapshotList.add(document);

                    // TEST CODE FOR MULTI TYPE AD
                    log.i("ItemType: %s", ItemType.COMMENT.ordinal());
                    final int commentItemType = ItemType.COMMENT.ordinal();
                    multiTypeCommentItemList.add(new MultiTypeCommentItem(document, commentItemType));
                }

                // TEST CODE FOR MULTI TYPE
                int adpos = Math.round((float)multiTypeCommentItemList.size() / 2);
                final int adItemType = ItemType.AD.ordinal();
                multiTypeCommentItemList.add(adpos, new MultiTypeCommentItem(adItemType));

                log.i("MultitypeCommentIteList: %s", multiTypeCommentItemList.size());

                commentAdapter = new StationMapAdapter(item, snapshotList);
                binding.recyclerComments.setAdapter(commentAdapter);
            }
        });
    }

    private void showEvStationInfo(Bundle extras) {
        binding.viewFlipperMap.setDisplayedChild(1);
        // Disable the collapsingtoolbar scrolling
        params.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(params);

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
        params.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(params);

        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));

        binding.inclHydro.tvHydroName.setText(extras.getString("name"));
        binding.inclHydro.tvHydroAddrs.setText(extras.getString("addrs"));
        binding.inclHydro.tvHydroBizhour.setText(extras.getString("bizhour"));
    }

    // Translate into the katec coordinates which Naver map requires.
    private void convMapCoord(double x, double y) {
        GeoPoint in_pt = new GeoPoint(x, y);
        GeoPoint tm_pt = GeoTrans.convert(GeoTrans.GEO, GeoTrans.TM, in_pt);
        GeoPoint katec_pt = GeoTrans.convert(GeoTrans.TM, GeoTrans.KATEC, tm_pt);
        this.lng = katec_pt.getX();
        this.lat = katec_pt.getY();
    }
}
