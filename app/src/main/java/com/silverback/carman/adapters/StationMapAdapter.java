package com.silverback.carman.adapters;

import android.app.Activity;
import android.content.Context;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowMetrics;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.StationMapActivity;
import com.silverback.carman.databinding.BoardItemviewAdBinding;
import com.silverback.carman.databinding.MapGasCommentBinding;
import com.silverback.carman.utils.Constants;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class StationMapAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final String StationMapAdUnit = "";
    public enum ItemViewType { COMMENT, AD }

    private final Context context;
    private final FirebaseFirestore firestore;
    private final AsyncListDiffer<StationMapActivity.MultiTypeCommentItem> mDiffer;
    private final SimpleDateFormat sdf;

    public StationMapAdapter(Context context) {
        this.context = context;
        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_COMMENT);
        sdf = new SimpleDateFormat("yy.MM.dd HH:mm", Locale.getDefault());
    }

    public void submitPostList(List<StationMapActivity.MultiTypeCommentItem> multiTypeList) {
        mDiffer.submitList(multiTypeList);
    }

    private static class CommentViewHolder extends RecyclerView.ViewHolder {
        private final MapGasCommentBinding binding;
        public CommentViewHolder(View itemView) {
            super(itemView);
            binding = MapGasCommentBinding.bind(itemView);
        }

        ImageView getUserImageView() { return binding.imgUserpic; }
        TextView getUserNameView() { return binding.tvNickname; }
        TextView getTimeView() { return binding.tvCommentTimestamp; }
        TextView getCommentView() { return binding.tvComments; }
        RatingBar getCommentRatingView() { return binding.rbCommentsRating; }
    }


    private static class AdViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewAdBinding adBinding;
        public AdViewHolder(View adView){
            super(adView);
            adBinding = BoardItemviewAdBinding.bind(adView);
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        ViewGroup.MarginLayoutParams marginParams;

        ItemViewType itemViewType = ItemViewType.values()[viewType];
        return switch (itemViewType) {
            case AD -> {
                View adView = inflater.inflate(R.layout.board_itemview_ad, parent, false);
                marginParams = new ViewGroup.MarginLayoutParams(adView.getLayoutParams());
                marginParams.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                adView.setLayoutParams(marginParams);
                yield new AdViewHolder(adView);
            }

            case COMMENT -> {
                View commentView = inflater.inflate(R.layout.map_gas_comment, parent, false);
                yield new CommentViewHolder(commentView);
            }

        };
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        StationMapActivity.MultiTypeCommentItem item = mDiffer.getCurrentList().get(position);

        ItemViewType itemViewType = ItemViewType.values()[viewType];
        switch (itemViewType) {
            case AD -> {
                AdView adView = new AdView(context);
                //adView.setAdUnitId("ca-app-pub-4869618282845186/1093882715");
                adView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                adView.setAdSize(AdSize.BANNER);

                AdViewHolder adHolder = (AdViewHolder)holder;
                adHolder.adBinding.getRoot().removeAllViews();
                adHolder.adBinding.getRoot().addView(adView);

                AdRequest adRequest = new AdRequest.Builder().build();
                adView.loadAd(adRequest);
            }

            case COMMENT -> {
                CommentViewHolder comment = (CommentViewHolder) holder;

                DocumentSnapshot doc = item.getStationDocument();
                comment.getUserNameView().setText(doc.getString("name"));
                comment.getTimeView().setText(sdf.format(Objects.requireNonNull(doc.getDate("timestamp"))));

                if (!TextUtils.isEmpty(doc.getString("comments"))) {
                    comment.getCommentView().setText(doc.getString("comments"));
                } else comment.getCommentView().setVisibility(View.GONE);

                Long rating = doc.getLong("rating");
                if (rating != null) comment.getCommentRatingView().setRating((float) rating);

                final String userId = doc.getString("userId");
                if (TextUtils.isEmpty(userId)) {
                    comment.getUserNameView().setText(doc.getString("user_name"));
                    Glide.with(context).load(R.drawable.ic_user_blank).into(comment.getUserImageView());
                } else setPostUserProfile(userId, comment.getUserNameView(), comment.getUserImageView());
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    @Override
    public int getItemViewType(int position) {
        return mDiffer.getCurrentList().get(position).getViewType();
    }

    @Override
    public long getItemId(int position) {
        StationMapActivity.MultiTypeCommentItem multiItem = mDiffer.getCurrentList().get(position);
        return multiItem.getViewId();
    }

    private void setPostUserProfile(String userId, TextView textView, ImageView imageView) {
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            List<?> names = (List<?>)user.get("user_names");
            if(names == null || names.isEmpty()) return;
            textView.setText((String)names.get(names.size() - 1));

            String image = user.getString("user_pic");
            Uri uri = (!TextUtils.isEmpty(image))? Uri.parse(image) : null;
            Glide.with(context).load(uri).placeholder(R.drawable.ic_user_blank).fitCenter()
                    .circleCrop().into(imageView);
        });
    }

    private static final DiffUtil.ItemCallback<StationMapActivity.MultiTypeCommentItem> DIFF_CALLBACK_COMMENT =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                               @NonNull StationMapActivity.MultiTypeCommentItem newItem) {
                    return oldItem.getViewId() == newItem.getViewId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                                  @NonNull StationMapActivity.MultiTypeCommentItem newItem) {

                    return oldItem.getStationDocument().equals(newItem.getStationDocument());
                }

                public Object getChangePayload(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                               @NonNull StationMapActivity.MultiTypeCommentItem newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };
}
