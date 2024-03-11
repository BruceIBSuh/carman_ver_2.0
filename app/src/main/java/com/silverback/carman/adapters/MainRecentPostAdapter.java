package com.silverback.carman.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ItemviewMainRecentPostBinding;

import java.util.List;

public class MainRecentPostAdapter extends RecyclerView.Adapter<MainRecentPostAdapter.ViewHolder> {

    private final QuerySnapshot querySnapshot;
    private final MainContentFeedAdapter.MainContentAdapterListener callback;
    private Context context;
    private final int category;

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

    public MainRecentPostAdapter(QuerySnapshot querySnapshot, int category,
                                 MainContentFeedAdapter.MainContentAdapterListener callback) {
        this.querySnapshot = querySnapshot;
        this.callback = callback;
        this.category = category;
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View postView = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.itemview_main_recent_post, parent, false);
        this.context = parent.getContext();

        return new ViewHolder(postView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, final int position) {
        DocumentSnapshot snapshot = querySnapshot.getDocuments().get(position);
        holder.getTitleView().setText(snapshot.getString("post_title"));

        if(snapshot.get("post_images") != null) {
            List<?> images = (List<?>)snapshot.get("post_images");
            assert images != null;

            String imgUrl = (String)images.get(0);
            int res = imgUrl.contains("youtube")?R.drawable.logo_youtube : R.drawable.ic_img_attached;
            holder.getImageAttachView().setImageResource(res);
            holder.getImageAttachView().setVisibility(View.VISIBLE);

        } else holder.getImageAttachView().setVisibility(View.INVISIBLE);

        holder.getTitleView().setOnClickListener(view -> {
            if(snapshot.exists()) {
                callback.onClickPostingTitle(snapshot, category, position);
            } else {
                String msg = context.getString(R.string.err_get_post);
                Snackbar.make(holder.itemView.getRootView(), msg, Snackbar.LENGTH_SHORT).show();
            }
        });

    }

    @Override
    public int getItemCount() {
        return querySnapshot.size();
    }
}