package com.silverback.carman.fragments;


import android.os.Bundle;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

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
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationFavTask;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.FavoriteGeofenceHelper;
import com.silverback.carman.utils.ItemTouchHelperCallback;

import java.util.List;

/**
 * This fragment is to show favorite gas statoins which are retrieved from the room db and passed
 * to SettingFavoriteAdapter extending RecyclerView.Adapter.
 *
 * Drag and drop action is set to the RecyclerView using ItemTouchHelperCallback, the util class
 * extending ItemTouchHelper.Callback, which defines the interface of RecyclerItemMoveListener when
 * an item is moving up and down or deleted by dragging and drop.
 *
 * The callbacks of the interface are overrided in SettingFavoriteAdapter, invoking onDragItem() and
 * onDeleteItem(), notify the adapter of which item moves up and down or is deleted. The adapter, in
 * turn, notifies this fragment of initiating StationFavTask to get the price data or
 */
public class SettingFavListFragment extends Fragment implements
        SettingFavoriteAdapter.OnFavoriteAdapterListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingFavListFragment.class);

    private SettingFragmentFavoriteBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseFirestore firestore;
    private FavoriteGeofenceHelper geofenceHelper;
    private SettingFavoriteAdapter mAdapter;
    private SparseArray<DocumentSnapshot> sparseSnapshotArray;
    private StationFavTask favStationTask;
    private List<FavProviderEntity> favList;
    private int category;

    public SettingFavListFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //setHasOptionsMenu(true);

        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        firestore = FirebaseFirestore.getInstance();
        sparseSnapshotArray = new SparseArray<>();

        if(getArguments() != null) {
            log.i("category: %s", getArguments().getInt("category"));
            this.category = getArguments().getInt("category");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = SettingFragmentFavoriteBinding.inflate(LayoutInflater.from(getContext()), container, false);
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        binding.recyclerFavorite.setLayoutManager(layoutManager);

        // Query the favorite gas stations from FavProviderEntity
        mRoom.favoriteModel().queryFavProviders(category).observe(getViewLifecycleOwner(), favList -> {
            this.favList = favList;
            int view = (favList.size() == 0)? 0 : 1;
            binding.viewswitcher.setDisplayedChild(view);

            if(view == 0) {
                String emptyMsg = (category == Constants.GAS) ?
                        getString(R.string.setting_fav_gas) :
                        getString(R.string.setting_fav_svc);
                binding.tvEmptyFav.setText(emptyMsg);
                return;
            }

            mAdapter = new SettingFavoriteAdapter(favList, sparseSnapshotArray, this);
            ItemTouchHelperCallback callback = new ItemTouchHelperCallback(getContext(), mAdapter);
            ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
            itemTouchHelper.attachToRecyclerView(binding.recyclerFavorite);
            binding.recyclerFavorite.setAdapter(mAdapter);

            // Retrieve the evaluation of favroite stations from Firestore, put it to the SparseArray,
            // then make the partial binding of the recyclerview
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
        if(favStationTask != null) favStationTask = null;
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
                    // Update the placeholder in FavProviderEntity accroding to the position of
                    // the edited fasvorte list.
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



    // To make onOptionsItemSelected() working in Fragment,  setHasOptionsMenu defined in onCreate()
    // is set to true and the return value must be true. This callback concurrently invokes the same
    // method defined in the parent Activity, in which the return value must be false in order to
    // prevent invoking sequentially.
    /*
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem menuItem) {
        if(menuItem.getItemId() == android.R.id.home) {
            // Update the placeholder in FavProviderEntity accroding to the position of
            // the edited fasvorte list.
            if(mAdapter != null) {
                int position = 0;
                for(FavProviderEntity entity : favList) {
                    entity.placeHolder = position;
                    position++;
                }

                mRoom.favoriteModel().updatePlaceHolder(favList);
            }
        }

        return true;
    }

     */

    // If an item moves up to the first placeholder, initiate the task to fetch the price data from
    // the Opinet server and save it in the cache storage.
    @Override
    public void setFirstPlaceholder(int category, String stnId) {
        if(category == Constants.GAS && !stnId.isEmpty()) {
            log.i("The favorite changed: %s", stnId);
            //favStationTaskk = ThreadManager.startFavoritePriceTask(getContext(), null, stnId, true);
        }
    }

    @Override
    public void deleteFavorite(int category, int position) {
        // Remove the favorite from Geofence
        if(geofenceHelper == null) geofenceHelper = new FavoriteGeofenceHelper(requireContext());
        String stationId = favList.get(position).stationId;
        geofenceHelper.removeFavoriteGeofence(stationId);

        // Delete the favorite station from the favorite list in the room.
        mRoom.favoriteModel().deleteProvider(favList.get(position));
        favList.remove(position);
        mAdapter.notifyItemRemoved(position);
    }
}
