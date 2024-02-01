package com.silverback.carman.adapters;

import android.graphics.Color;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.PropertyName;
import com.silverback.carman.R;
import com.silverback.carman.database.FavProviderEntity;
import com.silverback.carman.databinding.CardviewSettingFavoriteBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.ItemTouchHelperCallback;

import java.util.Collections;
import java.util.List;


public class SettingFavoriteAdapter extends RecyclerView.Adapter<SettingFavoriteAdapter.ViewHolder>
        implements ItemTouchHelperCallback.RecyclerItemMoveListener {

    private final List<FavProviderEntity> favoriteList;
    private final SparseArray<DocumentSnapshot> sparseSnapshotArray;
    private final OnFavoriteAdapterListener mListener;
    private ViewGroup parent;
    private final int category;
    private boolean isFirstClick;


    public interface OnFavoriteAdapterListener {
        void setFirstPlaceholder(int category, String stnId);
        void deleteFavorite(int cqtegory, int position);
        void onFavItemClick();
    }

    public SettingFavoriteAdapter(int category, List<FavProviderEntity> favoriteList,
                                  SparseArray<DocumentSnapshot> snapshotArray,
                                  OnFavoriteAdapterListener listener) {
        mListener = listener;
        this.category = category;
        this.favoriteList = favoriteList;
        this.sparseSnapshotArray = snapshotArray;
        this.isFirstClick = true;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CardviewSettingFavoriteBinding binding;
        ViewHolder(View view) {
            super(view);
            binding = CardviewSettingFavoriteBinding.bind(view);
        }

        void bindToFavorite(FavProviderEntity favorite) {
            binding.tvProviderName.setText(favorite.stationName);
            binding.tvProviderAddrs.setText(favorite.addrsNew);
            if(favorite.company != null) {
                int imgResource = getGasStationImage(favorite.company);
                if (imgResource != -1) binding.imgLogo.setImageResource(imgResource);
            }
        }

        void bindToEval(DocumentSnapshot snapshot) {
            if(!snapshot.exists()) return;
            EvaluateFavStation eval = snapshot.toObject(EvaluateFavStation.class);
            if(eval != null) {
                long favNum = eval.favoriteNum;
                binding.tvValueRegisterFavorite.setText(String.valueOf(favNum));

                long evalNum = eval.evalNum;
                long evalSum = eval.evalSum;
                if(evalNum == 0) return;
                float rating = (float)(evalSum / evalNum);
                binding.rbFavorite.setStepSize(0.5f);
                binding.rbFavorite.setRating(rating);
            }
        }

        int getGasStationImage(String name) {
            int resId = -1;
            switch (name) {
                case "SKE" -> resId = R.drawable.logo_sk;
                case "GSC" -> resId = R.drawable.logo_gs;
                case "HDO" -> resId = R.drawable.logo_hyundai;
                case "SOL" -> resId = R.drawable.logo_soil;
                case "RTO" -> resId = R.drawable.logo_pb;
                case "RTX" -> resId = R.drawable.logo_express;
                case "NHO" -> resId = R.drawable.logo_nonghyup;
                case "E1G" -> resId = R.drawable.logo_e1g;
                case "SKG" -> resId = R.drawable.logo_skg;
                case "ETC" -> resId = R.drawable.logo_anonym;
                default -> {}
            }
            return resId;
        }
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.parent = parent;
        CardView cardView = (CardView)LayoutInflater.from(parent.getContext())
                .inflate(R.layout.cardview_setting_favorite, parent, false);

        return new ViewHolder(cardView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.itemView.setOnClickListener(v -> {
            if(isFirstClick) mListener.onFavItemClick();
            isFirstClick = false;
        });

        final FavProviderEntity provider = favoriteList.get(position);
        holder.bindToFavorite(provider);

        if(sparseSnapshotArray.size() > 0 && sparseSnapshotArray.get(position) != null)
            holder.bindToEval(sparseSnapshotArray.get(position));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (position == 0) holder.itemView.setBackgroundColor(Color.parseColor("#B0C4DE"));
        else holder.itemView.setBackgroundColor(Color.WHITE);
        
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            for(Object obj : payloads) {
                DocumentSnapshot snapshot = (DocumentSnapshot) obj;
                if(sparseSnapshotArray.size() > 0 && sparseSnapshotArray.get(position) != null) {
                    holder.bindToEval(snapshot);
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return favoriteList.size();
    }

    @Override
    public void onDragItem(int from, int to) {
        DocumentSnapshot fromSnapshot;
        DocumentSnapshot toSnapshot;

        if (from < to) {
            fromSnapshot = sparseSnapshotArray.get(from);
            toSnapshot = sparseSnapshotArray.get(to);
            sparseSnapshotArray.remove(from);
            sparseSnapshotArray.remove(to);

            for (int i = from; i < to; i++) {
                Collections.swap(favoriteList, i, i + 1);
                if(fromSnapshot != null) sparseSnapshotArray.put(to, fromSnapshot);
                if(toSnapshot != null) sparseSnapshotArray.put(from, toSnapshot);
            }

        } else {
            fromSnapshot = sparseSnapshotArray.get(from);
            toSnapshot = sparseSnapshotArray.get(to);
            sparseSnapshotArray.remove(from);
            sparseSnapshotArray.remove(to);

            for (int i = from; i > to; i--) {
                Collections.swap(favoriteList, i, i - 1);
                if(fromSnapshot != null) sparseSnapshotArray.put(to, fromSnapshot);
                if(toSnapshot != null) sparseSnapshotArray.put(from, toSnapshot);
            }
        }

        notifyItemMoved(from, to);
        notifyItemChanged(from, toSnapshot);
        notifyItemChanged(to, fromSnapshot);

        if(to == 0) {
            mListener.setFirstPlaceholder(Constants.GAS, favoriteList.get(to).stationId);
        }
    }

    @Override
    public void onDeleteItem(final int pos) {
        String name = favoriteList.get(pos).stationName;
        String msg = (category == 0)
                ? parent.getContext().getString(R.string.pref_msg_delete_gas)
                : parent.getContext().getString(R.string.pref_msg_delete_service);

        Snackbar snackbar = Snackbar.make(parent, String.format(msg, name), Snackbar.LENGTH_SHORT);
        snackbar.setAction(parent.getContext().getString(R.string.delete), v -> {
            mListener.deleteFavorite(category, pos);
            snackbar.dismiss();

        }).addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar snackkbar, int event) {
                if(event == Snackbar.Callback.DISMISS_EVENT_TIMEOUT) {
                    notifyItemChanged(pos);
                }
            }
        });

        snackbar.show();
    }


    public void addSparseSnapshotArray(int position, DocumentSnapshot snapshot) {
        sparseSnapshotArray.put(position, snapshot);
    }

    public static class EvaluateFavStation {
        @PropertyName("eval_num")
        public long evalNum;
        @PropertyName("eval_sum")
        public long evalSum;
        @PropertyName("favorite_num")
        public long favoriteNum;

        public EvaluateFavStation() {}
    }
}
