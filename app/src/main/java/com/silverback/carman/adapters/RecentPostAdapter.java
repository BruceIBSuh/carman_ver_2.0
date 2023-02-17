package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.AD_VIEW_TYPE;
import static com.silverback.carman.BoardActivity.CONTENT_VIEW_TYPE;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.collect.Lists;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ItemviewMainRecentPostBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.MultiTypePostingItem;

import java.util.ArrayList;
import java.util.List;

public class RecentPostAdapter extends RecyclerView.Adapter<RecentPostAdapter.ViewHolder> {
    //private static LoggingHelper log = LoggingHelperFactory.create(RecentPostAdapter.class);
    private final QuerySnapshot querySnapshot;

    // Custom ViewHolder
    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemviewMainRecentPostBinding binding;
        public ViewHolder(View view) {
            super(view);
            binding = ItemviewMainRecentPostBinding.bind(view);
        }

        private TextView getTitleView() {
            return binding.tvPostTitle;
        }
        private ImageView getImageAttachView() { return binding.imgAttach; }
    }

    // Constructor
    public RecentPostAdapter(QuerySnapshot querySnapshot) {
        this.querySnapshot = querySnapshot;
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View postView = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.itemview_main_recent_post, parent, false);

        return new ViewHolder(postView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, final int position) {
        //log.i("position:%d, %s", position, titleList.get(position));
        DocumentSnapshot snapshot = querySnapshot.getDocuments().get(position);
        holder.getTitleView().setText(snapshot.getString("post_title"));
        if(snapshot.get("post_images") != null) {
            holder.getImageAttachView().setVisibility(View.VISIBLE);
        } else holder.getImageAttachView().setVisibility(View.INVISIBLE);
    }

    @Override
    public int getItemCount() {
        return querySnapshot.size();
    }
}