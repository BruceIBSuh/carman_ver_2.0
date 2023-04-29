package com.silverback.carman.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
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

public class MainContentFragment extends Fragment implements MainContentFeedAdapter.MainContentAdapterListener{

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFragment.class);

    private Context context;
    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private NavController navController;
    private int autoId, userId;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) this.autoId = getArguments().getInt("autoId", -1);
        mAdapter = new MainContentFeedAdapter(requireActivity(), this);
        mAdapter.setAutoId(autoId);

        /*
        NavHostFragment navHost = (NavHostFragment)requireActivity()
                .getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if(navHost != null) navController = navHost.getNavController();
        */
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentMainContentBinding.inflate(inflater, container, false);
        final int divColor = ContextCompat.getColor(container.getContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAIN, 0, divColor);

        binding.recyclerContent.addItemDecoration(divider);
        binding.recyclerContent.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.recyclerContent.setAdapter(mAdapter);

        return binding.getRoot();
    }


    @Override
    public void onClickPostingIcon(int category) {
        log.i("onClickPostingIcon");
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
}
