package com.silverback.carman.fragments;

import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_EXPANDED;

import android.content.Intent;
import android.os.Bundle;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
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
import com.silverback.carman.threads.StationEvRunnable;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationHydroRunnable;
import com.silverback.carman.threads.StationInfoRunnable;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.ArrayList;
import java.util.List;

public class MainStationFragment extends Fragment implements
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener {

    private final OnStationFragmentCallback callback;


    private MainActivity.FuelStation fuelStation;
    private FragmentMainStationBinding binding;
    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;
    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evStationList;
    private List<StationEvRunnable.Item> evFullList;
    private List<MultiTypeEvItem> evSimpleList;
    private List<StationHydroRunnable.HydroStationObj> hydroList;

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
        StationEvRunnable.Item item;
        int viewType;

        public MultiTypeEvItem(StationEvRunnable.Item item, int viewType) {
            this.item = item;
            this.viewType = viewType;
        }

        public int getViewType() { return viewType;}
        public StationEvRunnable.Item getItem() { return item;}
        public String getItemId() { return item.chgerId;}
        public String getStatId() { return item.statId;}
    }

    @Keep
    public MainStationFragment(OnStationFragmentCallback callback) {
        this.callback = callback;
    }

    public void setGasStationAdapter(StationGasAdapter gasAdapter) {
        this.gasListAdapter = gasAdapter;
    }

    public void setGasStationList(List<StationGasRunnable.Item> gasStationList, int btnId) {
        this.gasStationList = gasStationList;
        this.progbtnId = btnId;
    }

    public void setEvStationList(List<StationEvRunnable.Item> evStationList, int btnId) {
        this.evStationList = evStationList;
        this.progbtnId = btnId;
        this.evStationPagerList = new ArrayList<>();
        evListAdapter = new StationEvAdapter(this);
    }

    public void setHydroStationList(List<StationHydroRunnable.HydroStationObj> hydroList, int btnId){
        this.hydroList = hydroList;
        this.progbtnId = btnId;
        hydroAdapter = new StationHydroAdapter(this);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        evFullList = new ArrayList<>();
        evSimpleList = new ArrayList<>();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentMainStationBinding.inflate(inflater, container, false);
        binding.recyclerStation.setVisibility(View.VISIBLE);

        final int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider2 = new RecyclerItemDecoUtil(Constants.DIV_MAIN_STN_HEIGT, 0, divColor);

        binding.recyclerStation.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.addItemDecoration(divider2);
        binding.recyclerStation.setItemAnimator(new DefaultItemAnimator());


        binding.recyclerStation.addOnScrollListener(scrollListener);

        fuelStation = MainActivity.FuelStation.values()[progbtnId];
        switch(fuelStation) {
            case GAS: setGasStations(); break;
            case EV: setEvStations(); break;
            case HYDRO: setHydroStations(); break;
            default:break;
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
        Intent evIntent = new Intent(getActivity(), StationMapActivity.class);
        evIntent.putExtra("station", fuelStation.ordinal());

        Bundle evExtra = new Bundle();
        StationEvRunnable.Item evItem = evSimpleList.get(position).getItem();
        evExtra.putDouble("lat", evItem.lat);
        evExtra.putDouble("lng", evItem.lng);
        evExtra.putString("name", evItem.statNm);
        evExtra.putString("addrs", evItem.addr);
        evExtra.putString("company", evItem.busiNm);
        evExtra.putString("phone", evItem.busiCall);
        evExtra.putBoolean("limitYn", evItem.limitYn);
        evExtra.putString("limitDetail", evItem.limitDetail);
        evExtra.putBoolean("parkingFree", evItem.parkingFree);
        evExtra.putString("useTime", evItem.useTime);
        evExtra.putString("location", evItem.location);

        evIntent.putExtras(evExtra);
        startActivity(evIntent);
    }

    @Override
    public void onEvExpandIconClicked(String stationId, int position, int count) {
        if(prevEvPos != -1) {
            try {
                evSimpleList.subList(prevEvPos + 1, prevEvPos + 1 + prevEvCount).clear();
                evListAdapter.submitEvList(evSimpleList);
            } catch(IndexOutOfBoundsException e) { e.printStackTrace();}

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
        Intent hydroIntent = new Intent(getActivity(), StationMapActivity.class);
        hydroIntent.putExtra("station", fuelStation);

        Bundle hydroBundle = new Bundle();
        StationHydroRunnable.HydroStationObj hydro = hydroList.get(position);
        hydroBundle.putString("name", hydro.name);
        hydroBundle.putString("phone", hydro.phone);
        hydroBundle.putString("addrs", hydro.addrs);
        hydroBundle.putDouble("lat", hydro.lat);
        hydroBundle.putDouble("lng", hydro.lng);
        hydroBundle.putString("bizhour", hydro.bizhour);

        hydroIntent.putExtras(hydroBundle);
        startActivity(hydroIntent);
    }

    private void setGasStations() {
        binding.recyclerStation.setAdapter(gasListAdapter);
        gasListAdapter.submitGasStationList(gasStationList);
        callback.onStationsSet(fuelStation.ordinal());
    }

    public void setGasStationFacility(SparseArray<StationInfoRunnable.Info> sparseInfoArray) {
        gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray);
    }

    private void setEvStations() {

        evFullList.clear();
        evSimpleList.clear();
        evFullList.addAll(evStationList);

        List<StationEvRunnable.Item> tempList = new ArrayList<>(evStationList);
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

        setStationPagination(evSimpleList);
        //evListAdapter.submitEvList(evSimpleList);
        tempList.clear();

        callback.onStationsSet(fuelStation.ordinal());
    }

    private void setStationPagination(List<MultiTypeEvItem> evStationList) {
        final int stationSize = evStationList.size();
        int index = 0;
        int PAGINATION = 20;
        for(int i = 0; i < stationSize; i += PAGINATION) {
            evStationPagerList.add(index, evStationList.subList(i, Math.min(stationSize, i + PAGINATION)));
            index++;
        }

        evSimpleList = new ArrayList<>();
        lastPage = index - 1;
        evSimpleList.addAll(evStationPagerList.get(page));
        evListAdapter.submitEvList(evSimpleList);
        isScrollable = true;
    }

    private void setHydroStations() {
        hydroAdapter.setHydroStationList(hydroList);
        binding.recyclerStation.setAdapter(hydroAdapter);
        callback.onStationsSet(fuelStation.ordinal());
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
                        evSimpleList.addAll(evStationPagerList.get(page));
                        evListAdapter.submitEvList(evSimpleList);
                        isScrollable = true;
                    }
                }
            }
        }

    };

}
