package com.silverback.carman.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.DocumentSnapshot;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.databinding.FragmentMainContentBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

public class MainContentFragment extends Fragment implements MainContentFeedAdapter.MainContentAdapterListener{

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFragment.class);

    private Context context;
    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private int autoId;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) this.autoId = getArguments().getInt("autoId", -1);
        mAdapter = new MainContentFeedAdapter(requireActivity(), this);
        mAdapter.setAutoId(autoId);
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

    }

    @Override
    public void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position) {

    }

    @Override
    public void onClickFooterItem(MainActivity.FooterItem item) {

    }
}
