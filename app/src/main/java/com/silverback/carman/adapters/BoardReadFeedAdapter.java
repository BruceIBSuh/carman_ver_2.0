package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.PAGING_COMMENT;
import static com.silverback.carman.fragments.BoardReadFragment.BANNDER_ADMOB;
import static com.silverback.carman.fragments.BoardReadFragment.COMMENT_HEADER;
import static com.silverback.carman.fragments.BoardReadFragment.COMMENT_LIST;
import static com.silverback.carman.fragments.BoardReadFragment.DUMMY_VIEW;
import static com.silverback.carman.fragments.BoardReadFragment.POST_CONTENT;
import static com.silverback.carman.utils.Constants.MAX_COMMENT_LENGTH;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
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
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardReadCommentBinding;
import com.silverback.carman.databinding.BoardReadHeaderBinding;
import com.silverback.carman.databinding.BoardReadPostBinding;
import com.silverback.carman.databinding.MainContentAdsBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoardReadFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>  implements
        CompoundButton.OnCheckedChangeListener, TextWatcher {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardReadFeedAdapter.class);
    private final static int NUM_FEED = 4;

    private Context context;
    private final ReadFeedAdapterCallback callback;
    private final CustomPostingObject postingObj;
    private BoardReadPostBinding postBinding;
    private BoardReadHeaderBinding headerBinding;
    private BoardReadCommentBinding commentBinding;
    private MainContentAdsBinding adBinding;
    private final BoardCommentAdapter commentAdapter;

    private String comment;



    public interface ReadFeedAdapterCallback {
        void onPostEvaluation(boolean isLike);
        void onCommentSwitchChanged(boolean isChecked);
        void onCommentFocused(View view);
        void onCommentUpload(String comment);
        void onLoadComment();
    }

    public BoardReadFeedAdapter(CustomPostingObject postingObj, BoardCommentAdapter commentAdapter,
                                ReadFeedAdapterCallback callback) {

        this.postingObj = postingObj;
        this.callback = callback;
        this.commentAdapter = commentAdapter;
    }

    private static class PostContentViewHolder extends RecyclerView.ViewHolder {
        public PostContentViewHolder(View itemView) {
            super(itemView);
        }
    }

    /*
    private static class PostEvalViewHolder extends RecyclerView.ViewHolder {
        BoardReadEvalBinding evalBinding;
        public PostEvalViewHolder(View itemView) {
            super(itemView);
            this.evalBinding = BoardReadEvalBinding.bind(itemView);
        }
    }

     */

    private static class CommentHeaderViewHolder extends RecyclerView.ViewHolder {
        BoardReadHeaderBinding headerBinding;
        public CommentHeaderViewHolder(View itemView) {
            super(itemView);
            this.headerBinding = BoardReadHeaderBinding.bind(itemView);
        }

        TextView getCommentCountView() {
            return headerBinding.headerCommentCnt;
        }
        Button getCommentUpload() { return headerBinding.btnUploadComment; }
        EditText getCommentView() { return headerBinding.etComment; }
        TextView getTextNumber() { return headerBinding.tvNumText; }
        ImageButton getLikeButton() { return headerBinding.imgbtnLike; }
        ImageButton getDislikeButton() { return headerBinding.imgbtnDislike; }
        SwitchCompat getCommentSwitch() { return headerBinding.switchComment; }
    }

    /*
    public static class CommentInputViewHolder extends RecyclerView.ViewHolder {
        BoardReadInputBinding inputBinding;
        public CommentInputViewHolder(View itemView) {
            super(itemView);
            this.inputBinding = BoardReadInputBinding.bind(itemView);
        }

        //EditText getCommentInputView() { return inputBinding.etComment; }
    }

     */

    private static class CommentListViewHolder extends RecyclerView.ViewHolder {
        BoardReadCommentBinding commentBinding;
        public CommentListViewHolder(View itemView) {
            super(itemView);
            RecyclerView.LayoutParams layout = (RecyclerView.LayoutParams)itemView.getLayoutParams();
            layout.setMargins(0, 15, 0, 15);
            itemView.setLayoutParams(layout);
            this.commentBinding = BoardReadCommentBinding.bind(itemView);
        }

        RecyclerView getCommentRecyclerView() {
            return commentBinding.recyclerComments;
        }
        Button getLoadComment() { return commentBinding.btnLoadComment; }
    }

    public static class AdViewHolder extends RecyclerView.ViewHolder {
        public AdViewHolder(View itemView) {
            super(itemView);
        }
    }

    public static class EmptyViewHolder extends RecyclerView.ViewHolder{
        public EmptyViewHolder(View itemView) {
            super(itemView);
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        switch(viewType) {
            case POST_CONTENT:
                postBinding = BoardReadPostBinding.inflate(inflater, parent, false);
                return new PostContentViewHolder(postBinding.getRoot());

            case COMMENT_HEADER:
                headerBinding = BoardReadHeaderBinding.inflate(inflater, parent, false);
                headerBinding.switchComment.setOnCheckedChangeListener(this);
                headerBinding.etComment.addTextChangedListener(this);
                headerBinding.etComment.setOnFocusChangeListener((v, b) -> callback.onCommentFocused(v));

                return new CommentHeaderViewHolder(headerBinding.getRoot());

            case BANNDER_ADMOB:
                adBinding = MainContentAdsBinding.inflate(inflater, parent, false);
                return new AdViewHolder(adBinding.getRoot());

            case COMMENT_LIST:
                commentBinding = BoardReadCommentBinding.inflate(inflater, parent,false);
                LinearLayoutManager layout = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
                RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST,
                        0, ContextCompat.getColor(context, R.color.recyclerDivider));
                commentBinding.recyclerComments.setHasFixedSize(false); //due to banner plugin
                commentBinding.recyclerComments.setLayoutManager(layout);
                commentBinding.recyclerComments.addItemDecoration(divider);
                commentBinding.recyclerComments.setItemAnimator(new DefaultItemAnimator());
                commentBinding.recyclerComments.setAdapter(commentAdapter);

                return new CommentListViewHolder(commentBinding.getRoot());

            case DUMMY_VIEW: default:
                int px = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 200,
                        context.getResources().getDisplayMetrics());
                View emptyView = new View(context);
                emptyView.setBackgroundColor(Color.RED);
                emptyView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px));
                return new EmptyViewHolder(emptyView);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch(position) {
            case POST_CONTENT:
                readPostContent(postingObj);
                break;

            case COMMENT_HEADER:
                final CommentHeaderViewHolder headerHolder = (CommentHeaderViewHolder)holder;
                headerHolder.getCommentCountView().setText(String.valueOf(postingObj.cntComment));
                headerHolder.getCommentUpload().setOnClickListener(v -> {
                    callback.onCommentUpload(comment);
                    headerHolder.getCommentView().getText().clear();
                });
                headerHolder.getLikeButton().setOnClickListener(v -> callback.onPostEvaluation(true));
                headerHolder.getDislikeButton().setOnClickListener(v -> callback.onPostEvaluation(false));

                break;

            case COMMENT_LIST:
                final CommentListViewHolder commentHolder = (CommentListViewHolder)holder;
                //commentHolder.getCommentRecyclerView().setAdapter(commentAdapter);
                commentHolder.getLoadComment().setOnClickListener(v -> {
                    callback.onLoadComment();
                });

                break;

            case BANNDER_ADMOB:
                AdView adView = new AdView(context);
                adView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                adBinding.getRoot().addView(adView);

                WindowManager wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                Display display = wm.getDefaultDisplay();
                DisplayMetrics outMetrics = new DisplayMetrics();
                display.getMetrics(outMetrics);
                float pxWidth = outMetrics.widthPixels;
                float density = outMetrics.density;

                int adWidth = (int) (pxWidth / density);
                AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context,adWidth);

                AdRequest adRequest = new AdRequest.Builder().build();
                adView.setAdSize(adSize);
                adView.loadAd(adRequest);

                break;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            if(holder instanceof CommentHeaderViewHolder) {
                CommentHeaderViewHolder headerHolder = (CommentHeaderViewHolder) holder;
                for(Object obj : payloads) {
                    if(obj instanceof Integer) {
                        final String cntComment = String.valueOf(obj);
                        headerHolder.getCommentCountView().setText(cntComment);
                    } else if(obj instanceof CharSequence) {
                        int length = ((CharSequence) obj).length();
                        String textNum = String.format("%s/%s", length, MAX_COMMENT_LENGTH);
                        headerHolder.getTextNumber().setText(textNum);
                    }
                }
            } else if(holder instanceof CommentListViewHolder) {
                for(Object obj : payloads) {
                    if(obj instanceof Boolean) {
                        ((CommentListViewHolder)holder).getLoadComment().setVisibility(View.INVISIBLE);
                    }
                }
            }

        }

    }

    @Override
    public int getItemViewType(int position) {
        switch(position) {
            case 0: return POST_CONTENT;
            case 1: return BANNDER_ADMOB;
            case 2: return COMMENT_HEADER;
            case 3: return COMMENT_LIST;
            case 4: return DUMMY_VIEW;
            default: return -1;
        }
    }

    @Override
    public int getItemCount() {
        return NUM_FEED;
    }



    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        if(s.length() <= MAX_COMMENT_LENGTH) notifyItemChanged(COMMENT_HEADER, s);
        else Toast.makeText(context, "Text Limit", Toast.LENGTH_SHORT).show();
        this.comment = s.toString();

    }
    @Override
    public void afterTextChanged(Editable s) {}


    // Implement OnCheckedChangeListener of the comment switch button in the header, the value of
    // which is passed to onCommentSwitchChanged() of BoardReadFragment to expand and scroll the
    // fragment appbar and recyclerview.
    @Override
    public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {
        if(isChecked) {
            commentBinding.recyclerComments.setVisibility(View.VISIBLE);

            // Handle the visibility of the comment loading button in the bottom
            final String count = headerBinding.headerCommentCnt.getText().toString();
            if(postingObj.cntComment > PAGING_COMMENT) {
                commentBinding.btnLoadComment.setVisibility(View.VISIBLE);
            }

        } else {
            commentBinding.recyclerComments.setVisibility(View.GONE);
            commentBinding.btnLoadComment.setVisibility(View.GONE);
            commentAdapter.switchCommentReplyOff();
        }

        callback.onCommentSwitchChanged(isChecked);
    }


    private void readPostContent(CustomPostingObject obj) {
        // When an image is attached as the post writes, the line separator is supposed to put in at
        // before and after the image. That's why the regex contains the line separator in order to
        // get the right end position
        final String content = obj.postContent;
        final String REGEX_MARKUP = "\\[image_\\d]";
        final Matcher m = Pattern.compile(REGEX_MARKUP).matcher(content);
        final ConstraintLayout parent = postBinding.constraintPosting;

        int index = 0;
        int start = 0;
        int target;
        int prevImageId = 0;

        // Create LayoutParams using LinearLayout(RelativeLayout).LayoutParams, not using Constraint
        // Layout.LayoutParams. WHY?
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);

        // If the content contains images, which means any markup(s) exists in the content, the content
        // is split into parts of texts and images and connected to ConstraintSet separately.
        while(m.find()) {
            // Check whether the content starts w/ text or image, which depends on the value of start.
            String paragraph = content.substring(start, m.start());
            TextView tv = new TextView(context);
            tv.setId(View.generateViewId());
            tv.setText(paragraph);
            parent.addView(tv, params);
            target = (start == 0) ? postBinding.guideline.getId() : prevImageId;

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(tv.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(tv.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(tv.getId(), ConstraintSet.TOP, target, ConstraintSet.BOTTOM, 16);
            tvSet.applyTo(parent);

            ImageView imgView = new ImageView(context);
            imgView.setId(View.generateViewId());
            prevImageId = imgView.getId();
            parent.addView(imgView, params);

            ConstraintSet imgSet = new ConstraintSet();
            imgSet.clone(parent);
            imgSet.connect(imgView.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            imgSet.connect(imgView.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            imgSet.connect(imgView.getId(), ConstraintSet.TOP, tv.getId(), ConstraintSet.BOTTOM, 0);
            imgSet.applyTo(parent);

            // Consider to apply Glide thumbnail() method.
            Glide.with(context).asBitmap().load(obj.getPostImages().get(index))
                    .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC).fitCenter().into(imgView);

            start = m.end();
            index++;
        }

        // Coordinate the position b/w the last part, no matter what is imageview or textview in the content,
        // and the following recyclerview which shows any comment
        // Simple text w/o any image
        if(start == 0) {
            TextView simpleText = new TextView(context);
            simpleText.setId(View.generateViewId());
            simpleText.setText(content);
            parent.addView(simpleText, params);

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(simpleText.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(simpleText.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(simpleText.getId(), ConstraintSet.TOP, postBinding.guideline.getId(), ConstraintSet.BOTTOM, 16);
            tvSet.applyTo(parent);

        // Text after an image
        } else if(start < content.length()) {
            String lastParagraph = content.substring(start);
            log.i("text after an image: %s", lastParagraph.length());
            TextView lastView = new TextView(context);
            lastView.setId(View.generateViewId());
            lastView.setText(lastParagraph);
            parent.addView(lastView, params);

            ConstraintSet tvSet = new ConstraintSet();
            tvSet.clone(parent);
            tvSet.connect(lastView.getId(), ConstraintSet.START, parent.getId(), ConstraintSet.START, 16);
            tvSet.connect(lastView.getId(), ConstraintSet.END, parent.getId(), ConstraintSet.END, 16);
            tvSet.connect(lastView.getId(), ConstraintSet.TOP, prevImageId, ConstraintSet.BOTTOM, 0);
            tvSet.applyTo(parent);

        // No text after the last image
        } else if(start == content.length()) {
            log.i("image positioned at the last");
            ConstraintSet imageSet = new ConstraintSet();
            imageSet.clone(parent);
            imageSet.connect(parent.getId(), ConstraintSet.TOP, prevImageId, ConstraintSet.BOTTOM, 0);
            imageSet.applyTo(parent);
        }
    }

    public View getLoadCommentView() {
        return commentBinding.btnLoadComment;
    }


}
