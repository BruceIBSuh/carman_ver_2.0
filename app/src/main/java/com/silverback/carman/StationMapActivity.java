package com.silverback.carman;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Rect;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.snackbar.Snackbar;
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
import com.silverback.carman.databinding.MapEvInfoBinding;
import com.silverback.carman.databinding.MapGasInfoBinding;
import com.silverback.carman.databinding.MapHydroInfoBinding;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationHydroStnRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class StationMapActivity extends BaseActivity implements
        OnMapReadyCallback,
        LocationSource, LocationListener {

    private static final String StationMapAdUnit = "ca-app-pub-4869618282845186/1093882715";
    public enum Station { GAS, SVC, EV, HYDRO }
    public enum ItemType { COMMENT, AD }

    private ActivityStationMapBinding binding;
    private MapGasInfoBinding gasBinding;
    private MapEvInfoBinding evBinding;
    private MapHydroInfoBinding hydroBinding;
    private BottomSheetBehavior<LinearLayoutCompat> bottomSheetBehavior;
    private LocationManager locationManager;
    private FirebaseFirestore firestore;
    private LocationSource.OnLocationChangedListener locationListener;
    private NaverMap naverMap;
    private MapFragment mapFragment;
    private StationMapAdapter stationMapAdapter;
    private List<MultiTypeCommentItem> multiTypeCommentList;
    private ClipboardManager clipboardManager;
    private Query queryComment;
    private QuerySnapshot queryCommentShot;
    private DecimalFormat df;
    private int mapScale, commentLimit;
    private double lng, lat;

    public static class MultiTypeCommentItem {
        private final DocumentSnapshot snapshot;
        private final int viewType;

        public MultiTypeCommentItem(DocumentSnapshot snapshot, int viewType) {
            this.snapshot = snapshot;
            this.viewType = viewType;
        }

        public DocumentSnapshot getStationDocument() { return this.snapshot; }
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

        setStationMapAd(StationMapAdUnit);

        bottomSheetBehavior = BottomSheetBehavior.from(binding.bottomSheet);
        bottomSheetBehavior.setFitToContents(false);
        bottomSheetBehavior.setSkipCollapsed(true);

        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        setBottomSheetLayoutHeight();
                        binding.getRoot().getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    }
                });

        firestore = FirebaseFirestore.getInstance();
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        multiTypeCommentList = new ArrayList<>();
        commentLimit = (int) FirebaseRemoteConfig.getInstance().getLong("stn_comment_limit");
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());

        if(getIntent() != null) {
            int category = getIntent().getIntExtra("station", 0);
            Station stn = Station.values()[category];

            LinearLayoutManager layout = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
            int color = ContextCompat.getColor(this, R.color.bgDivider);
            RecyclerItemDecoUtil itemDeco = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAP, 0, color);

            binding.recyclerComments.setLayoutManager(layout);
            binding.recyclerComments.addItemDecoration(itemDeco);
            binding.recyclerComments.setHasFixedSize(false);
            binding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
            binding.recyclerComments.setItemViewCacheSize(15);
            binding.recyclerComments.setNestedScrollingEnabled(false);
            binding.recyclerComments.addOnScrollListener(scrollListener);

            clipboardManager = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            binding.frameStnInfo.removeAllViews();

            binding.imgviewDrag.setVisibility(View.GONE);

            int distance;
            int srchRadius;

            switch (stn) {
                case GAS -> {
                    actionBar.setTitle(getString(R.string.map_title_gas));
                    int logo = getIntent().getIntExtra("logo", -1);
                    gasBinding = MapGasInfoBinding.inflate(getLayoutInflater());
                    binding.frameStnInfo.addView(gasBinding.getRoot());
                    binding.imgviewDrag.setVisibility(View.VISIBLE);

                    stationMapAdapter = new StationMapAdapter(this);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    StationGasRunnable.GasStationItem gasItem;
                    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gasItem = getIntent().getParcelableExtra("gasInfo", StationGasRunnable.GasStationItem.class);
                    } else gasItem = getIntent().getParcelableExtra("gasInfo");

                    Bundle gasBundle = getIntent().getExtras();
                    if (gasItem != null && gasBundle != null) {
                        showGasStationInfo(logo, gasItem, gasBundle);
                        distance = (int)gasItem.distance;
                        srchRadius = Integer.parseInt(mSettings.getString(Constants.GAS_SEARCH_RADIUS, "5,000").replace(",", ""));
                        calcMapScale(srchRadius, distance);
                    }
                }

                case EV -> {
                    bottomSheetBehavior.setDraggable(false);
                    actionBar.setTitle(getString(R.string.map_title_ev));

                    evBinding = MapEvInfoBinding.inflate(getLayoutInflater());
                    binding.frameStnInfo.addView(evBinding.getRoot());

                    StationEvRunnable.EvChargerItem evItem;
                    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        evItem = getIntent().getParcelableExtra("evChargerItem", StationEvRunnable.EvChargerItem.class);
                    } else evItem = getIntent().getParcelableExtra("evChargerItem");

                    Bundle evBundle = getIntent().getExtras();
                    binding.recyclerComments.removeOnScrollListener(scrollListener);
                    stationMapAdapter = new StationMapAdapter(this);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    if (evItem != null && evBundle != null) {
                        showEvStationInfo(evItem, evBundle);
                        distance = evItem.getDistance();
                        srchRadius = Integer.parseInt(mSettings.getString(Constants.EV_SEARCH_RADIUS, "1,000").replace(",", ""));
                        calcMapScale(srchRadius, distance);
                    }
                }

                case HYDRO -> {
                    bottomSheetBehavior.setDraggable(false);
                    actionBar.setTitle(getString(R.string.map_title_hydro));

                    hydroBinding = MapHydroInfoBinding.inflate(getLayoutInflater());
                    binding.frameStnInfo.addView(hydroBinding.getRoot());

                    StationHydroStnRunnable.HydroStationModel hydroInfo;
                    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        hydroInfo = getIntent().getParcelableExtra ("hydroModel",
                                StationHydroStnRunnable.HydroStationModel.class);
                    } else hydroInfo = getIntent().getParcelableExtra("hydroModel");

                    Bundle hydroBundle = getIntent().getExtras();
                    binding.recyclerComments.removeOnScrollListener(scrollListener);
                    stationMapAdapter = new StationMapAdapter(this);
                    binding.recyclerComments.setAdapter(stationMapAdapter);

                    if (hydroInfo != null && hydroBundle != null) {
                        showHydroStationInfo(hydroInfo, hydroBundle);
                        distance = hydroInfo.getDistance();
                        srchRadius = Integer.parseInt(mSettings.getString(Constants.HYDRO_SEARCH_RADIUS, "20,000").replace(",", ""));
                        calcMapScale(srchRadius, distance);
                    }
                }

                case SVC -> {}
            }
        }
    }


    @Override
    public void onStart() {
        super.onStart();
        if (locationManager != null) {
            try {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 10, this);
            } catch(SecurityException e) {
                Toast.makeText(this, "SecurityException" + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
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

    private void setBottomSheetLayoutHeight() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int adHeight = (int)(50 * ((float)metrics.densityDpi / DisplayMetrics.DENSITY_DEFAULT));

        Rect rectangle = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(rectangle);
        final int statusBarHeight = rectangle.top;
        final int appbarHeight = binding.toolbar.getHeight();
        final int stnInfoHeight = binding.frameStnInfo.getHeight();
        final int dragHeight = binding.imgviewDrag.getHeight();

        final int mapBottomMargin = stnInfoHeight + dragHeight + adHeight;
        CoordinatorLayout.LayoutParams params = new CoordinatorLayout.LayoutParams(
                CoordinatorLayout.LayoutParams.MATCH_PARENT,
                CoordinatorLayout.LayoutParams.WRAP_CONTENT
        );

        params.setMargins(0, 0, 0, mapBottomMargin);
        binding.frameMap.setLayoutParams(params);

        bottomSheetBehavior.setPeekHeight(stnInfoHeight + dragHeight + adHeight, true);
        bottomSheetBehavior.setExpandedOffset(appbarHeight + statusBarHeight - dragHeight);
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
        final String stnId = item.stnId;
        this.lng = bundle.getDouble("x");
        this.lat = bundle.getDouble("y");

        gasBinding.tvStnName.setText(item.stnName);
        gasBinding.tvStnAddrs.setText(item.addrsNew);
        gasBinding.imgStation.setImageResource(logo);

        int wash = (item.isCarWash) ? R.string.map_value_ok : R.string.map_value_not_ok;
        int svc = (item.isService) ? R.string.map_value_ok : R.string.map_value_not_ok;
        int cvs = (item.isCVS) ? R.string.map_value_yes : R.string.map_value_no;

        gasBinding.tvValueWash.setText(getString(wash));
        gasBinding.tvValueCvs.setText(getString(cvs));
        gasBinding.tvValueRepair.setText(getString(svc));

        gasBinding.btnCopy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("address", item.addrsNew);
            clipboardManager.setPrimaryClip(clip);
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                View rootView = findViewById(R.id.root_stationMap);
                String copy = item.stnName + " " +getString(R.string.map_copy_addrs);
                Snackbar.make(rootView, copy, Snackbar.LENGTH_SHORT).show();
            }
        });


        DocumentReference docref = firestore.collection("gas_eval").document(stnId);
        docref.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();

                if(snapshot.exists()) {
                    EvaluateFavStation eval = snapshot.toObject(EvaluateFavStation.class);
                    if(eval == null) return;

                    gasBinding.tvValueNumComment.setText(df.format(eval.commentNum));
                    gasBinding.tvValueNumFavorite.setText(df.format(eval.favoriteNum));

                    float rating = (eval.evalNum > 0) ? (float)(eval.evalSum / eval.evalNum) : 0f;
                    gasBinding.rbGasEval.setStepSize(0.5f);
                    gasBinding.rbGasEval.setRating(rating);
                }
            }
        });

        queryComment = docref.collection("comments").orderBy("timestamp", Query.Direction.DESCENDING);
        queryComment.limit(commentLimit).get().addOnSuccessListener(querySnapshot -> {
            this.queryCommentShot = querySnapshot;
            final int commentItemType = ItemType.COMMENT.ordinal();
            for(DocumentSnapshot document : querySnapshot) {
                multiTypeCommentList.add(new MultiTypeCommentItem(document, commentItemType));
            }

            stationMapAdapter.submitPostList(multiTypeCommentList);

        }).addOnFailureListener(Throwable::printStackTrace);
    }

    public static class EvaluateFavStation {
        @PropertyName("comment_num")
        public long commentNum;
        @PropertyName("eval_num")
        public long evalNum;
        @PropertyName("eval_sum")
        public long evalSum;
        @PropertyName("favorite_num")
        public long favoriteNum;
        public EvaluateFavStation() {}
    }

    private void showEvStationInfo(StationEvRunnable.EvChargerItem item, Bundle bundle) {
        convMapCoord(bundle.getDouble("longitude"), bundle.getDouble("latitude"));
        multiTypeCommentList.clear();

        evBinding.tvEvName.setText(item.statNm);
        evBinding.tvEvAddrs.setText(item.addr);
        evBinding.tvStatId.setText(item.statId);

        String phone = item.busiCall;
        String bizCall = (TextUtils.isEmpty(phone)|| Objects.requireNonNull(phone).matches("null"))
                ? getString(R.string.map_ev_no_contact) : item.busiCall;
        evBinding.tvEvBiz.setText(String.format("%s (%s)", item.busiNm, bizCall));


        String access = (item.limitYn) ? item.limitDetail : getString(R.string.map_value_no);
        evBinding.tvAccessLimit.setText(access);

        String parking = item.parkingFree ? getString(R.string.map_value_yes) : getString(R.string.map_value_no);
        evBinding.tvParking.setText(parking);

        String useTime = item.useTime;
        if(TextUtils.isEmpty(useTime) || Objects.requireNonNull(useTime).matches("null")) {
            evBinding.tvUsetime.setText(getString(R.string.map_ev_void));
        } else evBinding.tvUsetime.setText(useTime);

        String chgrSite = item.location;
        if(TextUtils.isEmpty(chgrSite) || Objects.requireNonNull(chgrSite).matches("null")) {
            evBinding.tvChgrLocation.setText(getString(R.string.map_ev_void));
        } else evBinding.tvChgrLocation.setText(chgrSite);

        evBinding.btnEvCopy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("address", item.addr);
            clipboardManager.setPrimaryClip(clip);

            if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                String sb = item.statNm + " " + item.addr;
                Snackbar.make(evBinding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void showHydroStationInfo(StationHydroStnRunnable.HydroStationModel item, Bundle bundle) {
        convMapCoord(bundle.getDouble("longitude"), bundle.getDouble("latitude"));
        multiTypeCommentList.clear();

        hydroBinding.tvHydroName.setText(item.hydroName);
        hydroBinding.tvHydroPhone.setText(item.hydroCall);

        String addr = (TextUtils.isEmpty(item.addrNew))? item.addrOld : item.addrNew;
        hydroBinding.tvHydroAddrs.setText(addr);

        hydroBinding.tvHydroType.setText(item.hydroStnType);
        hydroBinding.tvHydroSupply.setText(item.supplyType);
        hydroBinding.tvHydroVehicle.setText(item.vehicle);

        hydroBinding.tvValuePressure.setText(String.valueOf(item.getHydroPressure()));

        String unit = getString(R.string.unit_vehicle);
        hydroBinding.tvValueCapa.setText(String.format("%s%s", item.getChargeCapa(),unit));
        hydroBinding.tvValueWaiting.setText(String.format("%s%s", item.getWaitingVehicle(), unit));

        hydroBinding.btnHydroCopy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("address", addr);
            clipboardManager.setPrimaryClip(clip);

            if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                String sb = item.hydroName + " " + addr;
                Snackbar.make(hydroBinding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
            }
        });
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
                if(firstVisiblePos + visiblePostCount == totalPostCount) {
                    setNextQuery();
                }
            }
        }
    };

    private void setNextQuery() {
        if(queryCommentShot.isEmpty()) return;
        DocumentSnapshot lastVisible = queryCommentShot.getDocuments().get(queryCommentShot.size() - 1);
        queryComment.startAfter(lastVisible).limit(commentLimit).get()
                .addOnSuccessListener(nextShot -> {
                    if(!nextShot.isEmpty()) {
                        final int itemType = ItemType.COMMENT.ordinal();
                        for(DocumentSnapshot document : nextShot) {
                            multiTypeCommentList.add(new MultiTypeCommentItem(document, itemType));
                        }

                        stationMapAdapter.submitPostList(multiTypeCommentList);
                    }

                }).addOnFailureListener(Throwable::printStackTrace);
    }

    private void calcMapScale(int radius, int distance) {
        int seq = 0;
        int num = 1;

        while(num <= radius) {
            if(seq % 2 == 0) num = num * 2;
            else num = (num * 2) + ((int)Math.pow(10, String.valueOf(num).length() - 1));

            if(num <= distance) {
                switch(num) {
                    case 2, 5, 10, 20 -> mapScale = 17; case 50 -> mapScale = 16;
                    case 100 -> mapScale = 15; case 200 -> mapScale = 14; case 500 -> mapScale = 13;
                    case 1000 -> mapScale = 12;case 2000 -> mapScale = 11; case 5000 -> mapScale = 10;
                    case 10000 -> mapScale = 9; case 20000 -> mapScale = 8; case 50000 -> mapScale = 7;
                    default -> mapScale = 6;
                }

                if(num != (int)Math.pow(10, String.valueOf(num).length() - 1)) seq++;

            } else break;
        }
    }

    private void setStationMapAd(String adUnit) {
        AdView adView = new AdView(this);
        adView.setAdUnitId(adUnit);
        AdSize adSize = new AdSize(AdSize.FULL_WIDTH, 50);
        adView.setAdSize(adSize);
        binding.frameAdMap.removeAllViews();
        binding.frameAdMap.addView(adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }
}
