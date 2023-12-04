package com.silverback.carman;


import static com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED;
import static com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED;
import static com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HALF_EXPANDED;

import android.annotation.SuppressLint;
import android.content.ClipboardManager;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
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
import com.silverback.carman.adapters.StationMapAdapter;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.coords.GeoTrans;
import com.silverback.carman.databinding.ActivityStationMapBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationHydroRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class StationMapActivity extends AppCompatActivity implements
        OnMapReadyCallback,
        RecyclerItemDecoUtil.RecyclerStickyHeaderListener,
        AppBarLayout.OnOffsetChangedListener,
        LocationSource, LocationListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapActivity.class);



    public enum Station { GAS, SVC, EV, HYDRO }
    public enum ItemType { STATION_INFO, COMMENT, AD }
    public enum State { EXPANDED, COLLAPSED, IDLE }

    private ActivityStationMapBinding binding;
    private BottomSheetBehavior<LinearLayoutCompat> bottomSheetBehavior;
    private LocationManager locationManager;
    private FirebaseFirestore firestore;
    private LocationSource.OnLocationChangedListener locationListener;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private StationMapAdapter stationMapAdapter;
    private ClipboardManager clipboardManager;
    private ViewTreeObserver vto;
    private AppBarLayout.LayoutParams toolbarParams;
    private List<MultiTypeCommentItem> multiTypeCommentList;
    private Query queryComment;
    private QuerySnapshot queryCommentShot;
    private State mCurrentState;
    private int mapScale, commentLimit;
    private double lng, lat;
    private String mapTitle, stationName;

    public static class MultiTypeCommentItem {
        private StationGasRunnable.GasStationItem gasStnInfo;
        private StationEvRunnable.EvChargerItem evStnInfo;
        private StationHydroRunnable.HydroStationModel hydroStnInfo;
        private DocumentSnapshot snapshot;
        private final int viewType;

        public MultiTypeCommentItem(StationGasRunnable.GasStationItem stnInfo, int viewType) {
            this.gasStnInfo = stnInfo;
            this.viewType = viewType;
        }

        public MultiTypeCommentItem(DocumentSnapshot snapshot, int viewType) {
            this.snapshot = snapshot;
            this.viewType = viewType;
        }

        public MultiTypeCommentItem(StationEvRunnable.EvChargerItem stnInfo, int viewType) {
            this.evStnInfo = stnInfo;
            this.viewType = viewType;
        }

        public MultiTypeCommentItem(StationHydroRunnable.HydroStationModel hydroModel, int viewType) {
            this.hydroStnInfo = hydroModel;
            this.viewType = viewType;
        }

        public StationGasRunnable.GasStationItem getStationInfo() { return this.gasStnInfo; }
        public StationEvRunnable.EvChargerItem getEvStationInfo() { return this.evStnInfo; }
        public StationHydroRunnable.HydroStationModel getHydroInfo() { return this.hydroStnInfo; }
        public DocumentSnapshot getDocument() { return this.snapshot; }
        public int getViewType() { return this.viewType; }
        public int getViewId() { return this.hashCode(); }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStationMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        Objects.requireNonNull(actionBar).setDisplayHomeAsUpEnabled(true);

        bottomSheetBehavior = BottomSheetBehavior.from(binding.bottomSheet);
        bottomSheetBehavior.setFitToContents(false);
        binding.toolbar.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                final int appbarHeight = binding.toolbar.getHeight();
                bottomSheetBehavior.setExpandedOffset(appbarHeight + 50);
                binding.appBar.getViewTreeObserver().removeOnGlobalLayoutListener(this);
            }
        });

        /*
        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @SuppressLint("SwitchIntDef")
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                switch (newState) {
                    case STATE_EXPANDED -> actionBar.setTitle(stationName);
                    case STATE_HALF_EXPANDED -> actionBar.setTitle(mapTitle);
                }
            }
            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {}
        });
         */


        firestore = FirebaseFirestore.getInstance();
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        multiTypeCommentList = new ArrayList<>();
        clipboardManager = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        commentLimit = (int) FirebaseRemoteConfig.getInstance().getLong("stn_comment_limit");


        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            Station stn = Station.values()[category];

            LinearLayoutManager layout = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
            int color = ContextCompat.getColor(this, R.color.recyclerDivider);
            RecyclerItemDecoUtil itemDeco = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAP, 0, color, this);

            binding.recyclerComments.setLayoutManager(layout);
            binding.recyclerComments.addItemDecoration(itemDeco);
            binding.recyclerComments.setHasFixedSize(false);
            binding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
            binding.recyclerComments.setItemViewCacheSize(15);
            binding.recyclerComments.setDrawingCacheEnabled(true);
            binding.recyclerComments.addOnScrollListener(scrollListener);


            switch (stn) {
                case GAS -> {
                    bottomSheetBehavior.setDraggable(true);
                    mapScale = (int) FirebaseRemoteConfig.getInstance().getLong("map_gas_scale");
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    //this.mapTitle = getString(R.string.map_title_gas);
                    int logo = getIntent().getIntExtra("logo", -1);


                    binding.fabCollapse.setVisibility(View.VISIBLE);
                    binding.fabCollapse.setOnClickListener(fab ->
                            binding.appBar.setExpanded(mCurrentState != State.EXPANDED, true)
                    );

                    stationMapAdapter = new StationMapAdapter(this, Station.GAS);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    StationGasRunnable.GasStationItem gasItem = getIntent().getParcelableExtra("gasInfo");
                    Bundle gasBundle = getIntent().getExtras();

                    if (gasItem != null && gasBundle != null) showGasStationInfo(logo, gasItem, gasBundle);
                }

                case EV -> {
                    bottomSheetBehavior.setDraggable(false);
                    mapScale = (int) FirebaseRemoteConfig.getInstance().getLong("map_ev_scale");
                    //this.mapTitle = getString(R.string.map_title_ev);
                    actionBar.setTitle(getString(R.string.map_title_ev));

                    StationEvRunnable.EvChargerItem evItem = getIntent().getParcelableExtra("evChargerItem");
                    Bundle evBundle = getIntent().getExtras();

                    binding.recyclerComments.removeOnScrollListener(scrollListener);
                    stationMapAdapter = new StationMapAdapter(this, Station.EV);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    if (evItem != null && evBundle != null) showEvStationInfo(evItem, evBundle);
                }

                case HYDRO -> {
                    bottomSheetBehavior.setDraggable(false);
                    mapScale = (int) FirebaseRemoteConfig.getInstance().getLong("map_hydro_scale");
                    //this.mapTitle = getString(R.string.map_title_hydro);
                    actionBar.setTitle(getString(R.string.map_title_hydro));

                    StationHydroRunnable.HydroStationModel hydro = getIntent().getParcelableExtra("hydroModel");
                    Bundle hydroBundle = getIntent().getExtras();

                    binding.recyclerComments.removeOnScrollListener(scrollListener);
                    stationMapAdapter = new StationMapAdapter(this, Station.HYDRO);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    if (hydro != null && hydroBundle != null) showHydroStationInfo(hydro, hydroBundle);
                }

                case SVC -> {
                    mapScale = (int) FirebaseRemoteConfig.getInstance().getLong("map_svc_scale");
                }
            }
        }
    }


    @Override
    public void onStart() {
        super.onStart();
        if (locationManager != null) {
            try { locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, this);}
            catch(SecurityException e) { e.printStackTrace();}
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        createNaverMap();
    }

    @Override
    public void onPause() {
        super.onPause();
        getSupportFragmentManager().beginTransaction().remove(mapFragment).commit();
        binding.recyclerComments.removeOnScrollListener(scrollListener);
    }


    @Override
    protected void onStop() {
        super.onStop();
        if (locationManager != null) locationManager.removeUpdates(this);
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
            //mCurrentState = State.EXPANDED;
            binding.fabCollapse.setImageResource(R.drawable.ic_arrow_up);

        } else if (Math.abs(verticalOffset) >= appBarLayout.getTotalScrollRange()) {
            //mCurrentState = State.COLLAPSED;
            binding.fabCollapse.setImageResource(R.drawable.ic_arrow_down);
        } else {
            //mCurrentState = State.IDLE;
        }
    }


    @Override
    public boolean isHeader(int position) {
        return stationMapAdapter.isHeaderView(position);
    }

    @Override
    public View getHeaderLayoutView(RecyclerView recyclerView, int position) {
        return stationMapAdapter.getHeaderView();
    }

    @Override
    public void setHeaderHeight(int height) {
        log.i("header height: %s", height);
        bottomSheetBehavior.setPeekHeight(height, true);
    }


    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        this.naverMap = naverMap;

        Tm128 tm128 = new Tm128(this.lng, this.lat);
        LatLng coords = tm128.toLatLng();

        CameraUpdate cameraUpdate = CameraUpdate.scrollAndZoomTo(coords, mapScale);
        naverMap.moveCamera(cameraUpdate);

        naverMap.setLayerGroupEnabled(NaverMap.LAYER_GROUP_TRAFFIC, false);
        naverMap.setLocationSource(this);
        naverMap.setLocationTrackingMode(LocationTrackingMode.Face);
        naverMap.setContentPadding(0, 0, 0, 0);

        Marker marker = new Marker();
        marker.setPosition(coords);
        marker.setWidth(60);
        marker.setHeight(90);
        marker.setMap(naverMap);
    }

    @Override
    public void activate(@NonNull OnLocationChangedListener onLocationChangedListener) {
        if(locationManager == null) return;
        this.locationListener = onLocationChangedListener;

        try { locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, this); }
        catch(SecurityException e) { e.getLocalizedMessage();}
    }

    @Override
    public void deactivate() {
        this.locationListener = null;
        locationManager.removeUpdates(this);
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (naverMap == null) return;
        locationListener.onLocationChanged(location);

        LatLng coord = new LatLng(location);
        LocationOverlay locationOverlay = naverMap.getLocationOverlay();
        locationOverlay.setVisible(true);
        locationOverlay.setPosition(coord);
        locationOverlay.setBearing(location.getBearing());

        naverMap.moveCamera(CameraUpdate.scrollTo(coord));
    }

    private void createNaverMap() {
        mapFragment = (MapFragment)getSupportFragmentManager().findFragmentById(R.id.frame_map);
        if(mapFragment == null) {
            NaverMapOptions options = new NaverMapOptions()
                    .mapType(NaverMap.MapType.Navi)
                    .locationButtonEnabled(true)
                    .scrollGesturesEnabled(true)
                    .zoomGesturesEnabled(true)
                    .tiltGesturesEnabled(false);

            mapFragment = MapFragment.newInstance(options);
            getSupportFragmentManager().beginTransaction().replace(R.id.frame_map, mapFragment).commit();
        }

        mapFragment.getMapAsync(this);
    }


    private void showGasStationInfo(int logo, StationGasRunnable.GasStationItem item, Bundle bundle) {
        this.stationName = item.stnName;
        final String stnId = item.stnId;
        this.lng = bundle.getDouble("x");
        this.lat = bundle.getDouble("y");

        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentList.add(0, new MultiTypeCommentItem(item, stnInfoItemType));

        DocumentReference docref = firestore.collection("gas_eval").document(stnId);
        queryComment = docref.collection("comments").orderBy("timestamp", Query.Direction.DESCENDING);
        queryComment.limit(commentLimit).get().addOnSuccessListener(querySnapshot -> {
            this.queryCommentShot = querySnapshot;
            final int commentItemType = ItemType.COMMENT.ordinal();
            for(DocumentSnapshot document : querySnapshot) {
                multiTypeCommentList.add(new MultiTypeCommentItem(document, commentItemType));
            }

            stationMapAdapter.submitPostList(multiTypeCommentList);
            stationMapAdapter.setTotalCommentNum(queryCommentShot.size());
            stationMapAdapter.setStationLogo(logo);

            docref.get().addOnCompleteListener(task -> {
                if(task.isSuccessful()) {
                    DocumentSnapshot snapshot = task.getResult();
                    if(snapshot.exists()) {
                        EvaluateFavStation eval = snapshot.toObject(EvaluateFavStation.class);
                        stationMapAdapter.notifyItemChanged(ItemType.STATION_INFO.ordinal(), eval);
                    }
                }
            });

        }).addOnFailureListener(Throwable::printStackTrace);
    }

    public static class EvaluateFavStation {
        @PropertyName("eval_num")
        public long evalNum;
        @PropertyName("eval_sum")
        public long evalSum;
        @PropertyName("favorite_num")
        public long favoriteNum;
        public EvaluateFavStation() {}
    }

    private void showEvStationInfo(StationEvRunnable.EvChargerItem item, Bundle bundle) {
        //toolbarParams.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        //binding.collapsingToolbar.setLayoutParams(toolbarParams);
        this.stationName = item.busiNm;
        convMapCoord(bundle.getDouble("longitude"), bundle.getDouble("latitude"));
        multiTypeCommentList.clear();
        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentList.add(0, new MultiTypeCommentItem(item, stnInfoItemType));
        stationMapAdapter.submitPostList(multiTypeCommentList);
    }

    private void showHydroStationInfo(StationHydroRunnable.HydroStationModel item, Bundle bundle) {
        //toolbarParams.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        //binding.collapsingToolbar.setLayoutParams(toolbarParams);
        this.stationName = item.hydroName;
        convMapCoord(bundle.getDouble("longitude"), bundle.getDouble("latitude"));
        multiTypeCommentList.clear();

        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentList.add(0, new MultiTypeCommentItem(item, stnInfoItemType));
        stationMapAdapter.submitPostList(multiTypeCommentList);
    }

    private void convMapCoord(double x, double y) {
        GeoPoint in_pt = new GeoPoint(x, y);
        GeoPoint tm_pt = GeoTrans.convert(GeoTrans.GEO, GeoTrans.TM, in_pt);
        GeoPoint katec_pt = GeoTrans.convert(GeoTrans.TM, GeoTrans.KATEC, tm_pt);
        this.lng = katec_pt.getX();
        this.lat = katec_pt.getY();
    }

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
        @Override
        public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
            if(newState == 1) {
                locationManager.removeUpdates(StationMapActivity.this);
            }
        }

        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            super.onScrolled(recyclerView, dx, dy);
            LinearLayoutManager layout = (LinearLayoutManager)recyclerView.getLayoutManager();
            if (layout != null) {
                int firstVisiblePos = layout.findFirstVisibleItemPosition();
                int visiblePostCount = layout.getChildCount();
                int totalPostCount = layout.getItemCount();
                if(mCurrentState != State.EXPANDED && firstVisiblePos + visiblePostCount == totalPostCount) {
                    setNextQuery();
                }
            }
        }
    };

    private void setNextQuery() {
        DocumentSnapshot lastVisible = queryCommentShot.getDocuments().get(queryCommentShot.size() - 1);
        queryComment.startAfter(lastVisible).limit(commentLimit).get()
                .addOnSuccessListener(nextShot -> {
                    if(nextShot.size() > 0) {
                        final int itemType = ItemType.COMMENT.ordinal();
                        for(DocumentSnapshot document : nextShot) {
                            multiTypeCommentList.add(new MultiTypeCommentItem(document, itemType));
                        }

                        stationMapAdapter.submitPostList(multiTypeCommentList);
                    }

                }).addOnFailureListener(Throwable::printStackTrace);
    }
}
