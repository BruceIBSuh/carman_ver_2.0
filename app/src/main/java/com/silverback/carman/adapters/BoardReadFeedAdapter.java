package com.silverback.carman.adapters;


import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Point;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardReadCommentBinding;
import com.silverback.carman.databinding.BoardReadHeaderBinding;
import com.silverback.carman.databinding.BoardReadPostBinding;
import com.silverback.carman.databinding.MainContentAdsBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoardReadFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>  implements
        CompoundButton.OnCheckedChangeListener {

    private static final int NUM_FEED = 4;

    public static final int POST_CONTENT = 0;
    public static final int BANNER_ADMOB = 1;
    public static final int COMMENT_HEADER = 2;
    public static final int COMMENT_LIST = 3;
    public static final int DUMMY_VIEW = 4;

    private Context context;
    private final BoardCommentAdapter commentAdapter;

    private final ReadFeedAdapterCallback callback;
    private final CustomPostingObject postingObj;

    private BoardReadPostBinding postBinding;
    private BoardReadCommentBinding commentBinding;
    private MainContentAdsBinding adBinding;
    private int contentViewId;
    private final int pagingComment;

    public interface ReadFeedAdapterCallback {
        void onPostEvaluation(boolean isLike);
        void onCommentSwitchChanged(boolean isChecked);
        void onCommentClicked(View view);
        void onCommentUpload(String comment);
        void onLoadComment();
        void onYoutubeFullscreen(WebView webView, String vid);
    }

    public BoardReadFeedAdapter(CustomPostingObject postingObj,
                                FirebaseRemoteConfig config,
                                BoardCommentAdapter commentAdapter,
                                ReadFeedAdapterCallback callback) {

        this.postingObj = postingObj;
        this.callback = callback;
        this.commentAdapter = commentAdapter;
        this.pagingComment = (int) config.getLong("paging_comment");
    }

    private static class PostContentViewHolder extends RecyclerView.ViewHolder {
        public PostContentViewHolder(View itemView) {
            super(itemView);
        }
    }

    private static class CommentHeaderViewHolder extends RecyclerView.ViewHolder {
        BoardReadHeaderBinding headerBinding;

        public CommentHeaderViewHolder(View itemView) {
            super(itemView);
            this.headerBinding = BoardReadHeaderBinding.bind(itemView);
        }

        TextView getCommentCountView() {
            return headerBinding.headerCommentCnt;
        }
        Button getCommentUpload() {
            return headerBinding.btnUploadComment;
        }
        TextView getCommentView() { return headerBinding.tvComment; }
        ImageButton getLikeButton() {
            return headerBinding.imgbtnLike;
        }
        ImageButton getDislikeButton() {
            return headerBinding.imgbtnDislike;
        }
    }


    private static class CommentListViewHolder extends RecyclerView.ViewHolder {
        BoardReadCommentBinding commentBinding;

        public CommentListViewHolder(View itemView) {
            super(itemView);
            RecyclerView.LayoutParams layout = (RecyclerView.LayoutParams) itemView.getLayoutParams();
            layout.setMargins(0, 15, 0, 15);
            itemView.setLayoutParams(layout);
            this.commentBinding = BoardReadCommentBinding.bind(itemView);
        }

        Button getLoadComment() {
            return commentBinding.btnLoadComment;
        }
    }

    public static class AdViewHolder extends RecyclerView.ViewHolder {
        public AdViewHolder(View itemView) {
            super(itemView);
        }
    }

    public static class EmptyViewHolder extends RecyclerView.ViewHolder {
        public EmptyViewHolder(View itemView) {
            super(itemView);
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        switch (viewType) {
            case POST_CONTENT -> {
                postBinding = BoardReadPostBinding.inflate(inflater, parent, false);
                return new PostContentViewHolder(postBinding.getRoot());
            }

            case COMMENT_HEADER -> {
                BoardReadHeaderBinding headerBinding = BoardReadHeaderBinding.inflate(inflater, parent, false);
                headerBinding.switchComment.setOnCheckedChangeListener(this);
                headerBinding.tvComment.setOnClickListener(callback::onCommentClicked);
                return new CommentHeaderViewHolder(headerBinding.getRoot());
            }

            case BANNER_ADMOB -> {
                adBinding = MainContentAdsBinding.inflate(inflater, parent, false);
                return new AdViewHolder(adBinding.getRoot());
            }

            case COMMENT_LIST -> {
                commentBinding = BoardReadCommentBinding.inflate(inflater, parent, false);
                LinearLayoutManager layout = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
                RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST,
                        0, ContextCompat.getColor(context, R.color.bgDivider));
                commentBinding.recyclerComments.setHasFixedSize(false);
                commentBinding.recyclerComments.setLayoutManager(layout);
                commentBinding.recyclerComments.addItemDecoration(divider);
                commentBinding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
                commentBinding.recyclerComments.setAdapter(commentAdapter);
                return new CommentListViewHolder(commentBinding.getRoot());
            }

            default -> {
                int px = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 200,
                        context.getResources().getDisplayMetrics());
                View emptyView = new View(context);
                emptyView.setBackgroundColor(Color.RED);
                emptyView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px));
                return new EmptyViewHolder(emptyView);
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (position) {
            case POST_CONTENT -> readPostContent(postingObj);

            case COMMENT_HEADER -> {
                final CommentHeaderViewHolder headerHolder = (CommentHeaderViewHolder) holder;

                headerHolder.getCommentCountView().setText(String.valueOf(postingObj.cntComment));
                headerHolder.getCommentUpload().setOnClickListener(v -> {
                    String comment = headerHolder.getCommentView().getText().toString();
                    callback.onCommentUpload(comment);
                    headerHolder.getCommentView().setText(null);
                });

                headerHolder.getLikeButton().setOnClickListener(v -> callback.onPostEvaluation(true));
                headerHolder.getDislikeButton().setOnClickListener(v -> callback.onPostEvaluation(false));
            }

            case COMMENT_LIST -> {
                final CommentListViewHolder commentHolder = (CommentListViewHolder) holder;
                commentHolder.getLoadComment().setOnClickListener(v -> callback.onLoadComment());
            }

            case BANNER_ADMOB -> {
                AdView adView = new AdView(context);
                adView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                adBinding.getRoot().addView(adView);
                int adWidth;
                DisplayMetrics metrics = context.getResources().getDisplayMetrics();

                // DEPRECATED: WindowManager.getDefaultDisplay()
                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowMetrics windowMetrics = ((Activity)context).getWindowManager().getCurrentWindowMetrics();
                    Insets insets = windowMetrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars());
                    int x = windowMetrics.getBounds().width() - insets.left - insets.right;
//                    int y = windowMetrics.getBounds().height() - insets.top - insets.bottom;
//                    DisplayMetrics displayMetrics = new DisplayMetrics();
                    adWidth = (int)(x / metrics.density);

                } else {
                    WindowManager wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                    Display display = wm.getDefaultDisplay();
//                    DisplayMetrics outMetrics = new DisplayMetrics();
                    display.getMetrics(metrics);
                    float pxWidth = metrics.widthPixels;
                    float density = metrics.density;
                    adWidth = (int) (pxWidth / density);
                }

//                WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
//                Display display = wm.getDefaultDisplay();
//                DisplayMetrics outMetrics = new DisplayMetrics();
//                display.getMetrics(outMetrics);
//                float pxWidth = outMetrics.widthPixels;
//                float density = outMetrics.density;
//                int adWidth = (int) (pxWidth / density);

                AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context, adWidth);
                AdRequest adRequest = new AdRequest.Builder().build();
                adView.setAdSize(adSize);
                adView.loadAd(adRequest);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, List<Object> payloads) {
        if (payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            if (holder instanceof CommentHeaderViewHolder headerHolder) {
                for (Object obj : payloads) {
                    if (obj instanceof Integer) {
                        final String cntComment = String.valueOf(obj);
                        headerHolder.getCommentCountView().setText(cntComment);
                    }
                }
            } else if (holder instanceof CommentListViewHolder) {
                for (Object obj : payloads) {
                    if (obj instanceof Boolean) {
                        ((CommentListViewHolder) holder).getLoadComment().setVisibility(View.INVISIBLE);
                    }
                }
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        return switch (position) {
            case 0 -> POST_CONTENT;
            case 1 -> BANNER_ADMOB;
            case 2 -> COMMENT_HEADER;
            case 3 -> COMMENT_LIST;
            case 4 -> DUMMY_VIEW;
            default -> -1;
        };
    }

    @Override
    public int getItemCount() {
        return NUM_FEED;
    }

    @Override
    public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {
        if (isChecked) {
            commentBinding.recyclerComments.setVisibility(View.VISIBLE);

            if (postingObj.cntComment > pagingComment) {
                commentBinding.btnLoadComment.setVisibility(View.VISIBLE);
            }

        } else {
            commentBinding.recyclerComments.setVisibility(View.GONE);
            commentBinding.btnLoadComment.setVisibility(View.GONE);
            commentAdapter.switchCommentReplyOff();
        }

        callback.onCommentSwitchChanged(isChecked);
    }

    @SuppressWarnings("deprecation")
    private void readPostContent(CustomPostingObject obj) {
        final String youtubeLink =
                "https?://(?:[0-9A-Z-]+\\.)?(?:youtu\\.be/|youtube\\.com\\S*" +
                "[^\\w\\-\\s])([\\w\\-]{11})(?=[^\\w\\-]|$)(?![?=&+%\\w]*(?:['\"][^<>]*>|</a>))[?=&+%\\w]*";
        final String REGEX_MARKUP = "\\[image_\\d+]";

        final String content = obj.postContent;
        final Matcher m = Pattern.compile(REGEX_MARKUP).matcher(content);
        final ConstraintLayout parent = postBinding.constraintPosting;

        int index = 0;
        int start = 0;
        int target;
        int prevImageId = 0;
        int width;//, height;

        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics windowMetrics = ((Activity)context).getWindowManager().getCurrentWindowMetrics();
            Insets insets = windowMetrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars());
            width = windowMetrics.getBounds().width() - insets.left - insets.right;
//            height = windowMetrics.getBounds().height() - insets.top - insets.bottom;
        } else {
            WindowManager wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
            Display display = wm.getDefaultDisplay();
            DisplayMetrics outMetrics = new DisplayMetrics();
            display.getMetrics(outMetrics);
            width = outMetrics.widthPixels;
        }

//        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
//        DisplayMetrics metrics = new DisplayMetrics();
//        wm.getDefaultDisplay().getMetrics(metrics);
//        int width = metrics.widthPixels;
//        int youtubeHeight = (width * 9) / 16;

        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );

        ViewGroup.LayoutParams webviewParams = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (width * 9) / 16);

        while (m.find()) {
            String paragraph = content.substring(start, m.start());
            setContentViewLayout(parent, params, paragraph);

//            if(obj.userName.equals("admin")) {
//                WebView webView = new WebView(context);
//                webView.setId(View.generateViewId());
//                webView.loadData(paragraph, "text/html", "utf-8");
//                parent.addView(webView, params);
//                viewId = webView.getId();
//            } else {
//                TextView tv = new TextView(context);
//                tv.setId(View.generateViewId());
//                tv.setText(paragraph);
//                parent.addView(tv, params);
//                viewId = tv.getId();
//            }

            target = (start == 0) ? postBinding.guideline.getId() : prevImageId;

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(contentViewId, ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(contentViewId, ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(contentViewId, ConstraintSet.TOP, target, ConstraintSet.BOTTOM, 16);
            tvSet.applyTo(parent);

            if (obj.getPostImages().get(index).contains("firebasestorage")) {
                ImageView imgView = new ImageView(context);
                imgView.setId(View.generateViewId());
                prevImageId = imgView.getId();
                parent.addView(imgView, params);

                ConstraintSet imgSet = new ConstraintSet();
                imgSet.clone(parent);
                imgSet.connect(imgView.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
                imgSet.connect(imgView.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
                imgSet.connect(imgView.getId(), ConstraintSet.TOP, contentViewId, ConstraintSet.BOTTOM, 0);
                imgSet.applyTo(parent);

                Glide.with(context).asBitmap().load(obj.getPostImages().get(index))
                        .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC).fitCenter().into(imgView);

            } else if (obj.getPostImages().get(index).contains("youtube")) {
                WebView webView = new WebView(context);
                webView.setId(View.generateViewId());
                prevImageId = webView.getId();
                webView.setVerticalScrollBarEnabled(false);
                webView.setHorizontalScrollBarEnabled(false);
                parent.addView(webView, webviewParams);

                ConstraintSet webviewSet = new ConstraintSet();
                webviewSet.clone(parent);
                webviewSet.connect(webView.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
                webviewSet.connect(webView.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
                webviewSet.connect(webView.getId(), ConstraintSet.TOP, contentViewId, ConstraintSet.BOTTOM, 0);
                webviewSet.applyTo(parent);

                Pattern pattern = Pattern.compile(youtubeLink, Pattern.CASE_INSENSITIVE);
                Matcher matcher = pattern.matcher(obj.getPostImages().get(index));
                if (matcher.find()) callback.onYoutubeFullscreen(webView, matcher.group(1));
            }

            start = m.end();
            index++;
        }

        if (start == 0) {
            setContentViewLayout(parent, params, content);
//            if(obj.userName.equals("admin")) {
//                WebView webView = new WebView(context);
//                webView.setId(View.generateViewId());
//                webView.loadData(content, "text/html", "utf-8");
//                parent.addView(webView, params);
//                viewId = webView.getId();
//            } else {
//                TextView tv = new TextView(context);
//                tv.setId(View.generateViewId());
//                tv.setText(content);
//                parent.addView(tv, params);
//                viewId = tv.getId();
//            }

//            TextView simpleText = new TextView(context);
//            simpleText.setId(View.generateViewId());
//            simpleText.setText(content);
//            parent.addView(simpleText, params);

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(contentViewId, ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(contentViewId, ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(contentViewId, ConstraintSet.TOP, postBinding.guideline.getId(), ConstraintSet.BOTTOM, 16);
            tvSet.applyTo(parent);

        } else if (start < content.length()) {
            String lastParagraph = content.substring(start);
//            TextView lastView = new TextView(context);
//            lastView.setId(View.generateViewId());
//            lastView.setText(lastParagraph);
//            parent.addView(lastView, params);

//            if(obj.userName.equals("admin")) {
//                WebView webView = new WebView(context);
//                webView.setId(View.generateViewId());
//                webView.loadData(content, "text/html", "utf-8");
//                parent.addView(webView, params);
//                viewId = webView.getId();
//            } else {
//                TextView tv = new TextView(context);
//                tv.setId(View.generateViewId());
//                tv.setText(content);
//                parent.addView(tv, params);
//                viewId = tv.getId();
//            }

            setContentViewLayout(parent, params, lastParagraph);

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(contentViewId, ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(contentViewId, ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(contentViewId, ConstraintSet.TOP, prevImageId, ConstraintSet.BOTTOM, 0);
            tvSet.applyTo(parent);

        } else if (start == content.length()) {
            ConstraintSet imageSet = new ConstraintSet();
            imageSet.clone(parent);
            imageSet.connect(parent.getId(), ConstraintSet.TOP, prevImageId, ConstraintSet.BOTTOM, 0);
            imageSet.applyTo(parent);
        }
    }

    private void setContentViewLayout(ConstraintLayout parent, ViewGroup.LayoutParams params,
                                      String content)
    {
        View contentView;
        if(postingObj.userName.equals("admin")) {
            contentView = new WebView(context);
            ((WebView) contentView).getSettings().setDefaultFontSize(14);

            ((WebView) contentView).loadData(content, "text/html", "utf-8");


        } else {
            contentView = new TextView(context);
            ((TextView) contentView).setText(content);
        }

        contentView.setId(View.generateViewId());
        contentViewId = contentView.getId();
        parent.addView(contentView, params);
    }

    public View getLoadCommentView() {
        return commentBinding.btnLoadComment;
    }
}

