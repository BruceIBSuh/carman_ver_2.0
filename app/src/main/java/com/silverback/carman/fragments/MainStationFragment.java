package com.silverback.carman.fragments;

import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_EXPANDED;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.StationMapActivity;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.adapters.StationHydroAdapter;
import com.silverback.carman.databinding.FragmentMainStationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationGasInfoRunnable;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationHydroInfoRunnable;
import com.silverback.carman.threads.StationHydroStnRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MainStationFragment extends Fragment implements
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainStationFragment.class);

    private final OnStationFragmentCallback callback;
    private final Context context;
    private MainActivity.FuelStation fuelStation;
    private FragmentMainStationBinding binding;
    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;
    private List<StationGasRunnable.GasStationItem> gasStationList;
    private List<StationEvRunnable.EvChargerItem> evStationList;
    private List<StationEvRunnable.EvChargerItem> evFullList;
    private List<MultiTypeEvItem> evSimpleList;
    private List<StationHydroStnRunnable.HydroStationModel> hydroList;
    private List<List<MultiTypeEvItem>> evStationPagerList;

    private boolean isScrollable;
    private int page = 0;
    private int lastPage;

    private int progbtnId;
    private int prevEvPos = -1;
    private int prevEvCount = -1;

    public interface OnStationFragmentCallback {
        void onStationsSet(int btnId);
    }

    public static class MultiTypeEvItem {
        StationEvRunnable.EvChargerItem item;
        int viewType;

        public MultiTypeEvItem(StationEvRunnable.EvChargerItem item, int viewType) {
            this.item = item;
            this.viewType = viewType;
        }

        public int getViewType() { return viewType;}
        public StationEvRunnable.EvChargerItem getItem() { return item;}
        public String getItemId() { return item.chgerId;}
    }

    public MainStationFragment(Context context) {
        this.context = context;
        this.callback = (OnStationFragmentCallback)context;
    }

    public void setGasStationAdapter(StationGasAdapter gasAdapter) {
        this.gasListAdapter = gasAdapter;
    }

    public void setGasStationList(List<StationGasRunnable.GasStationItem> gasStationList, int btnId) {
        this.gasStationList = gasStationList;
        this.progbtnId = btnId;
    }

    public void setEvStationList(List<StationEvRunnable.EvChargerItem> evStationList, int btnId) {
        this.evStationList = evStationList;
        this.progbtnId = btnId;
        this.evStationPagerList = new ArrayList<>();
        evListAdapter = new StationEvAdapter(this);
    }

    public void setHydroStationList(List<StationHydroStnRunnable.HydroStationModel> hydroList,
                                    int btnId, String holiday)
    {
        this.hydroList = hydroList;
        this.progbtnId = btnId;
        hydroAdapter = new StationHydroAdapter(context, holiday, this);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentMainStationBinding.inflate(inflater, container, false);
        binding.recyclerStation.setVisibility(View.VISIBLE);

        final int divColor = ContextCompat.getColor(requireContext(), R.color.bgDivider);
        RecyclerItemDecoUtil divider2 = new RecyclerItemDecoUtil(Constants.DIV_MAIN_STN_HEIGT, 0, divColor);

        binding.recyclerStation.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.addItemDecoration(divider2);
        binding.recyclerStation.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerStation.addOnScrollListener(scrollListener);

        fuelStation = MainActivity.FuelStation.values()[progbtnId];
        switch (fuelStation) {
            case GAS -> setGasStations();
            case EV -> setEvStations();
            case HYDRO -> setHydroStations();
        }

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.recyclerStation.removeOnScrollListener(scrollListener);
        binding = null;
    }

    @Override
    public void onEvItemClicked(int position) {
        StationEvRunnable.EvChargerItem evChargerItem = evSimpleList.get(position).getItem();

        Intent evIntent = new Intent(getActivity(), StationMapActivity.class);
        evIntent.putExtra("station", fuelStation.ordinal());
        evIntent.putExtra("longitude", evChargerItem.lng);
        evIntent.putExtra("latitude", evChargerItem.lat);
        evIntent.putExtra("evChargerItem", evChargerItem);
        startActivity(evIntent);
    }

    @Override
    public void onEvExpandIconClicked(String stationId, int position, int count) {
        if(prevEvPos != -1) {
            try {
                evSimpleList.subList(prevEvPos + 1, prevEvPos + 1 + prevEvCount).clear();
                evListAdapter.submitEvList(evSimpleList);
            } catch(IndexOutOfBoundsException e) {
                StackTraceElement[] elements = e.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                }
            }

            if(prevEvPos == position) {
                prevEvPos = -1;
                return;
            } else if(prevEvPos < position) position -= prevEvCount;
        }

        int index = 1;
        for(int i = 0; i < evFullList.size(); i++) {
            String stationId2 = evFullList.get(i).statId;
            if(stationId.equals(stationId2)) {
                evSimpleList.add(position + index, new MultiTypeEvItem(evFullList.get(i), VIEW_EXPANDED));
                if(index <= count) index++;
                else break;
            }
        }

        evListAdapter.submitEvList(evSimpleList);
        prevEvPos = position;
        prevEvCount = count;
    }


    @Override
    public void onHydroItemClicked(int position) {
        StationHydroStnRunnable.HydroStationModel hydro = hydroList.get(position);
        Intent hydroIntent = new Intent(getActivity(), StationMapActivity.class);
        hydroIntent.putExtra("station", fuelStation.ordinal());
        hydroIntent.putExtra("latitude", hydro.latitude);
        hydroIntent.putExtra("longitude", hydro.longitude);
        hydroIntent.putExtra("hydroModel", hydro);
        startActivity(hydroIntent);

    }

    private void setGasStations() {
        try {
            binding.recyclerStation.setAdapter(gasListAdapter);
            gasListAdapter.submitGasStationList(gasStationList);
            callback.onStationsSet(fuelStation.ordinal());
        } catch(NullPointerException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    public void setGasStationFacility(SparseArray<StationGasInfoRunnable.Info> sparseInfoArray) {
        gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray);
    }

    private void setEvStations() {
        //evFullList.clear();
        //evSimpleList.clear();
        evFullList = new ArrayList<>(evStationList);
        evSimpleList = new ArrayList<>();
        //evFullList.addAll(evStationList);

        List<StationEvRunnable.EvChargerItem> tempList = new ArrayList<>(evStationList);
        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.setAdapter(evListAdapter);

        for(int m = 0; m < tempList.size(); m++) {
            String stationId = tempList.get(m).statId;
            int cntSame = 1;
            int cntEmpty = 0;
            int cntCharging = 0;

            if(tempList.get(m).stat == 2) cntEmpty++;
            else if(tempList.get(m).stat == 3) cntCharging++;

            for(int n = tempList.size() - 1; n > m; n-- ) {
                String stationId2 = tempList.get(n).statId;
                if(stationId.equalsIgnoreCase(stationId2)) {
                    cntSame++;

                    if(tempList.get(n).stat == 2) cntEmpty++;
                    else if(tempList.get(n).stat == 3) cntCharging++;

                    tempList.remove(n);
                }
            }

            tempList.get(m).setCntCharger(cntSame);
            tempList.get(m).setCntOpen(cntEmpty);
            tempList.get(m).setCntCharging(cntCharging);

            evSimpleList.add(new MultiTypeEvItem(tempList.get(m), VIEW_COLLAPSED));
        }

        setEvStationPagination(evSimpleList);
        //evListAdapter.submitEvList(evSimpleList);
        tempList.clear();

        callback.onStationsSet(fuelStation.ordinal());
    }


    private void setEvStationPagination(List<MultiTypeEvItem> evStationList) {
        final int stationSize = evStationList.size();
        int index = 0;
        int PAGINATION = 20;
        for(int i = 0; i < stationSize; i += PAGINATION) {
            evStationPagerList.add(index, evStationList.subList(i, Math.min(stationSize, i + PAGINATION)));
            index++;
        }

        lastPage = index - 1;
        evSimpleList = new ArrayList<>();
        evSimpleList.addAll(evStationPagerList.get(page));
        evListAdapter.submitEvList(evSimpleList);
        isScrollable = true;
    }

    private void setHydroStations() {
        try {
            hydroAdapter.setHydroStationList(hydroList);
            binding.recyclerStation.setAdapter(hydroAdapter);
            callback.onStationsSet(fuelStation.ordinal());
        } catch(NullPointerException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    public void setHydroInfoArray(SparseArray<StationHydroInfoRunnable.HydroInfoModel> sparseArray) {
        try {
            for(int i = 0; i < sparseArray.size(); i++) {
                hydroAdapter.notifyItemChanged(sparseArray.keyAt(i), sparseArray.valueAt(i));
            }
        } catch(NullPointerException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    public void onStationFabClick(boolean bStnOrder) {
        gasStationList = gasListAdapter.sortStationList(bStnOrder);
        gasListAdapter.submitGasStationList(gasStationList);
    }

    public void setRecyclerStationViewScroll() {
         binding.recyclerStation.smoothScrollToPosition(0);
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

                if (isScrollable && (firstVisibleProductPosition + visiblePostCount >= (totalPostCount))) {
                    isScrollable = false;
                    if(page < lastPage) {
                        page++;
                        log.i("pagination: %s", page);
                        evSimpleList.addAll(evStationPagerList.get(page));
                        evListAdapter.submitEvList(evSimpleList);
                        isScrollable = true;
                    }
                }
            }
        }

    };

}
