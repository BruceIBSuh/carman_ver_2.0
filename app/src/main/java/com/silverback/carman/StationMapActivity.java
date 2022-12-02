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
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.naver.maps.geometry.LatLng;
import com.naver.maps.geometry.Tm128;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.LocationSource;
import com.naver.maps.map.LocationTrackingMode;
import com.naver.maps.map.MapFragment;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.NaverMapOptions;
import com.naver.maps.map.OnMapReadyCallback;
import com.naver.maps.map.overlay.LocationOverlay;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.util.FusedLocationSource;
import com.silverback.carman.adapters.StationCommentAdapter;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.coords.GeoTrans;
import com.silverback.carman.databinding.ActivityStationMapBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PermissionCheckUtil;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class StationMapActivity extends AppCompatActivity implements
        OnMapReadyCallback,
        RecyclerItemDecoUtil.RecyclerStickyHeaderListener,
        AppBarLayout.OnOffsetChangedListener {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapActivity.class);
    private static final int LOCATION_PERM_REQUEST_CODE = 1000;


    public enum Station { GAS, SVC, EV, HYDRO }
    public enum ItemType { STATION_INFO, COMMENT, AD }
    public enum State { EXPANDED, COLLAPSED, IDLE }
    private static final int PAGINATION = 10;

    private final static String[] perms = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
    };

    // Objects
    private PermissionCheckUtil permUtil;
    private ActivityStationMapBinding binding;
    private FirebaseFirestore firestore;
    private FusedLocationSource locationSource;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private StationCommentAdapter commentAdapter;
    private AppBarLayout.LayoutParams params;
    private List<MultiTypeCommentItem> multiTypeCommentList;
    private Query queryComment;
    private QuerySnapshot queryCommentShot;
    private State mCurrentState;
    private int mapScale;
    private double lng, lat;

    public static class MultiTypeCommentItem {
        private StationGasRunnable.Item stnInfo;
        private DocumentSnapshot snapshot;
        private final int viewType;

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

    /*
    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @RequiresApi(api= Build.VERSION_CODES.S)
    private final ActivityResultLauncher<String[]> permLaucher2 = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::requestPermCallback);
    */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStationMapBinding.inflate(getLayoutInflater());
        //View rootView = binding.getRoot();
        setContentView(binding.getRoot());
        // Intent data from MainActivity
        //stnId = getIntent().getStringExtra("gasStationId");
        // Set ToolBar as ActionBar and attach Home Button and title on it.
        setSupportActionBar(binding.tbMap);
        ActionBar actionBar = getSupportActionBar();
        assert actionBar != null;
        actionBar.setDisplayHomeAsUpEnabled(true);
        params = (AppBarLayout.LayoutParams)binding.collapsingToolbar.getLayoutParams();

        binding.appBar.addOnOffsetChangedListener(this);
        mCurrentState = State.IDLE;

        // Instantiate Objects
        firestore = FirebaseFirestore.getInstance();
        multiTypeCommentList = new ArrayList<>();

        commentAdapter = new StationCommentAdapter();
        binding.recyclerComments.setAdapter(commentAdapter);
        // Recyclerview for displaying the station info as Header, ADs and station comments.
        LinearLayoutManager layout = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        final int divColor = getColor(R.color.recyclerDivider);
        binding.recyclerComments.setLayoutManager(layout);

        RecyclerItemDecoUtil recyclerItemDeco = new RecyclerItemDecoUtil(
                Constants.DIV_HEIGHT_MAP, 0, divColor, this);
        binding.recyclerComments.addItemDecoration(recyclerItemDeco);
        binding.recyclerComments.setHasFixedSize(false);
        binding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerComments.setItemViewCacheSize(20);
        binding.recyclerComments.setDrawingCacheEnabled(true);
        binding.recyclerComments.addOnScrollListener(scrollListener);

        locationSource = new FusedLocationSource(this, LOCATION_PERM_REQUEST_CODE);
        // Call NaverMap to MapFragment. Select alternatively either MapFragment or MapView.
        // When using MapView instead, the activity lifecycle should be considered.
        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            Station stn = Station.values()[category];
            switch(stn) {
                case GAS:
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    StationGasRunnable.Item gasItem = getIntent().getParcelableExtra("gasInfo");
                    if(gasItem != null) showGasStationInfo(gasItem);
                    mapScale = Constants.MAP_GAS_SCALE;

                    break;
                case EV:
                    actionBar.setTitle(getString(R.string.map_title_ev));
                    Bundle evBundle = getIntent().getExtras();
                    if(evBundle != null) showEvStationInfo(evBundle);
                    mapScale = Constants.MAP_EV_SCALE;
                    break;

                case HYDRO:
                    actionBar.setTitle(getString(R.string.map_title_hydro));
                    Bundle hydroBundle = getIntent().getExtras();
                    if(hydroBundle != null) showHydroStationInfo(hydroBundle);
                    mapScale = Constants.MAP_HYDRO_SCALE;
                    break;
            }

            createNaverMap();
        }

        /*
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permUtil = new PermissionCheckUtil(permLauncher, permLaucher2);
        } else permUtil = new PermissionCheckUtil(permLauncher, null);
        */
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        getSupportFragmentManager().beginTransaction().remove(mapFragment);
        binding.recyclerComments.removeOnScrollListener(scrollListener);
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

    @Override
    public void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
        if (verticalOffset == 0) {
            /*
            if (mCurrentState != State.EXPANDED) {
                //onStateChanged(appBarLayout, State.EXPANDED);
            }
             */
            mCurrentState = State.EXPANDED;
        } else if (Math.abs(verticalOffset) >= appBarLayout.getTotalScrollRange()) {
            if (mCurrentState != State.COLLAPSED) {
                log.i("collapsed");
                //onStateChanged(appBarLayout, State.COLLAPSED);
                // Better to remove the ad item from the recyclerview items to improve performance.
                /*
                int adPosition = Math.round((float)multiTypeCommentItemList.size() / 2);
                final int adItemType = ItemType.AD.ordinal();
                multiTypeCommentItemList.add(adPosition, new MultiTypeCommentItem(adItemType));
                commentAdapter.submitPostList(multiTypeCommentItemList);
                 */
            }
            mCurrentState = State.COLLAPSED;
        } else {
            /*
            if (mCurrentState != State.IDLE) {
                //onStateChanged(appBarLayout, State.IDLE);
            }

             */
            mCurrentState = State.IDLE;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (locationSource.onRequestPermissionsResult(
                requestCode, permissions, grantResults)) {
            if (!locationSource.isActivated()) { // 권한 거부됨
                naverMap.setLocationTrackingMode(LocationTrackingMode.None);
            }
            return;
        }
        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);
    }


    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        this.naverMap = naverMap;
        naverMap.getLocationOverlay().setVisible(true);
        naverMap.setLayerGroupEnabled(NaverMap.LAYER_GROUP_TRAFFIC, false);
        /*
        java.lang.IncompatibleClassChangeError: The method 'com.google.android.gms.tasks.Task
        com.google.android.gms.location.FusedLocationProviderClient.requestLocationUpdates(
        com.google.android.gms.location.LocationRequest, com.google.android.gms.location.LocationCallback,
        android.os.Looper)' was expected to be of type virtual but instead was found to be of type
        interface (declaration of 'com.naver.maps.map.util.FusedLocationSource$b$1'
        appears in /data/app/com.silverback.carman-1/base.apk:classes16.dex)
        at com.naver.maps.map.util.FusedLocationSource$b$1.onConnected(SourceFile:125)
        */
        naverMap.setLocationSource(locationSource);
        naverMap.setLocationTrackingMode(LocationTrackingMode.Face);
        displayMap(lng, lat);

        /*
        String rationale = "Detect the current location";
        permUtil.checkPerm(binding.getRoot(), perms[0], rationale, () -> {
            displayMap(lng, lat);
            naverMap.setLocationSource(locationSource);
            naverMap.setLocationTrackingMode(LocationTrackingMode.Face);
        });
         */


        /*
        final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
        final String rationale = "permission required to access location";

        permUtil.checkPerm(binding.getRoot(), perm, rationale, () -> {
            naverMap.setLocationSource(new FusedLocationSource(this, LOCATION_PERM_REQUEST_CODE));
            //naverMap.setLocationTrackingMode(LocationTrackingMode.Face);
            if(lng != -1 && lat != -1) displayMap(lng, lat);
        });

         */
    }

    // Implement RecyclerItemDecoUtil.RecyclerStickyHeaderListener
    @Override
    public boolean isHeader(int position) {
        return commentAdapter.isHeader(position);
    }

    @Override
    public View getHeaderLayoutView(RecyclerView recyclerView, int position) {
        return commentAdapter.getHeaderView(recyclerView, position);
    }

    // Create MapFragment and set the map option. When implementing getMapAsync(), invoke onMapReady.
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

    /*
    private void requestPermCallback(boolean result) {
        log.i("callback result: %s", result);
    }
    private void requestPermCallback(Map<String, Boolean> result) {
        log.i("callback result: %s", result);
    }
     */

    private void showGasStationInfo(StationGasRunnable.Item item) {
        binding.viewFlipperMap.setDisplayedChild(Station.GAS.ordinal());
        final String stnId = item.stnId;
        this.lng = item.x;
        this.lat = item.y;
        log.i("Station Location:%s, %s", lng, lat);
        // Add the station info to MultiTypeCommentItem w/ the view type.
        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentList.add(0, new MultiTypeCommentItem(item, stnInfoItemType));

        // Query comments with the station id, which should be paginated.
        queryComment = firestore.collection("gas_eval").document(stnId).collection("comments")
                .orderBy("timestamp", Query.Direction.DESCENDING);

        queryComment.limit(PAGINATION).get().addOnSuccessListener(querySnapshot -> {
            this.queryCommentShot = querySnapshot;
            final int commentItemType = ItemType.COMMENT.ordinal();
            for(DocumentSnapshot document : querySnapshot) {
                multiTypeCommentList.add(new MultiTypeCommentItem(document, commentItemType));
            }
            // Add the AD in the designated slot of MultiTypeCommentItem.
                /* Temporarily suspended
                int adPosition = Math.round((float)multiTypeCommentList.size() / 2);
                final int adItemType = ItemType.AD.ordinal();
                multiTypeCommentList.add(adPosition, new MultiTypeCommentItem(adItemType));
                */
            commentAdapter.submitPostList(multiTypeCommentList);
        }).addOnFailureListener(e -> log.e("query comment failed: %s", e));
    }

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            super.onScrolled(recyclerView, dx, dy);
            LinearLayoutManager layout = (LinearLayoutManager)recyclerView.getLayoutManager();
            if (layout != null) {
                int firstVisibleProductPosition = layout.findFirstVisibleItemPosition();
                int visiblePostCount = layout.getChildCount();
                int totalPostCount = layout.getItemCount();
                if(firstVisibleProductPosition + visiblePostCount == totalPostCount) {
                    setNextQuery();
                }
            }
        }
    };

    private void setNextQuery() {
        DocumentSnapshot lastVisible = queryCommentShot.getDocuments().get(queryCommentShot.size() - 1);
        queryComment.startAfter(lastVisible).limit(PAGINATION).get()
                .addOnSuccessListener(nextShot -> {
                    if(nextShot.size() > 0) {
                        final int itemType = ItemType.COMMENT.ordinal();
                        for(DocumentSnapshot document : nextShot) {
                            multiTypeCommentList.add(new MultiTypeCommentItem(document, itemType));
                        }
                        commentAdapter.submitPostList(multiTypeCommentList);
                    }
                }).addOnFailureListener(e -> log.e("next query failed: %s", e));
    }



    private void showEvStationInfo(Bundle extras) {
        binding.viewFlipperMap.setDisplayedChild(Station.EV.ordinal());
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
        binding.viewFlipperMap.setDisplayedChild(Station.HYDRO.ordinal());

        // Disable the collapsingtoolbar scrolling
        params.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(params);

        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));

        binding.inclHydro.tvHydroName.setText(extras.getString("name"));
        binding.inclHydro.tvHydroAddrs.setText(extras.getString("addrs"));
        binding.inclHydro.tvHydroBizhour.setText(extras.getString("bizhour"));
    }

    // Translate GeoPoint into the katec coordinates which Naver map requires.
    private void convMapCoord(double x, double y) {
        GeoPoint in_pt = new GeoPoint(x, y);
        GeoPoint tm_pt = GeoTrans.convert(GeoTrans.GEO, GeoTrans.TM, in_pt);
        GeoPoint katec_pt = GeoTrans.convert(GeoTrans.TM, GeoTrans.KATEC, tm_pt);
        this.lng = katec_pt.getX();
        this.lat = katec_pt.getY();
    }




}
