package com.silverback.carman.fragments;


import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.silverback.carman.R;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.databinding.FragmentMainContentBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;

public class MainContentFragment extends Fragment {

    public enum ContentType {
        NOTIFICATION,
        FLIPPER_AD,
        VIEWPAGER_EXPENSE,
        CARLIFE,
        BANNER_AD,
        FOOTER
    }

    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private LocationViewModel locationViewModel;
    private FragmentSharedModel fragmentSharedModel;
    private int autoId;
    private boolean isAnimActive;

    @Keep
    public MainContentFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.autoId = getArguments().getInt("autoId", -1);
            this.isAnimActive = getArguments().getBoolean("isAnimActive", true);
        }

        locationViewModel = new ViewModelProvider(this).get(LocationViewModel.class);
        fragmentSharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        fragmentSharedModel.isMainNumAnimated().setValue(isAnimActive);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentMainContentBinding.inflate(inflater, container, false);
        final int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAIN, 0, divColor);

        mAdapter = new MainContentFeedAdapter(requireActivity(), this);
        mAdapter.setExpenseFeedParams(autoId);

        binding.recyclerContent.addItemDecoration(divider);
        binding.recyclerContent.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.recyclerContent.setAdapter(mAdapter);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        locationViewModel.getLocation().observe(getViewLifecycleOwner(), location -> {});
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    public void updateExpensePagerFeed(int autoId, boolean isNumAnimated) {
        fragmentSharedModel.isMainNumAnimated().setValue(isNumAnimated);
        this.autoId = autoId;

    }

    public void setRecyclerViewScroll() {
        binding.recyclerContent.smoothScrollToPosition(0);
    }

    public MainContentFeedAdapter getContentAdapter() {
        return mAdapter;
    }
}
