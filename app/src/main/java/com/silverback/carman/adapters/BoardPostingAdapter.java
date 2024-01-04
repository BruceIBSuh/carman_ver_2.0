package com.silverback.carman.adapters;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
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
import com.google.android.gms.ads.AdRequest;
import com.google.common.collect.Lists;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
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


public class BoardPostingAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private enum PostViewType { POST, AD, HEADER }

    private Context context;
    private final FirebaseFirestore firestore;
    private final OnPostingAdapterCallback postingAdapterCallback;
    private final AsyncListDiffer<MultiTypePostingItem> mDiffer;
    private final YoutubePostingtUtil youtubeUtil;
    private final SimpleDateFormat sdf;
    private final Pattern pattern;

    private PostViewType postViewType;

    public interface OnPostingAdapterCallback {
        void onPostItemClicked(DocumentSnapshot snapshot, int position);
    }

    public BoardPostingAdapter(OnPostingAdapterCallback callback) {
        super();
        this.postingAdapterCallback = callback;
        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);
        sdf = new SimpleDateFormat();
        youtubeUtil = new YoutubePostingtUtil();
        String regexp = "http://img\\.youtube\\.com/vi/[^#&?]*/0\\.jpg";
        pattern = Pattern.compile(regexp, Pattern.CASE_INSENSITIVE);
    }

    public void submitPostList(List<MultiTypePostingItem> multiTypeList) {
        mDiffer.submitList(Lists.newArrayList(multiTypeList));
    }

    private static class PostViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewPostBinding postBinding;
        PostViewHolder(View itemView) {
            super(itemView);
            postBinding = BoardItemviewPostBinding.bind(itemView);
        }

        TextView getPostTitleView() {return postBinding.tvPostTitle; }
        TextView getPostNumView() { return postBinding.tvNumber; }
        TextView getPostDateView() { return postBinding.tvPostingDate; }
        TextView getCommentCountView() { return postBinding.tvCountComment; }
        TextView getViewerCountView() { return postBinding.tvCountViews; }
        TextView getPostOwner() { return postBinding.tvPostOwner; }
        ImageView getAttachedImageView() { return postBinding.imgAttached; }
        ImageView getUserImageView() { return postBinding.imgUser; }
        TextView getImageNumView() { return postBinding.tvPostImgnum; }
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

        TextView getHeaderTitleView() { return headerBinding.tvHeaderTitle; }
        TextView getHeaderDateView() { return headerBinding.tvHeaderDate; }
        TextView getHeaderViewCountView() { return headerBinding.tvHeaderViewcount; }
        TextView getHeaderCommentCountView() { return headerBinding.tvHeaderCommentCount; }
        ImageView getAttachedImageView() { return headerBinding.imgHeaderAttached; }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        postViewType = PostViewType.values()[viewType];
        RecyclerView.ViewHolder viewHolder = null;

        switch (postViewType) {
            case POST -> {
                View postview = LayoutInflater.from(context).inflate(R.layout.board_itemview_post, parent, false);
                ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(postview.getLayoutParams());
                params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                postview.setLayoutParams(params);
                viewHolder = new PostViewHolder(postview);
            }

            case HEADER -> {
                View headerView = LayoutInflater.from(context).inflate(R.layout.board_itemview_header, parent, false);
                ViewGroup.MarginLayoutParams params2 = new ViewGroup.MarginLayoutParams(headerView.getLayoutParams());
                params2.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                headerView.setLayoutParams(params2);
                viewHolder = new HeaderViewHolder(headerView);
            }

            case AD -> {
                View adView = LayoutInflater.from(context).inflate(R.layout.board_itemview_ad, parent, false);
                viewHolder = new AdViewHolder(adView);
            }
        }

        if(viewHolder == null) throw new NullPointerException();
        else return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        postViewType = PostViewType.values()[viewType];

        switch (postViewType) {
            case HEADER -> {
                HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
                DocumentSnapshot headerShot = mDiffer.getCurrentList().get(position).getDocument();
                headerHolder.getHeaderTitleView().setText(headerShot.getString("post_title"));
                Date date1 = headerShot.getDate("timestamp");

                String sdfPattern = isPostingYearThisYear(date1)?"MM.dd.HH:ss" : "yy.MM.dd";
                sdf.applyPattern(sdfPattern);

                headerHolder.getHeaderDateView().setText(sdf.format(Objects.requireNonNull(date1)));
                headerHolder.getHeaderViewCountView().setText(String.valueOf(headerShot.getLong("cnt_view")));
                headerHolder.getHeaderCommentCountView().setText(String.valueOf(headerShot.getLong("cnt_comment")));
                holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked(
                        headerShot, holder.getBindingAdapterPosition())
                );

                if (headerShot.get("post_images") != null) {
                    List<?> postImageList = (List<?>) headerShot.get("post_images");
                    assert postImageList != null;
                    String thumbnail = ((String) postImageList.get(0));
                    Uri uri = Uri.parse(thumbnail);

                    if (pattern.matcher(thumbnail).matches()) {
                        youtubeUtil.applyGlideToYoutube(context, uri, headerHolder.getAttachedImageView());
                    } else
                        Glide.with(context).load(uri).fitCenter().into(headerHolder.getAttachedImageView());

                } else {
                    Glide.with(context).clear(headerHolder.getAttachedImageView());
                    headerHolder.getAttachedImageView().setImageResource(0);
                }
            }

            case POST -> {
                final PostViewHolder postHolder = (PostViewHolder) holder;
                MultiTypePostingItem multiTypeItem = mDiffer.getCurrentList().get(position);
                DocumentSnapshot snapshot = multiTypeItem.getDocument();
                postHolder.getPostTitleView().setText(snapshot.getString("post_title"));
                postHolder.getPostNumView().setText(String.valueOf(multiTypeItem.getItemIndex()));
                Date date2 = snapshot.getDate("timestamp");

                String sdfPattern = isPostingYearThisYear(date2)?"MM.dd.HH:ss" : "yy.MM.dd";
                sdf.applyPattern(sdfPattern);

                postHolder.getPostDateView().setText(sdf.format(Objects.requireNonNull(date2)));
                postHolder.getViewerCountView().setText(String.valueOf(snapshot.getLong("cnt_view")));
                postHolder.getCommentCountView().setText(String.valueOf(snapshot.getLong("cnt_comment")));
                final String userId = snapshot.getString("user_id");
                if (TextUtils.isEmpty(userId)) {
                    postHolder.getPostOwner().setText(snapshot.getString("user_name"));
                    Glide.with(context).load(R.drawable.ic_user_blank).into(postHolder.getUserImageView());
                } else
                    setPostUserProfile(userId, postHolder.getPostOwner(), postHolder.getUserImageView());
                if (snapshot.get("post_images") != null) {
                    List<?> postImageList = (List<?>) snapshot.get("post_images");
                    assert postImageList != null;
                    String thumbnail = ((String) postImageList.get(0));
                    Uri uri = Uri.parse(thumbnail);
                    if (pattern.matcher(thumbnail).matches()) {
                        youtubeUtil.applyGlideToYoutube(context, uri, postHolder.getAttachedImageView());
                    } else
                        Glide.with(context).load(uri).fitCenter().into(postHolder.getAttachedImageView());

                    postHolder.getImageNumView().setText(String.valueOf(postImageList.size()));

                } else {
                    Glide.with(context).clear(postHolder.getAttachedImageView());
                    postHolder.getAttachedImageView().setImageResource(0);
                }
                holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked(
                        snapshot, holder.getBindingAdapterPosition())
                );
            }

            case AD -> {
                AdViewHolder adViewHolder = (AdViewHolder) holder;
                AdRequest adRequest = new AdRequest.Builder().build();
                adViewHolder.adBinding.adView.loadAd(adRequest);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            postViewType = PostViewType.values()[mDiffer.getCurrentList().get(position).getViewType()];
            switch(postViewType) {
                case AD: break;
                case HEADER:
                    HeaderViewHolder header = ((HeaderViewHolder)holder);
                    if(payloads.get(0) instanceof Long) {
                        header.getHeaderViewCountView().setText(String.valueOf(payloads.get(0)));
                    } else if(payloads.get(0) instanceof Integer) {
                        header.getHeaderCommentCountView().setText(String.valueOf(payloads.get(0)));
                    }
                    break;
                case POST:
                    PostViewHolder post = ((PostViewHolder)holder);
                    if(payloads.get(0) instanceof Long) {
                        post.getViewerCountView().setText(String.valueOf(payloads.get(0)));
                    } else if(payloads.get(0) instanceof Integer) {
                        post.getCommentCountView().setText(String.valueOf(payloads.get(0)));
                    }
                    break;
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


    private void setPostUserProfile(String userId, TextView textView, ImageView imageView) {
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            if(user.exists()) {
                List<?> names = (List<?>)user.get("user_names");
                if(names == null || names.size() == 0) return;
                else textView.setText((String)names.get(names.size() - 1));
            }

            String image = user.getString("user_pic");
            Uri uri = (!TextUtils.isEmpty(image))? Uri.parse(image) : null;
            Glide.with(context).load(uri).placeholder(R.drawable.ic_user_blank).fitCenter()
                    .circleCrop().into(imageView);
        });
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
                    if(oldItem.getViewType() == newItem.getViewType()) {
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

    private boolean isPostingYearThisYear(Date date) {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        int postingYear = cal.get(Calendar.YEAR);
        return currentYear == postingYear;
    }

}
