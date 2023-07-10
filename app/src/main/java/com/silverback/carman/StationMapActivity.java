package com.silverback.carman;


import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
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
import com.silverback.carman.adapters.SettingFavoriteAdapter;
import com.silverback.carman.adapters.StationCommentAdapter;
import com.silverback.carman.coords.GeoPoint;
import com.silverback.carman.coords.GeoTrans;
import com.silverback.carman.databinding.ActivityStationMapBinding;
import com.silverback.carman.databinding.MapGasInfoBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


// This activity is structually guaranteed to have the location permission granted Accordingly
// no need to check the location permission is required.
public class StationMapActivity extends AppCompatActivity implements
        OnMapReadyCallback,
        RecyclerItemDecoUtil.RecyclerStickyHeaderListener,
        AppBarLayout.OnOffsetChangedListener,
        LocationSource, LocationListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapActivity.class);

    public enum Station {
        GAS(Constants.MAP_GAS_SCALE), SVC(10), EV(Constants.MAP_EV_SCALE), HYDRO(Constants.MAP_HYDRO_SCALE);
        final int scale;
        Station(int scale) {this.scale = scale;}
        //int getScale() {return scale;}
    }
    public enum ItemType { STATION_INFO, COMMENT, AD }
    public enum State { EXPANDED, COLLAPSED, IDLE }

    private static final int PAGINATION = Constants.MAP_COMMENT_NUM;

    private ActivityStationMapBinding binding;
    private LocationManager locationManager;
    private FirebaseFirestore firestore;
    private LocationSource.OnLocationChangedListener locationListener;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private StationCommentAdapter commentAdapter;
    private ClipboardManager clipboardManager;
    private ViewTreeObserver vto;
    private AppBarLayout.LayoutParams toolbarParams;
    private CoordinatorLayout.LayoutParams appbarParams;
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

        public StationGasRunnable.Item getStationInfo() { return this.stnInfo; }
        public DocumentSnapshot getDocument() { return this.snapshot; }
        public int getViewType() { return this.viewType; }
        public int getViewId() { return this.hashCode(); }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStationMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Set ToolBar as ActionBar and attach Home Button and title on it.
        setSupportActionBar(binding.tbMap);
        ActionBar actionBar = getSupportActionBar();
        assert actionBar != null;
        actionBar.setDisplayHomeAsUpEnabled(true);
        binding.appBar.addOnOffsetChangedListener(this);
        mCurrentState = State.IDLE;

        appbarParams = (CoordinatorLayout.LayoutParams)binding.appBar.getLayoutParams();
        toolbarParams = (AppBarLayout.LayoutParams) binding.collapsingToolbar.getLayoutParams();

        firestore = FirebaseFirestore.getInstance();
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        multiTypeCommentList = new ArrayList<>();
        clipboardManager = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);

        // Call NaverMap to MapFragment. Select alternatively either MapFragment or MapView.
        // When using MapView instead, the activity lifecycle should be considered.
        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            Station stn = Station.values()[category];
            /*
            binding.recyclerComments.setVisibility(View.GONE);
            binding.inclEv.getRoot().setVisibility(View.GONE);
            binding.inclHydro.getRoot().setVisibility(View.GONE);
             */
            mapScale = stn.scale;

            switch(stn) {
                case GAS:
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    StationGasRunnable.Item gasItem = getIntent().getParcelableExtra("gasInfo");
                    int logo = getIntent().getIntExtra("logo", -1);
                    binding.recyclerComments.setVisibility(View.VISIBLE);
                    binding.fabCollapse.setVisibility(View.VISIBLE);
                    // FAB event handler to have the map collapsed or expanded.
                    binding.fabCollapse.setOnClickListener(fab -> {
                        binding.appBar.setExpanded(mCurrentState != State.EXPANDED, true);
                    });

                    commentAdapter = new StationCommentAdapter(this);
                    binding.recyclerComments.setAdapter(commentAdapter);
                    // Recyclerview for displaying the station info as Header, ADs and station comments.
                    LinearLayoutManager layout = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
                    //int color = ContextCompat.getColor(this, android.R.color.white);
                    int color = ContextCompat.getColor(this, R.color.recyclerDivider);
                    binding.recyclerComments.setLayoutManager(layout);

                    RecyclerItemDecoUtil itemDeco = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAP, 0, color, this);
                    binding.recyclerComments.addItemDecoration(itemDeco);
                    binding.recyclerComments.setHasFixedSize(false);
                    binding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
                    binding.recyclerComments.setItemViewCacheSize(15);
                    binding.recyclerComments.setDrawingCacheEnabled(true);
                    binding.recyclerComments.addOnScrollListener(scrollListener);

                    if(gasItem != null) showGasStationInfo(logo, gasItem);
                    //mapScale = Constants.MAP_GAS_SCALE;
                    log.i("gas scale: %s", mapScale);
                    break;

                case EV:
                    actionBar.setTitle(getString(R.string.map_title_ev));
                    Bundle evBundle = getIntent().getExtras();
                    binding.inclEv.getRoot().setVisibility(View.VISIBLE);
                    if(evBundle != null) showEvStationInfo(evBundle);
                    //mapScale = Constants.MAP_EV_SCALE;
                    log.i("ev scale: %s", mapScale);
                    break;

                case HYDRO:
                    actionBar.setTitle(getString(R.string.map_title_hydro));
                    Bundle hydroBundle = getIntent().getExtras();
                    if(hydroBundle != null) showHydroStationInfo(hydroBundle);
                    binding.inclHydro.getRoot().setVisibility(View.VISIBLE);
                    //mapScale = Constants.MAP_HYDRO_SCALE;
                    log.i("hydro scale: %s", mapScale);
                    break;

                case SVC: break;
            }

            //createNaverMap();
        }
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
    public void onStart() {
        super.onStart();
        // In fact, the location permission check should be required b/c it has been already granted
        // in the previous sesstion. This code is for just in case and should be removed when it
        // is safely performed.
        if (locationManager != null) {
            try {
                // @param String provider
                // @param float minTimeMs
                // @param float minDistanceM
                // @param LocationListener locationListener
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, this);
            } catch(SecurityException e) {e.printStackTrace();}
        }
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
            //if (mCurrentState != State.EXPANDED) onStateChanged(appBarLayout, State.EXPANDED);
            mCurrentState = State.EXPANDED;
            binding.fabCollapse.setImageResource(R.drawable.ic_arrow_up);

        } else if (Math.abs(verticalOffset) >= appBarLayout.getTotalScrollRange()) {
            //if (mCurrentState != State.COLLAPSED) onStateChanged(appBarLayout, State.COLLAPSED);
            mCurrentState = State.COLLAPSED;
            binding.fabCollapse.setImageResource(R.drawable.ic_arrow_down);

            /* Better to remove the ad item from the recyclerview items to improve performance.
            int adPosition = Math.round((float)multiTypeCommentItemList.size() / 2);
            final int adItemType = ItemType.AD.ordinal();
            multiTypeCommentItemList.add(adPosition, new MultiTypeCommentItem(adItemType));
            commentAdapter.submitPostList(multiTypeCommentItemList);
             */


        } else {
            //if (mCurrentState != State.IDLE) onStateChanged(appBarLayout, State.IDLE);
            mCurrentState = State.IDLE;
        }
    }

    //public void onStateChanged(AppBarLayout appBarLayout, State state) {}


    // Implement RecyclerItemDecoUtil.RecyclerStickyHeaderListener to display the header view
    // of the station comment recyclerview when collapsed.
    @Override
    public boolean isHeader(int position) {
        return commentAdapter.isHeader(position);
    }

    @Override
    public View getHeaderLayoutView(RecyclerView recyclerView, int position) {
        return commentAdapter.getHeaderView(recyclerView, position);
    }

    // Set the stick header height to give it to the app margin height when
    @Override
    public void setHeaderHeight(int height) {
        appbarParams.setMargins(0, 0, 0, height);
        createNaverMap();
    }

    // Instantiate the Naver map with the CUSTOM LocationSource to prevent the version conflict
    // between Google play services: location and Naver Map api.
    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        this.naverMap = naverMap;
        naverMap.setLayerGroupEnabled(NaverMap.LAYER_GROUP_TRAFFIC, false);

        // Viersion dismatch issue w/ LocationSource and LocationTrackingMode. A custom LocationSource
        // is required to dissolve the issue.
        naverMap.setLocationSource(this);
        naverMap.setLocationTrackingMode(LocationTrackingMode.Face);
        displayMap(lng, lat);
    }

    @Override
    public void activate(@NonNull OnLocationChangedListener onLocationChangedListener) {
        if(locationManager == null) return;
        this.locationListener = onLocationChangedListener;

        try { locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, this); }
        catch(SecurityException e) { log.e("location permission: %s", e.getLocalizedMessage());}
    }

    @Override
    public void deactivate() {
        if(locationManager == null) return;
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

        // Invoke onMapReady(NaverMap)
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


    private void showGasStationInfo(int logo, StationGasRunnable.Item item) {
        final String stnId = item.stnId;
        this.lng = item.x;
        this.lat = item.y;

        // Add the recyclerview header that shows the station info to MultiTypeCommentItem
        final int stnInfoItemType = ItemType.STATION_INFO.ordinal();
        multiTypeCommentList.add(0, new MultiTypeCommentItem(item, stnInfoItemType));

        // Query comments with the station id, which should be paginated.
        final DocumentReference docref = firestore.collection("gas_eval").document(stnId);
        queryComment = docref.collection("comments").orderBy("timestamp", Query.Direction.DESCENDING);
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
            commentAdapter.setTotalCommentNum(queryCommentShot.size());
            commentAdapter.setStationLogo(logo);

        }).addOnFailureListener(e -> log.e("query comment failed: %s", e));

        docref.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();
                if(snapshot.exists()) {
                    EvaluateFavStation eval = snapshot.toObject(EvaluateFavStation.class);
                    commentAdapter.notifyItemChanged(ItemType.STATION_INFO.ordinal(), eval);
                }
            }
        });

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



    // Display the Ev station info instead of the comment recclerview.
    private void showEvStationInfo(Bundle extras) {
        // Disable the collapsingtoolbar scrolling
        toolbarParams.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(toolbarParams);

        // Translate into the katec coordinates which Naver map requires.
        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));

        binding.inclEv.tvEvName.setText(extras.getString("name"));
        binding.inclEv.tvEvAddrs.setText(extras.getString("addrs"));

        String phone = extras.getString("phone");
        String bizCall = (TextUtils.isEmpty(phone)||Objects.requireNonNull(phone).matches("null")) ?
                getString(R.string.map_ev_no_contact) : extras.getString("phone");
        binding.inclEv.tvEvBiz.setText(String.format("%s (%s)", extras.getString("company"), bizCall));

        String access = (extras.getBoolean("limitYn"))? extras.getString("limitDetail"): getString(R.string.map_value_no);
        binding.inclEv.tvAccessLimit.setText(access);

        String parking = (extras.getBoolean("parkingFree"))? getString(R.string.map_value_yes): getString(R.string.map_value_no);
        binding.inclEv.tvParking.setText(parking);

        String useTime = extras.getString("useTime");
        if(TextUtils.isEmpty(useTime) || Objects.requireNonNull(useTime).matches("null")) {
            binding.inclEv.tvUsetime.setText(getString(R.string.map_ev_void));
        } else binding.inclEv.tvUsetime.setText(useTime);

        String chgrSite = extras.getString("location");
        if(TextUtils.isEmpty(chgrSite) || Objects.requireNonNull(chgrSite).matches("null")) {
        //if(TextUtils.isEmpty(chgrSite) || extras.getString("site") == null) {
            binding.inclEv.tvChgrLocation.setText(getString(R.string.map_ev_void));
        } else binding.inclEv.tvChgrLocation.setText(chgrSite);

        binding.inclEv.btnEvCopy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("address", extras.getString("addrs"));
            clipboardManager.setPrimaryClip(clip);
            // Confirm feedback. As of Android 13, it has been embeded.
            if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                //View rootView = findViewById(R.id.root_stationMap);
                String sb = extras.getString("name") + " " + extras.getString("addrs");
                Snackbar.make(binding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
            }
        });

        vto = binding.inclEv.getRoot().getViewTreeObserver();
        vto.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                int height = binding.inclEv.getRoot().getMeasuredHeight();
                if(height > 0) {
                    appbarParams.setMargins(0, 0, 0, height);
                    createNaverMap();
                    binding.inclEv.getRoot().getViewTreeObserver().removeOnGlobalLayoutListener(this);
                }
            }
        });


    }

    private void showHydroStationInfo(Bundle extras) {
        // Disable the collapsingtoolbar scrolling
        toolbarParams.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
        binding.collapsingToolbar.setLayoutParams(toolbarParams);

        convMapCoord(extras.getDouble("lng"), extras.getDouble("lat"));
        binding.inclHydro.tvHydroName.setText(extras.getString("name"));
        binding.inclHydro.tvHydroPhone.setText(extras.getString("phone"));
        binding.inclHydro.tvHydroAddrs.setText(extras.getString("addrs"));
        binding.inclHydro.tvHydroBizhour.setText(extras.getString("bizhour"));

        binding.inclHydro.btnHydroCopy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("address", extras.getString("addrs"));
            clipboardManager.setPrimaryClip(clip);
            // Confirm feedback. As of Android 13, it has been embeded.
            if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                //View rootView = ((StationMapActivity)context).findViewById(R.id.root_stationMap);
                String sb = extras.getString("name") + " " + getString(R.string.map_copy_addrs);
                Snackbar.make(binding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
            }
        });

        vto = binding.inclHydro.getRoot().getViewTreeObserver();
        vto.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                int height = binding.inclHydro.getRoot().getMeasuredHeight();
                log.i("ev Height: %s", height);
                if(height > 0) {
                    appbarParams.setMargins(0, 0, 0, height);
                    createNaverMap();
                    binding.inclHydro.getRoot().getViewTreeObserver().removeOnGlobalLayoutListener(this);
                }
            }
        });
    }

    // Translate GeoPoint into the katec coordinates which Naver map requires.
    private void convMapCoord(double x, double y) {
        GeoPoint in_pt = new GeoPoint(x, y);
        GeoPoint tm_pt = GeoTrans.convert(GeoTrans.GEO, GeoTrans.TM, in_pt);
        GeoPoint katec_pt = GeoTrans.convert(GeoTrans.TM, GeoTrans.KATEC, tm_pt);
        this.lng = katec_pt.getX();
        this.lat = katec_pt.getY();
    }

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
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



}
