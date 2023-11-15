package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.silverback.carman.R;
import com.silverback.carman.adapters.FavoriteListAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.databinding.DialogFavoriteListBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.FragmentSharedModel;

public class ExpenseFavoriteDialog extends DialogFragment {

    private DialogFavoriteListBinding binding;
    private FavoriteListAdapter mAdapter;
    private CarmanDatabase mDB;
    private FragmentSharedModel fragmentModel;

    private String title;
    private int category;

    private ExpenseFavoriteDialog() {}
    private static class LazyHolder {
        static final ExpenseFavoriteDialog INSTANCE = new ExpenseFavoriteDialog();
    }

    public static ExpenseFavoriteDialog newInstance(String title, int category) {
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putInt("category", category);
        LazyHolder.INSTANCE.setArguments(args);
        return LazyHolder.INSTANCE;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mDB = CarmanDatabase.getDatabaseInstance(getContext());
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        if (getArguments() != null) {
            title = getArguments().getString("title");
            category = getArguments().getInt("category");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        binding = DialogFavoriteListBinding.inflate(getLayoutInflater());
        binding.tvFavoriteTitle.setText(title);

        mDB.favoriteModel().queryFavProviders(category).observe(this, favStationList -> {
            mAdapter = new FavoriteListAdapter(favStationList);
            binding.lvFavorite.setAdapter(mAdapter);
            binding.lvFavorite.setOnItemClickListener((adapterView, v, pos, id) -> {
                FavProviderEntity entity = (FavProviderEntity)mAdapter.getItem(pos);
                switch(category) {
                    case Constants.GAS:
                        fragmentModel.getFavoriteGasEntity().setValue(entity);
                        break;
                    case Constants.SVC:
                        fragmentModel.getFavoriteSvcEntity().setValue(entity);
                        break;
                }

                dismiss();
            });
        });

        builder.setView(binding.getRoot()).setPositiveButton(
                getString(R.string.btn_cancel), (dialog, which) -> dismiss());
        return builder.create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
