package com.silverback.carman.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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
import com.silverback.carman.viewmodels.LocationViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainContentFragment extends Fragment implements MainContentFeedAdapter.MainContentAdapterListener{

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFragment.class);

    private Context context;
    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private NavController navController;
    private LocationViewModel locationViewModel;
    private int autoId, userId;

    public MainContentFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.autoId = getArguments().getInt("autoId", -1);
            log.i("autoId: %s", autoId);
        }

        mAdapter = new MainContentFeedAdapter(requireActivity());
        mAdapter.setAutoId(autoId);
        locationViewModel = new ViewModelProvider(this).get(LocationViewModel.class);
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

    public void updateTotalExpense(int autoId, int totalExpense) {
        log.i("update total expensse:%s, %s", autoId, totalExpense);
        int feed = MainContentFeedAdapter.ContentType.VIEWPAGER_EXPENSE.ordinal();
        mAdapter.notifyItemChanged(feed, totalExpense);
    }

    public void setRecyclerViewScroll() {
        binding.recyclerContent.smoothScrollToPosition(0);
    }


}
