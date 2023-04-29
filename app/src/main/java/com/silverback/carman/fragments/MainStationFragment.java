package com.silverback.carman.fragments;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.silverback.carman.R;
import com.silverback.carman.adapters.StationEvAdapter;
import com.silverback.carman.adapters.StationGasAdapter;
import com.silverback.carman.adapters.StationHydroAdapter;
import com.silverback.carman.databinding.FragmentMainStationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.views.ProgressButton;

import java.util.List;

public class MainStationFragment extends Fragment implements
        StationGasAdapter.OnGasItemClickCallback,
        StationEvAdapter.OnEvItemClickListener,
        StationHydroAdapter.OnHydroItemClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainStationFragment.class);

    private FragmentMainStationBinding binding;
    private List<ProgressButton> progbtnList;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentMainStationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onEvExpandIconClicked(String name, int position, int count) {

    }

    @Override
    public void onEvItemClicked(int position) {

    }

    @Override
    public void onGasItemClicked(int pos) {

    }

    @Override
    public void onHydroItemClicked(int position) {

    }

}
