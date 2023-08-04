package com.silverback.carman.fragments;

import static com.silverback.carman.adapters.StationEvAdapter.VIEW_COLLAPSED;
import static com.silverback.carman.adapters.StationEvAdapter.VIEW_EXPANDED;

import android.content.Intent;
import android.os.Bundle;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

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
        StationGasAdapter.OnGasAdapterListener,
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener {

    public static final String regexEvName = "\\d*\\([\\w\\s]*\\)";



    public enum FuelStation { GAS, SERVICE, EV, HYDRO }
    private final OnStationFragmentCallback callback;

    private FragmentMainStationBinding binding;
    private StationGasAdapter gasListAdapter;
    private StationEvAdapter evListAdapter;
    private StationHydroAdapter hydroAdapter;

    private List<StationGasRunnable.Item> gasStationList;
    private List<StationEvRunnable.Item> evStationList;
    private List<StationEvRunnable.Item> evFullList;
    private List<MultiTypeEvItem> evSimpleList;
    private List<StationHydroRunnable.HydroStationObj> hydroList;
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

    public MainStationFragment(OnStationFragmentCallback callback) {
        this.callback = callback;
    }

    public void setGasStationAdapter(StationGasAdapter gasAdapter) {
        this.gasListAdapter = gasAdapter;
    }

    public void setGasStationList(List<StationGasRunnable.Item> gasStationList, int btnId) {
        this.gasStationList = gasStationList;
        this.progbtnId = btnId;
        gasListAdapter = new StationGasAdapter(this);
    }

    public void setEvStationList(List<StationEvRunnable.Item> evStationList, int btnId) {
        this.evStationList = evStationList;
        this.progbtnId = btnId;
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
        gasStationList = new ArrayList<>();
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

        final FuelStation station = FuelStation.values()[progbtnId];
        switch(station) {
            case GAS:
                setGasStations();
                break;

            case EV:
                setEvStations();
                break;

            case HYDRO:
                setHydroStations();
                break;

            default:break;
        }
        return binding.getRoot();
    }

    @Override
    public void onPause() {
        super.onPause();
        if(gasStationList != null) gasStationList.clear();
        if(evStationList != null) evStationList.clear();
        if(hydroList != null) hydroList.clear();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onGasItemClicked(int logo, StationGasRunnable.Item gasStationInfo) {
        Intent gasIntent = new Intent(requireActivity(), StationMapActivity.class);
        gasIntent.putExtra("logo", logo);
        gasIntent.putExtra("station", FuelStation.GAS.ordinal());
        gasIntent.putExtra("gasInfo", gasStationInfo);
        startActivity(gasIntent);
    }

    @Override
    public void onEvItemClicked(int position) {
        Intent evIntent = new Intent(getActivity(), StationMapActivity.class);
        evIntent.putExtra("station", FuelStation.EV.ordinal());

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
    public void onEvExpandIconClicked(String name, int position, int count) {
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
            String name2 = evFullList.get(i).statNm.replaceAll(regexEvName, "");
            if(name.matches(name2)) {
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
        hydroIntent.putExtra("station", FuelStation.HYDRO.ordinal());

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
        callback.onStationsSet(FuelStation.GAS.ordinal());
    }
    public void setGasStationFacility(SparseArray<StationInfoRunnable.Info> sparseInfoArray) {
        gasListAdapter.notifyItemRangeChanged(0, sparseInfoArray.size(), sparseInfoArray);
    }

    private void setEvStations() {
        evFullList.clear();
        evSimpleList.clear();
        evFullList.addAll(evStationList);

        List<StationEvRunnable.Item> tempList = new ArrayList<>(evStationList);
        for(int m = 0; m < tempList.size(); m++) {
            String name = tempList.get(m).statNm.replaceAll(regexEvName, "");
            int cntSame = 1;
            int cntEmpty = 0;
            int cntCharging = 0;

            if(tempList.get(m).stat == 2) cntEmpty++;
            else if(tempList.get(m).stat == 3) cntCharging++;

            for(int n = tempList.size() - 1; n > m; n-- ) {
                String name2 = tempList.get(n).statNm.replaceAll(regexEvName, "");
                if(name.matches(name2)) {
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

        binding.recyclerStation.setHasFixedSize(true);
        binding.recyclerStation.setAdapter(evListAdapter);
        evListAdapter.submitEvList(evSimpleList);
        tempList.clear();
        callback.onStationsSet(FuelStation.EV.ordinal());
    }

    private void setHydroStations() {
        hydroAdapter.setHydroStationList(hydroList);
        binding.recyclerStation.setAdapter(hydroAdapter);
        callback.onStationsSet(FuelStation.HYDRO.ordinal());
    }

    public void onStationFabClick(boolean bStnOrder) {
        gasStationList = gasListAdapter.sortStationList(bStnOrder);
        gasListAdapter.submitGasStationList(gasStationList);
    }

    public void setRecyclerStationViewScroll() {
         binding.recyclerStation.smoothScrollToPosition(0);
    }
}
