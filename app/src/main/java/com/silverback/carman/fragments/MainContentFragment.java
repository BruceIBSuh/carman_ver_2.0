package com.silverback.carman.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.DocumentSnapshot;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.databinding.FragmentMainContentBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;

public class MainContentFragment extends Fragment {// implements MainContentFeedAdapter.MainContentAdapterListener{

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFragment.class);

    private Context context;
    private NavController navController;
    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private LocationViewModel locationViewModel;
    private FragmentSharedModel fragmentSharedModel;
    private int autoId, userId;
    private boolean isAnimActive; // Total number animation control

    public MainContentFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.autoId = getArguments().getInt("autoId", -1);
            this.isAnimActive = getArguments().getBoolean("isAnimActive", true);
        }
        mAdapter = new MainContentFeedAdapter(requireActivity(), this);
        mAdapter.setExpenseFeedParams(autoId);

        locationViewModel = new ViewModelProvider(this).get(LocationViewModel.class);
        fragmentSharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        fragmentSharedModel.getMainAnimActive().setValue(isAnimActive);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentMainContentBinding.inflate(inflater, container, false);
        final int divColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAIN, 0, divColor);

        binding.recyclerContent.addItemDecoration(divider);
        binding.recyclerContent.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.recyclerContent.setAdapter(mAdapter);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        locationViewModel.getLocation().observe(getViewLifecycleOwner(), location -> {
            log.i("location: %s", location);
        });

    }

    @Override
    public void onPause() {
        super.onPause();

    }

    /*
    @Override
    public void onClickPostingIcon(int category) {
        Intent boardIntent = new Intent(requireActivity(), BoardActivity.class);
        boardIntent.putExtra("category", category);
        startActivity(boardIntent);

    }


    @Override
    public void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position) {
        Bundle args = new Bundle();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);
        assert toObject != null;
        args.putBoolean("isReadMode", true);
        args.putParcelable("postingObj", toObject);
        args.putInt("tabPage", category);
        args.putInt("position", position);
        args.putString("documentId", snapshot.getId());

        Intent postIntent = new Intent(requireActivity(), BoardActivity.class);
        postIntent.putExtras(args);
        startActivity(postIntent);
    }



    @Override
    public void onClickFooterItem(MainActivity.FooterItem item) {

    }

     */

    //public void updateExpenseFeed(int autoId) {
    public void updateExpenseFeed(int autoId) {
        log.i("update expense feed: %s", autoId);
        fragmentSharedModel.getTotalExpense().setValue(autoId);
        //int position = MainContentFeedAdapter.ContentType.VIEWPAGER_EXPENSE.ordinal();
        //mAdapter.notifyItemChanged(position, autoId);
        //mAdapter.updateMainExepensePager(autoId);
    }

    public void setRecyclerViewScroll() {
        binding.recyclerContent.smoothScrollToPosition(0);
    }

}
