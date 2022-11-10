package com.silverback.carman.fragments;


import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.adapters.SettingFavoriteAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.databinding.SettingFragmentFavoriteBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.ItemTouchHelperCallback;

import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 */
public class SettingFavSvcFragment extends Fragment implements
        SettingFavoriteAdapter.OnFavoriteAdapterListener{

    // Constants
    private static final LoggingHelper log = LoggingHelperFactory.create(SettingFavSvcFragment.class);

    // Objects
    private SettingFragmentFavoriteBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private List<FavProviderEntity> favList;
    private SparseArray<DocumentSnapshot> snapshotArray;
    private SettingFavoriteAdapter mAdapter;



    public SettingFavSvcFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        firestore = FirebaseFirestore.getInstance();
        snapshotArray = new SparseArray<>();
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = SettingFragmentFavoriteBinding.inflate(LayoutInflater.from(getContext()), container, false);
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false );

        binding.recyclerFavorite.setLayoutManager(layoutManager);

        // Query the favorite gas stations from FavProviderEntity
        mRoom.favoriteModel().queryFavProviders(Constants.SVC).observe(getViewLifecycleOwner(), favList -> {
            this.favList = favList;
            int view = (favList.size() == 0)? 0 : 1;
            binding.viewswitcher.setDisplayedChild(view);

            if(view == 0) {
                binding.tvEmptyFav.setText(R.string.setting_fav_svc);
                return;
            }

            mAdapter = new SettingFavoriteAdapter(favList, snapshotArray, this);
            ItemTouchHelperCallback callback = new ItemTouchHelperCallback(getContext(), mAdapter);
            ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
            itemTouchHelper.attachToRecyclerView(binding.recyclerFavorite);
            binding.recyclerFavorite.setAdapter(mAdapter);

            // Retrieve the evaluation of favroite stations from Firestore, put it to SparseArray,
            // then make partial binding of recyclerview items.
            for(int i = 0; i < favList.size(); i++) {
                final int pos = i;
                final String stnId = favList.get(pos).stationId;

                firestore.collection("svc_eval").document(stnId).get().addOnCompleteListener(task -> {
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
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if(menuItem.getItemId() == android.R.id.home) {
            // Update the placeholder of the favorite station list.
            if(mAdapter != null) {
                List<FavProviderEntity> favoriteList = mAdapter.getFavoriteList();
                int position = 0;
                for(FavProviderEntity entity : favoriteList) {
                    entity.placeHolder = position;
                    position++;
                }

                mRoom.favoriteModel().updatePlaceHolder(favoriteList);
            }

        }

        return true;
    }


    @Override
    public void setFirstPlaceholder(int category, String svcId) {

    }

    @Override
    public void deleteFavorite(int category, int position) {
        log.i("Listener: delete Favorite - %s", favList.get(position).stationName);
        mRoom.favoriteModel().deleteProvider(favList.get(position));
    }
}
