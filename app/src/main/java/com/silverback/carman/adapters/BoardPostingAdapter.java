package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.AD_VIEW_TYPE;
import static com.silverback.carman.BoardActivity.CONTENT_VIEW_TYPE;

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
import com.silverback.carman.StationMapActivity;
import com.silverback.carman.databinding.BoardItemviewAdBinding;
import com.silverback.carman.databinding.BoardItemviewPostBinding;
import com.silverback.carman.databinding.MapGasInfoBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.MultiTypePostingItem;
import com.silverback.carman.utils.YoutubePostingtUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;


public class BoardPostingAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardPostingAdapter.class);

    private enum PostViewType { POST, AD, HEADER }

    private Context context;
    private final FirebaseFirestore firestore;
    private final OnPostingAdapterCallback postingAdapterCallback;
    private final AsyncListDiffer<MultiTypePostingItem> mDiffer;
    private final YoutubePostingtUtil youtubeUtil;
    private final SimpleDateFormat sdf;
    private final Pattern pattern;
    private PostViewType postViewType;
    private BoardItemviewPostBinding headerBinding;

    public interface OnPostingAdapterCallback {
        void onPostItemClicked(DocumentSnapshot snapshot, int position);
    }

    public BoardPostingAdapter(OnPostingAdapterCallback callback) {
        super();
        this.postingAdapterCallback = callback;
        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);
        sdf = new SimpleDateFormat("MM.dd HH:mm", Locale.getDefault());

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
    }

    private static class AdViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewAdBinding adBinding;
        public AdViewHolder(View view) {
            super(view);
            adBinding = BoardItemviewAdBinding.bind(view);
        }
    }

    private static class HeaderViewHolder extends RecyclerView.ViewHolder {
        public HeaderViewHolder(View view) {
            super(view);
            BoardItemviewPostBinding headerBinding = BoardItemviewPostBinding.bind(view);
        }

    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        postViewType = PostViewType.values()[viewType];
        switch(postViewType) {
            case POST:
                View postview = LayoutInflater.from(context).inflate(R.layout.board_itemview_post, parent, false);
                ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(postview.getLayoutParams());
                params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                postview.setLayoutParams(params);

                return new PostViewHolder(postview);

            case HEADER:
                View headerView = LayoutInflater.from(context).inflate(R.layout.board_itemview_post, parent, false);
                ViewGroup.MarginLayoutParams params2 = new ViewGroup.MarginLayoutParams(headerView.getLayoutParams());
                params2.setMargins(0, 0, 0, Constants.DIV_HEIGHT_POST);
                headerView.setLayoutParams(params2);

                return new HeaderViewHolder(headerView);

            case AD:
            default:
                View adView = LayoutInflater.from(context).inflate(R.layout.board_itemview_ad, parent, false);
                return new AdViewHolder(adView);
        }

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        postViewType = PostViewType.values()[viewType];
        switch(postViewType) {
            case HEADER:
                log.i("Header binding");
                break;

            case POST:
                final PostViewHolder postHolder = (PostViewHolder)holder;
                MultiTypePostingItem multiTypeItem = mDiffer.getCurrentList().get(position);

                DocumentSnapshot snapshot = multiTypeItem.getDocument();
                postHolder.getPostTitleView().setText(snapshot.getString("post_title"));
                postHolder.getPostNumView().setText(String.valueOf(multiTypeItem.getItemIndex()));

                if(snapshot.getDate("timestamp") != null) {
                    Date date = snapshot.getDate("timestamp");
                    postHolder.getPostDateView().setText(sdf.format(Objects.requireNonNull(date)));
                }

                postHolder.getViewerCountView().setText(String.valueOf(snapshot.getLong("cnt_view")));
                postHolder.getCommentCountView().setText(String.valueOf(snapshot.getLong("cnt_comment")));

                final String userId = snapshot.getString("user_id");
                if(TextUtils.isEmpty(userId)) {
                    postHolder.getPostOwner().setText(snapshot.getString("user_name"));
                    Glide.with(context).load(R.drawable.ic_user_blank).into(postHolder.getUserImageView());
                } else setPostUserProfile(userId, postHolder.getPostOwner(), postHolder.getUserImageView());

                if(snapshot.get("post_images") != null) {
                    List<?> postImageList = (List<?>)snapshot.get("post_images");
                    assert postImageList != null;
                    String thumbnail = ((String)postImageList.get(0));
                    Uri uri = Uri.parse(thumbnail);
                    if(pattern.matcher(thumbnail).matches()) {
                        youtubeUtil.applyGlideToYoutube(context, uri, postHolder.getAttachedImageView());
                    } else Glide.with(context).load(uri).fitCenter().into(postHolder.getAttachedImageView());

                } else {
                    Glide.with(context).clear(postHolder.getAttachedImageView());
                    postHolder.getAttachedImageView().setImageResource(0);
                }

                holder.itemView.setOnClickListener(view -> postingAdapterCallback.onPostItemClicked (
                        snapshot, holder.getBindingAdapterPosition())
                );

                break;



            case AD:
                AdViewHolder adViewHolder = (AdViewHolder)holder;
                AdRequest adRequest = new AdRequest.Builder().build();
                adViewHolder.adBinding.adView.loadAd(adRequest);

                break;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            if(mDiffer.getCurrentList().get(position).getViewType() == AD_VIEW_TYPE) {
                return;
            }

            PostViewHolder postHolder = (PostViewHolder)holder;
               if(payloads.get(0) instanceof Long) {
                    postHolder.getViewerCountView().setText(String.valueOf(payloads.get(0)));

               } else if(payloads.get(0) instanceof Integer) {
                   postHolder.getCommentCountView().setText(String.valueOf(payloads.get(0)));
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
            new DiffUtil.ItemCallback<MultiTypePostingItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull MultiTypePostingItem oldItem,
                                               @NonNull MultiTypePostingItem newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull MultiTypePostingItem oldItem,
                                                  @NonNull MultiTypePostingItem newItem) {
                    if(oldItem.getViewType() == newItem.getViewType()) {
                        if(oldItem.getViewType() == CONTENT_VIEW_TYPE) {
                            return oldItem.getDocument().equals(newItem.getDocument());
                        } else if(oldItem.getViewType() == AD_VIEW_TYPE) {
                            return oldItem.getViewId() == newItem.getViewId();
                        }
                    }

                    return false;
                }

                public Object getChangePayload(@NonNull MultiTypePostingItem oldItem,
                                               @NonNull MultiTypePostingItem newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };


    public boolean isHeaderView(int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        return viewType == PostViewType.HEADER.ordinal();
    }

    public View getHeaderView(RecyclerView recyclerView, int position) {
        if(position != 0) position = 0;
        BoardItemviewPostBinding binding = BoardItemviewPostBinding.inflate(LayoutInflater.from(context), recyclerView, false);
        return binding.getRoot();
    }

}
