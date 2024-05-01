package com.silverback.carman.fragments;


import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.silverback.carman.R;
import com.silverback.carman.adapters.SettingSvcItemAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.SettingFragmentChklstBinding;
import com.silverback.carman.dialogs.SettingServiceItemDialog;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.ItemTouchHelperCallback;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Objects;

public class SettingSvcItemFragment extends Fragment implements
        SettingSvcItemAdapter.OnServiceItemAdapterCallback {

    private SettingFragmentChklstBinding binding;
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentModel;
    private SharedPreferences mSettings;
    private SettingSvcItemAdapter mAdapter;
    private SettingServiceItemDialog dlgFragment;
    private JSONArray jsonSvcItemArray;

    @Keep
    public SettingSvcItemFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);



        mRoom = CarmanDatabase.getDatabaseInstance(getContext());
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());

        String json = mSettings.getString(Constants.SERVICE_ITEMS, null);
        String mileage = mSettings.getString(Constants.AVERAGE, "10,000");
        int average = Integer.parseInt(Objects.requireNonNull(mileage).replace(",", ""));
        try {
            jsonSvcItemArray = new JSONArray(json);
            mAdapter = new SettingSvcItemAdapter(jsonSvcItemArray, average, this);
        } catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            requireActivity().getWindow().setDecorFitsSystemWindows(false);
        } else requireActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        binding = SettingFragmentChklstBinding.inflate(inflater, container, false);
        binding.recyclerChklist.setHasFixedSize(true);
        binding.recyclerChklist.setLayoutManager(new LinearLayoutManager(getActivity()));

        ItemTouchHelperCallback callback = new ItemTouchHelperCallback(getContext(), mAdapter);
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
        itemTouchHelper.attachToRecyclerView(binding.recyclerChklist);

        binding.recyclerChklist.setAdapter(mAdapter);
        binding.recyclerChklist.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                binding.imgviewGuide.setVisibility(View.GONE);
            }
        });

        binding.getRoot().setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @NonNull
            @RequiresApi(30)
            @Override
            public WindowInsets onApplyWindowInsets(@NonNull View view, @NonNull WindowInsets windowInsets) {
                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    int imeHeight = windowInsets.getInsets(WindowInsets.Type.ime()).bottom;
                    binding.getRoot().setPadding(0, 0, 0, imeHeight);
                }
                //int topInset = windowInsets.getInsets(WindowInsets.Type.statusBars()).top;

                //int naviHeight = windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                //int bottomInset = (imeHeight == 0)? naviHeight + 100 : imeHeight;


                return windowInsets;
            }
        });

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
                    if(dlgFragment == null)  dlgFragment = new SettingServiceItemDialog();
                    dlgFragment.show(getChildFragmentManager(), null);
                    getChildFragmentManager().setFragmentResultListener("serviceItem",
                            getViewLifecycleOwner(), (requestKey, result) -> {
                                if(!TextUtils.isEmpty(result.getString("name"))) addNewItem(result);
                            });
                    return true;

                } else return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void dragServiceItem(int from, int to) {
        JSONObject fromObject = jsonSvcItemArray.optJSONObject(from);
        JSONObject toObject = jsonSvcItemArray.optJSONObject(to);
        try {
            jsonSvcItemArray.put(from, toObject);
            jsonSvcItemArray.put(to, fromObject);
            mAdapter.notifyItemMoved(from, to);
            mAdapter.notifyItemRangeChanged(Math.min(from, to), Math.abs(from - to) + 1, true);

        } catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    @Override
    public void delServiceItem(int position) {
        String itemName = jsonSvcItemArray.optJSONObject(position).optString("name");
        int itemId = mRoom.servicedItemModel().queryServicedItemByName(itemName);
        String warning = (itemId > 0)
                ? getString(R.string.pref_snackbar_delete_history)
                :getString(R.string.pref_snackbar_delete_no_history);

        Snackbar snackbar = Snackbar.make(binding.recyclerChklist, warning, Snackbar.LENGTH_LONG);
        snackbar.setAction(getString(R.string.delete), v -> {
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
        if(sparseArray == null || sparseArray.size() == 0) return;
        String mileage = sparseArray.valueAt(0);
        String month = sparseArray.valueAt(1);
        try {
            jsonSvcItemArray.getJSONObject(position).put("mileage", mileage);
            jsonSvcItemArray.getJSONObject(position).put("month", month);
        } catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

    }

    private void addNewItem(Bundle result) {
        String newItem = result.getString("name");
        int mileage = result.getInt("mileage");
        int month = result.getInt("month");
        boolean isItemExist = false;

        try {
            for (int i = 0; i < jsonSvcItemArray.length(); i++) {
                String name = jsonSvcItemArray.optJSONObject(i).getString("name");
                assert newItem != null;
                isItemExist = newItem.matches(name);
                if(isItemExist) break;
            }

            if(!isItemExist) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("name", newItem);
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
        } catch (JSONException | NullPointerException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }
}
