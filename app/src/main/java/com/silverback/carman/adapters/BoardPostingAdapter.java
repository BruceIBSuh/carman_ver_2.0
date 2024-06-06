package com.silverback.carman.adapters;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.common.collect.Lists;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardItemviewAdBinding;
import com.silverback.carman.databinding.BoardItemviewHeaderBinding;
import com.silverback.carman.databinding.BoardItemviewPostBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.MultiTypePostingItem;
import com.silverback.carman.utils.YoutubePostingtUtil;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;


public class BoardPostingAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>  {

    //private static final String PostingBoardAdUnit = "ca-app-pub-4869618282845186/3036701530";
    private static final String PostingBoardAdUnit = "ca-app-pub-3940256099942544/6300978111";

    private enum PostViewType { POST, AD, HEADER }

    private Context context;
    private PostViewType postViewType;
    private final FirebaseFirestore firestore;
    private final FirebaseRemoteConfig remoteConfig;
    private final OnPostingAdapterCallback postingAdapterCallback;
    private final AsyncListDiffer<MultiTypePostingItem> mDiffer;
    private final YoutubePostingtUtil youtubeUtil;
    private SimpleDateFormat sdf;
    private String postOwnerPic;

    public interface OnPostingAdapterCallback {
        void onPostItemClicked(DocumentSnapshot snapshot, int position, String postOwnerPic);
        void onSubmitListCallback();
    }

    public BoardPostingAdapter(OnPostingAdapterCallback callback) {
        super();
        this.postingAdapterCallback = callback;
        firestore = FirebaseFirestore.getInstance();
        remoteConfig = FirebaseRemoteConfig.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);
        youtubeUtil = new YoutubePostingtUtil();
    }

    public void submitPostList(List<MultiTypePostingItem> multiTypeList) {
        mDiffer.submitList(Lists.newArrayList(multiTypeList), postingAdapterCallback::onSubmitListCallback);
    }


    private static class PostViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewPostBinding postBinding;
        PostViewHolder(View itemView) {
            super(itemView);
            postBinding = BoardItemviewPostBinding.bind(itemView);
        }

        TextView getPostTitleView() {
            return postBinding.tvPostTitle;
        }
        TextView getPostNumView() {
            return postBinding.tvNumber;
        }
        TextView getPostDateView() {
            return postBinding.tvPostingDate;
        }
        TextView getCommentCountView() {
            return postBinding.tvCountComment;
        }
        TextView getViewerCountView() {
            return postBinding.tvCountViews;
        }
        TextView getPostOwner() {
            return postBinding.tvPostOwner;
        }
        ImageView getAttachedImageView() {
            return postBinding.imgAttached;
        }
        ImageView getPostOwnerImgView() {
            return postBinding.imgUser;
        }
        TextView getImageNumView() {
            return postBinding.tvPostImgnum;
        }
    }

    private static class AdViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewAdBinding adBinding;
        public AdViewHolder(View view) {
            super(view);
            adBinding = BoardItemviewAdBinding.bind(view);
        }
    }

    private static class HeaderViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewHeaderBinding headerBinding;
        public HeaderViewHolder(View view) {
            super(view);
            headerBinding = BoardItemviewHeaderBinding.bind(view);
        }

        TextView getHeaderTitleView() {
            return headerBinding.tvHeaderTitle;
        }
        TextView getHeaderDateView() {
            return headerBinding.tvHeaderDate;
        }
        TextView getHeaderViewCountView() {
            return headerBinding.tvHeaderViewcount;
        }
        TextView getHeaderCommentCountView() {
            return headerBinding.tvHeaderCommentCount;
        }
        ImageView getAttachedImageView() {
            return headerBinding.imgHeaderAttached;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);
        ViewGroup.MarginLayoutParams marginParams;


        sdf = new SimpleDateFormat(context.getString(R.string.date_format_3), Locale.getDefault());
        postViewType = PostViewType.values()[viewType];
        RecyclerView.ViewHolder viewHolder = null;

        switch (postViewType) {
            case POST -> {
                View postview = inflater.inflate(R.layout.board_itemview_post, parent, false);
                marginParams = new ViewGroup.MarginLayoutParams(postview.getLayoutParams());
                marginParams.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                postview.setLayoutParams(marginParams);
                viewHolder = new PostViewHolder(postview);
            }

            case HEADER -> {
                View headerView = inflater.inflate(R.layout.board_itemview_header, parent, false);
                marginParams = new ViewGroup.MarginLayoutParams(headerView.getLayoutParams());
                marginParams.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                headerView.setLayoutParams(marginParams);
                viewHolder = new HeaderViewHolder(headerView);
            }

            case AD -> {
                View adView = inflater.inflate(R.layout.board_itemview_ad, parent, false);
                viewHolder = new AdViewHolder(adView);
            }
        }

        if (viewHolder == null) throw new NullPointerException();
        else return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final String regexp = "https?://img\\.youtube\\.com/vi/[^#&?]*/0\\.jpg";
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        postViewType = PostViewType.values()[viewType];
        Date postingDate;

        final MultiTypePostingItem multiTypeItem = mDiffer.getCurrentList().get(position);

        switch (postViewType) {
            case HEADER -> {
                HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
                DocumentSnapshot headerShot = multiTypeItem.getDocument();
                if(!headerShot.exists()) return;

                headerHolder.getHeaderTitleView().setText(headerShot.getString("post_title"));

                postingDate = headerShot.getDate("timestamp");
                String sdfPattern = isPostingYearThisYear(postingDate) ? "MM.dd.HH:ss" : "yy.MM.dd";
                sdf.applyPattern(sdfPattern);
                headerHolder.getHeaderDateView().setText(sdf.format(Objects.requireNonNull(postingDate)));

                headerHolder.getHeaderViewCountView().setText(String.valueOf(headerShot.getLong("cnt_view")));
                headerHolder.getHeaderCommentCountView().setText(String.valueOf(headerShot.getLong("cnt_comment")));
                holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked(
                        headerShot, holder.getBindingAdapterPosition(), null)
                );

                if (headerShot.get("post_images") != null) {
                    List<?> postImageList = (List<?>) headerShot.get("post_images");
                    assert postImageList != null;

                    String thumbnail = ((String) postImageList.get(0));
                    Uri uri = Uri.parse(thumbnail);
                    boolean isYT = Pattern.matches(regexp, thumbnail);
                    if (isYT) youtubeUtil.applyGlideToYoutube(context, uri, headerHolder.getAttachedImageView());
                    else Glide.with(context).load(uri).fitCenter().into(headerHolder.getAttachedImageView());

                } else {
                    Glide.with(context).clear(headerHolder.getAttachedImageView());
                    headerHolder.getAttachedImageView().setImageResource(0);
                }
            }

            case POST -> {
                final PostViewHolder postHolder = (PostViewHolder) holder;
                DocumentSnapshot snapshot = multiTypeItem.getDocument();

                postHolder.getPostTitleView().setText(snapshot.getString("post_title"));
                postHolder.getPostNumView().setText(String.valueOf(multiTypeItem.getItemIndex()));

                int maxNum = (int)remoteConfig.getLong("post_number_visible");
                if (multiTypeItem.getItemIndex() > maxNum) {
                    postHolder.getPostNumView().setVisibility(View.INVISIBLE);
                }

                postingDate = snapshot.getDate("timestamp");
                String sdfPattern = isPostingYearThisYear(postingDate) ? "MM.dd.HH:ss" : "yy.MM.dd";
                sdf.applyPattern(sdfPattern);
                postHolder.getPostDateView().setText(sdf.format(Objects.requireNonNull(postingDate)));

                postHolder.getViewerCountView().setText(String.valueOf(snapshot.getLong("cnt_view")));
                postHolder.getCommentCountView().setText(String.valueOf(snapshot.getLong("cnt_comment")));
                postHolder.getPostOwner().setText(snapshot.getString("user_name"));

                if (snapshot.get("post_images") != null) {
                    List<?> postImageList = (List<?>) snapshot.get("post_images");
                    assert postImageList != null;

                    String thumbnail = ((String) postImageList.get(0));
                    Uri uri = Uri.parse(thumbnail);

                    if (Pattern.matches(regexp, thumbnail)) {
                        youtubeUtil.applyGlideToYoutube(context, uri, postHolder.getAttachedImageView());
                    } else {
                        Glide.with(context).load(uri)
                                .skipMemoryCache(false)
                                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                                .fallback(android.R.drawable.stat_notify_error)
                                .fitCenter()
                                .into(postHolder.getAttachedImageView());
                    }

                    postHolder.getImageNumView().setText(String.valueOf(postImageList.size()));

                } else {
                    Glide.with(context).clear(postHolder.getAttachedImageView());
                    postHolder.getAttachedImageView().setImageResource(0);
                }

                if(snapshot.getString("user_id") == null) {
                    Glide.with(context).load(R.drawable.ic_user_blank)
                            .into(postHolder.getPostOwnerImgView());
                } else setPostOwnerPic(snapshot, postHolder);

                holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked(
                        snapshot, holder.getBindingAdapterPosition(), postOwnerPic)
                );

            }

            case AD -> {
                AdView adView = new AdView(context);
                adView.setAdUnitId(PostingBoardAdUnit);
                adView.setAdSize(AdSize.BANNER);

                AdViewHolder adHolder = (AdViewHolder) holder;
                adHolder.adBinding.getRoot().removeAllViews();
                adHolder.adBinding.getRoot().addView(adView);

                AdRequest adRequest = new AdRequest.Builder().build();
                adView.loadAd(adRequest);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {

        if (payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            postViewType = PostViewType.values()[mDiffer.getCurrentList().get(position).getViewType()];
            switch (postViewType) {
                case HEADER -> {
                    HeaderViewHolder header = ((HeaderViewHolder) holder);
                    for(Object obj : payloads) {
                        if (obj instanceof Long) {
                            header.getHeaderViewCountView().setText(String.valueOf(payloads.get(0)));
                        } else if (obj instanceof Integer) {
                            header.getHeaderCommentCountView().setText(String.valueOf(payloads.get(0)));
                        }
                    }
                }

                case POST -> {
                    PostViewHolder post = ((PostViewHolder) holder);
                    for (Object obj : payloads) {
                        if (obj instanceof Long) {
                            post.getViewerCountView().setText(String.valueOf(payloads.get(0)));

                        } else if (obj instanceof Integer) {
                            post.getCommentCountView().setText(String.valueOf(payloads.get(0)));
                        }
                    }

                }

                case AD -> {}
            }
        }
    }

    @Override
    public long getItemId(int position) {
        MultiTypePostingItem multiItem = mDiffer.getCurrentList().get(position);
        return multiItem.getViewId();
    }


    @Override
    public int getItemViewType(int position) {
        return mDiffer.getCurrentList().get(position).getViewType();
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    private static final DiffUtil.ItemCallback<MultiTypePostingItem> DIFF_CALLBACK_POST =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull MultiTypePostingItem oldItem,
                                               @NonNull MultiTypePostingItem newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull MultiTypePostingItem oldItem,
                                                  @NonNull MultiTypePostingItem newItem) {
                    if (oldItem.getViewType() == newItem.getViewType()) {
                        final PostViewType type = PostViewType.values()[oldItem.getViewType()];
                        return switch (type) {
                            case POST, HEADER -> oldItem.getDocument().equals(newItem.getDocument());
                            case AD -> oldItem.getViewId() == newItem.getViewId();
                        };
                    }

                    return false;
                }

                public Object getChangePayload(@NonNull MultiTypePostingItem oldItem,
                                               @NonNull MultiTypePostingItem newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };


    private void setPostOwnerPic(DocumentSnapshot snapshot, PostViewHolder holder) {
        String id = snapshot.getString("user_id");
        assert id != null;

        firestore.collection("users").document(id).get().addOnSuccessListener(doc -> {
            postOwnerPic = doc.getString("user_pic");
            if(postOwnerPic == null || TextUtils.isEmpty(postOwnerPic)) {
                Glide.with(context).load(R.drawable.ic_user_blank).into(holder.getPostOwnerImgView());
            } else {
                Glide.with(context).load(Uri.parse(postOwnerPic))
                        .skipMemoryCache(false)
                        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                        .fitCenter()
                        .circleCrop()
                        .into(holder.getPostOwnerImgView());
            }

//            holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked (
//                    snapshot, holder.getBindingAdapterPosition(), postOwnerPic)
//            );
        });
    }

    private boolean isPostingYearThisYear(Date date) {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        int postingYear = cal.get(Calendar.YEAR);
        return currentYear == postingYear;
    }
}
