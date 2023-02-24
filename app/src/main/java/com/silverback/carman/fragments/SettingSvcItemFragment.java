package com.silverback.carman.fragments;


import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.SettingSvcItemAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.SettingFragmentChklstBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.ItemTouchHelperCallback;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Objects;

public class SettingSvcItemFragment extends Fragment implements
        SettingSvcItemAdapter.OnServiceItemAdapterCallback {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(SettingSvcItemFragment.class);

    // Objects
    private SettingFragmentChklstBinding binding;
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentModel;
    private SharedPreferences mSettings;
    private SettingSvcItemAdapter mAdapter;
    private SettingSvcItemDlgFragment dlgFragment;
    private JSONArray jsonSvcItemArray;

    public SettingSvcItemFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Indicate the fragment has the option menu, invoking onCreateOptionsMenu()
        requireActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);


        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        dlgFragment = new SettingSvcItemDlgFragment();

        String json = mSettings.getString(Constants.SERVICE_ITEMS, null);
        String mileage = mSettings.getString(Constants.AVERAGE, "10,000");
        //int average = Integer.parseInt(Objects.requireNonNull(mSettings.getString(Constants.AVERAGE, "10000")));
        int average = Integer.parseInt(Objects.requireNonNull(mileage).replace(",", ""));
        try {
            jsonSvcItemArray = new JSONArray(json);
            mAdapter = new SettingSvcItemAdapter(jsonSvcItemArray, average, this);
        } catch(JSONException e) { e.printStackTrace();}

        // ViewModel to share data b/w SettingServiceItemFragment and SettingSvcItemDlgFragment.
        // SettingServiceDlgFragmnt adds a service item with its mileage and time to check, data of
        // which are passed here using FragmentSharedModel as the type of List<String>
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        //View localView = inflater.inflate(R.layout.setting_fragment_chklst, container, false);
        binding = SettingFragmentChklstBinding.inflate(inflater, container, false);
        ///recyclerView = localView.findViewById(R.id.recycler_chklist);
        binding.recyclerChklist.setHasFixedSize(true);
        binding.recyclerChklist.setLayoutManager(new LinearLayoutManager(getActivity()));

        ItemTouchHelperCallback callback = new ItemTouchHelperCallback(getContext(), mAdapter);
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
        itemTouchHelper.attachToRecyclerView(binding.recyclerChklist);

        binding.recyclerChklist.setAdapter(mAdapter);

        return binding.getRoot();
    }

    @Override
    public void onPause() {
        super.onPause();
        if(fragmentModel != null) fragmentModel = null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.options_setting_svcitem, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if (menuItem.getItemId() == android.R.id.home) {
                    mSettings.edit().putString(Constants.SERVICE_ITEMS, jsonSvcItemArray.toString()).apply();
                    return true;

                } else if (menuItem.getItemId() == R.id.action_add_user) {
                    dlgFragment.show(getChildFragmentManager(), null);
                    // FragmentResult API to communicate b/w fragment and child fragment.
                    getChildFragmentManager().setFragmentResultListener("serviceItem",
                            getViewLifecycleOwner(), (requestKey, result) -> {
                                if (requestKey.matches("serviceItem")) addNewItem(result);
                            });

                    return true;
                }

                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void dragServiceItem(int from, int to) {
        JSONObject fromObject = jsonSvcItemArray.optJSONObject(from);
        JSONObject toObject = jsonSvcItemArray.optJSONObject(to);
        try {
            jsonSvcItemArray.put(from, toObject);
            jsonSvcItemArray.put(to, fromObject);
            mAdapter.notifyItemMoved(from, to);
            // Partial binding to change the index number ahead of each item when dragging the item.
            // notifyItemRangeChanged(int start, int count, Object payload)
            mAdapter.notifyItemRangeChanged(Math.min(from, to), Math.abs(from - to) + 1, true);

        } catch(JSONException e) { e.printStackTrace(); }
    }

    @Override
    public void delServiceItem(int position) {
        // Check if any maintenance history exists with this item.
        String itemName = jsonSvcItemArray.optJSONObject(position).optString("name");
        int itemId = mRoom.servicedItemModel().queryServicedItemByName(itemName);

        // Split the Snackbar message according to whehter the history exists or not.
        String warning = (itemId > 0)
                ? getString(R.string.pref_snackbar_delete_history)
                :getString(R.string.pref_snackbar_delete_no_history);

        // Set Snackbar action to remove the item from the list and the adapter should be rebound
        // when clicking the confirm.
        Snackbar snackbar = Snackbar.make(binding.recyclerChklist, warning, Snackbar.LENGTH_LONG);
        snackbar.setAction("REMOVE", v -> {
            jsonSvcItemArray.remove(position);
            mAdapter.notifyItemRemoved(position);
            mAdapter.notifyItemRangeChanged(position, jsonSvcItemArray.length() - position, true);
            snackbar.dismiss();

        }).addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar snackkbar, int event) {
                if(event == Snackbar.Callback.DISMISS_EVENT_TIMEOUT) {
                    mAdapter.notifyItemChanged(position);
                }
            }
        });

        snackbar.show();


    }

    @Override
    public void changeServicePeriod(int position, SparseArray<String> sparseArray) {
        String mileage = sparseArray.valueAt(0);
        String month = sparseArray.valueAt(1);
        try {
            jsonSvcItemArray.getJSONObject(position).put("mileage", mileage);
            jsonSvcItemArray.getJSONObject(position).put("month", month);

        } catch(JSONException e) {e.printStackTrace();}
    }

    private void addNewItem(Bundle result) {
        String itemName = result.getString("name");
        int mileage = result.getInt("mileage");
        int month = result.getInt("month");
        log.i("add an item: %s, %s, %s", itemName, mileage, month);
        boolean isItemExist = false;

        try {
            for (int i = 0; i < jsonSvcItemArray.length(); i++) {
                String name = jsonSvcItemArray.optJSONObject(i).getString("name");
                assert itemName != null;
                isItemExist = itemName.matches(name);
                if(isItemExist) break;
            }

            if(!isItemExist) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("name", itemName);
                jsonObject.put("mileage", mileage);
                jsonObject.put("month", month);
                jsonSvcItemArray.put(jsonObject);

                binding.recyclerChklist.scrollToPosition(jsonSvcItemArray.length() - 1);
                mAdapter.notifyItemChanged(mAdapter.getItemCount());

            } else {
                String msg = getString(R.string.pref_snackbar_msg);
                Snackbar snackbar = Snackbar.make(binding.recyclerChklist, msg, Snackbar.LENGTH_SHORT);
                TextView tvMessage = snackbar.getView().findViewById(com.google.android.material.R.id.snackbar_text);
                tvMessage.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                snackbar.show();
            }

        } catch (JSONException | NullPointerException e) { e.printStackTrace(); }
    }
}
