package com.silverback.carman.fragments;


import android.os.Bundle;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.adapters.SettingFavoriteAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.databinding.SettingFragmentFavoriteBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.utils.ItemTouchHelperCallback;

import java.util.List;

public class SettingFavListFragment extends Fragment implements
        SettingFavoriteAdapter.OnFavoriteAdapterListener {

    private SettingFragmentFavoriteBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private FavoriteGeofenceHelper geofenceHelper;
    private SettingFavoriteAdapter mAdapter;
    private SparseArray<DocumentSnapshot> sparseSnapshotArray;
    private List<FavProviderEntity> favList;
    private int category;

    @Keep
    public SettingFavListFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        firestore = FirebaseFirestore.getInstance();
        sparseSnapshotArray = new SparseArray<>();

        if(getArguments() != null) {
            this.category = getArguments().getInt("category");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = SettingFragmentFavoriteBinding.inflate(LayoutInflater.from(getContext()), container, false);
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        binding.recyclerFavorite.setLayoutManager(layoutManager);

        mRoom.favoriteModel().queryFavProviders(category).observe(getViewLifecycleOwner(), favList -> {
            this.favList = favList;
            int view = (favList.size() == 0)? 0 : 1;
            binding.viewswitcher.setDisplayedChild(view);
            if(favList.size() > 0) binding.imgviewGuide.setVisibility(View.VISIBLE);

            if(view == 0) {
                String emptyMsg = (category == Constants.GAS) ?
                        getString(R.string.setting_fav_gas) :
                        getString(R.string.setting_fav_svc);
                binding.tvEmptyFav.setText(emptyMsg);
                return;
            }

            mAdapter = new SettingFavoriteAdapter(category, favList, sparseSnapshotArray, this);
            ItemTouchHelperCallback callback = new ItemTouchHelperCallback(getContext(), mAdapter);
            ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
            itemTouchHelper.attachToRecyclerView(binding.recyclerFavorite);
            binding.recyclerFavorite.setAdapter(mAdapter);
            binding.recyclerFavorite.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                    super.onScrollStateChanged(recyclerView, newState);
                    binding.imgviewGuide.setVisibility(View.GONE);
                }
            });

            final String colName = (category == Constants.GAS) ? "gas_eval" : "svc_eval";
            for(int i = 0; i < favList.size(); i++) {
                final int pos = i;
                final String stnId = favList.get(pos).stationId;

                firestore.collection(colName).document(stnId).get().addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        DocumentSnapshot snapshot = task.getResult();
                        if(snapshot != null && snapshot.exists()) {
                            mAdapter.addSparseSnapshotArray(pos, snapshot);
                            mAdapter.notifyItemChanged(pos, snapshot);
                        }
                    }
                });
            }
        });

        return binding.getRoot();
    }


    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {}
            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if(menuItem.getItemId() == android.R.id.home) {
                    if(mAdapter != null) {
                        int position = 0;
                        for(FavProviderEntity entity : favList) {
                            entity.placeHolder = position;
                            position++;
                        }
                        mRoom.favoriteModel().updatePlaceHolder(favList);
                    }
                }
                return false;
            }
            @Override
            public void onPrepareMenu(@NonNull Menu menu) {}

        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onFavItemClick() {
        binding.imgviewGuide.setVisibility(View.GONE);
    }

    @Override
    public void setFirstPlaceholder(int category, String stnId) {}

    @Override
    public void deleteFavorite(int category, int position) {
        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
        String stationId = favList.get(position).stationId;
        geofenceHelper.removeFavoriteGeofence(stationId);

        mRoom.favoriteModel().deleteProvider(favList.get(position));
        favList.remove(position);
        mAdapter.notifyItemRemoved(position);
    }


}
