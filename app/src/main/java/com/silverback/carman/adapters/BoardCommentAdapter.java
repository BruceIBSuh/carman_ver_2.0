package com.silverback.carman.adapters;

import static android.content.Context.INPUT_METHOD_SERVICE;
import static com.silverback.carman.BoardActivity.PAGING_REPLY;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.snackbar.Snackbar;
import com.google.common.collect.Lists;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardCommentPopupBinding;
import com.silverback.carman.databinding.BoardItemviewCommentBinding;
import com.silverback.carman.dialogs.PostBlockDialog;
import com.silverback.carman.dialogs.PostReportDialog;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PopupDropdownUtil;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class BoardCommentAdapter extends RecyclerView.Adapter<BoardCommentAdapter.ViewHolder> implements
        BoardReplyAdapter.ReplyCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardCommentAdapter.class);

    private BoardItemviewCommentBinding commentBinding;
    private final CommentAdapterListener commentListener;
    private final FirebaseFirestore firestore;
    private final AsyncListDiffer<DocumentSnapshot> mDiffer;
    private final List<DocumentSnapshot> commentList;
    //private final PopupDropdownUtil popupDropdownUtil;
    private final RecyclerItemDecoUtil divider;
    private final SimpleDateFormat sdf;
    private final InputMethodManager imm;
    private LifecycleOwner lifecycleOwner;

    private final Context context;
    //private final Context styleWrapper; // for the PopupMenu
    //private final ArrayAdapter arrayCommentAdapter;
    private final DocumentReference viewerRef;
    private PopupDropdownUtil popupUtil;
    private BoardReplyAdapter replyAdapter;
    private final FragmentManager fragmentManager;
    //private ListPopupWindow popupWindow;
    private final String viewerId;
    private String viewerName;
    private int cntReply;
    private int checkedPos;
    private boolean isBlocked;


    public interface CommentAdapterListener {
        void deleteComment(DocumentSnapshot snapshot);
        void notifyCommentReport(DocumentSnapshot commentShot);
        void notifyReplyReport(DocumentSnapshot replyshot);
        void notifyPostBlock(String commentOwnerId, boolean isBlocked);
        void notifyNoReply();
        void onReplySwitchChecked(int checkedPos, int bindingPos);
        void onReplyContentFocused(View view);
    }

    /**
     * @param fragment Parent DialogFragment
     * @param commentList Queried comment list
     * @param viewerId userId which shouldn't be confused with the commentId, comment owner id.
     */
    public BoardCommentAdapter(BoardReadFragment fragment, List<DocumentSnapshot> commentList,
                               String viewerId) {
        this.context = fragment.getContext();
        this.commentList = commentList;
        this.commentListener = (CommentAdapterListener)fragment;
        this.viewerId = viewerId;
        fragmentManager = fragment.getChildFragmentManager();

        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_COMMENT);
        //popupDropdownUtil = PopupDropdownUtil.getInstance();
        divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST,
                0, ContextCompat.getColor(fragment.requireContext(), R.color.recyclerDivider));

        sdf = new SimpleDateFormat("MM.dd HH:mm", Locale.getDefault());
        imm = ((InputMethodManager)fragment.requireContext().getSystemService(INPUT_METHOD_SERVICE));

        // Get the user name(viewer name) w/ the user(viewer) id
        viewerRef = firestore.collection("users").document(viewerId);
        viewerRef.get().addOnSuccessListener(doc -> {
            List<?> viewerNames = (List<?>)doc.get("user_names");
            assert viewerNames != null;
            viewerName = (String)viewerNames.get(0);
        });

        popupUtil = PopupDropdownUtil.getInstance();
    }

    // Update the adapter using AsyncListDiffer.ItemCallback<T>
    public void submitCommentList(List<DocumentSnapshot> snapshotList) {
        mDiffer.submitList(Lists.newArrayList(snapshotList));//, recyclerListener::onRecyclerUpdateDone);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewCommentBinding commentBinding;
        public ViewHolder(BoardItemviewCommentBinding commentBinding) {
            super(commentBinding.getRoot());
            this.commentBinding = commentBinding;
        }

        TextView getUserNameView() { return commentBinding.tvCommentUser; }
        ImageView getUserImageView() { return commentBinding.imgCommentUser; }
        TextView getTimestampView() { return commentBinding.tvCommentTimestamp; }
        TextView getReplyCountView() { return commentBinding.headerReplyCnt; }
        TextView getCommentContentView() { return commentBinding.tvCommentContent; }
        ImageView getOverflowView() { return commentBinding.imgOverflow; }
        Button getSendReplyView() { return commentBinding.btnRegisterReply; }
        RecyclerView getRecyclerReplyView() { return commentBinding.recyclerviewReply; }
        SwitchCompat getReplySwitchView() { return commentBinding.switchReply; }
        Button getLoadReplyButton() { return commentBinding.btnLoadReply; }

        String getReplyContent() {
            String content = commentBinding.etCommentReply.getText().toString();
            if(TextUtils.isEmpty(content)) {
                Snackbar.make(commentBinding.getRoot(), "no content", Snackbar.LENGTH_SHORT).show();
                return null;
            } else return content;
        }

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        BoardItemviewCommentBinding commentBinding = BoardItemviewCommentBinding.inflate(
                LayoutInflater.from(context), parent, false);

        commentBinding.etCommentReply.setOnFocusChangeListener((v, isFocused) -> {
            // Check if the name exists, the method of which is defined in BoardReadFragment.
            if(isFocused) commentListener.onReplyContentFocused(v);
        });

        commentBinding.switchReply.setOnCheckedChangeListener((v, isChecked) -> {
            int visible = (isChecked) ? View.VISIBLE : View.GONE;
            commentBinding.btnLoadReply.setVisibility(visible);
        });


        return new ViewHolder(commentBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentSnapshot doc = mDiffer.getCurrentList().get(position);
        String commentContent = doc.getString("comment");

        String commentId = doc.getString("user_id");
        assert commentId != null;

        setCommentUserProfile(commentId, holder.getUserNameView(), holder.getUserImageView());

        final Date date = doc.getDate("timestamp");
        if(date != null) holder.getTimestampView().setText(sdf.format(date));

        // Try-catch should be temporarily put here.
        cntReply = Objects.requireNonNull(doc.getLong("cnt_reply")).intValue();
        holder.getReplyCountView().setText(String.valueOf(cntReply));

        // Set the post content
        holder.getCommentContentView().setText(commentContent);
        viewerRef.collection("blocklist").document(commentId).get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                DocumentSnapshot blockshot = task.getResult();
                this.isBlocked = blockshot.exists() && Objects.requireNonNull(blockshot.getBoolean("isBlocked"));
                log.i("comment is blocked: %s", isBlocked);
                holder.itemView.setTag(isBlocked);

                checkCommentOwnerBlocked(commentId, commentContent, holder.getCommentContentView());
                log.i("check isblocked: %s", isBlocked);
            }
        });


        // Set the content view based on whether the comment post owner is blocked by the viewer,
        // which is always working with the reply adapter.



        holder.getOverflowView().setOnClickListener(v -> showCommentPopupWindow(holder, doc));
        holder.getSendReplyView().setOnClickListener(v -> uploadReplyToComment(holder, doc));
        holder.getLoadReplyButton().setOnClickListener(v -> loadNextReplies(doc));
        holder.getReplySwitchView().setOnCheckedChangeListener((v, isChecked) ->
                showCommentReply(holder, doc, isChecked, lifecycleOwner)
        );


    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos, @NonNull List<Object> payloads){
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, pos, payloads);
        } else {
            for(Object obj : payloads) {
                if(obj instanceof Boolean) {
                    holder.commentBinding.switchReply.setChecked(false);

                } else if(obj instanceof Integer) {
                    holder.getReplyCountView().setText(String.valueOf(payloads.get(0)));

                } else if(obj instanceof String) {
                    DocumentSnapshot doc = mDiffer.getCurrentList().get(pos);
                    String commentId = (String)obj;
                    if(commentId.equals(doc.getString("user_id"))) {
                    //if(Objects.requireNonNull(doc.getString("user_id")).equals(obj)) {
                        if(isBlocked) {
                            String msg = context.getString(R.string.board_blocked_post);
                            holder.getCommentContentView().setText(Html.fromHtml(msg));
                        } else holder.getCommentContentView().setText(doc.getString("comment"));

                    } //else holder.getCommentContentView().setText(commentContent);
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    // Implement BoardReplyAdapter.ReplyCallback to update the number of replies.
    @Override
    public void onReplyRemoved(ViewHolder holder) {
        int cntReply = Integer.parseInt(holder.getReplyCountView().getText().toString());
        cntReply--;
        holder.getReplyCountView().setText(String.valueOf(cntReply));
    }

    @Override
    public void notifyReplyBlock(String replyId, boolean isBlocked) {
        log.i("notifyReplyBlock:%s", replyId);
//        this.isBlocked = isBlocked;
//        Map<String, Object> object = new HashMap<>();
//        object.put("isBlocked", isBlocked);
//        object.put("timestamp", FieldValue.serverTimestamp());
//        viewerRef.collection("blocklist").document(replyId).set(object);

        // To update the commment list if the replyId equals any comment owner id.
        this.isBlocked = isBlocked;
        notifyItemRangeChanged(0, getItemCount(), replyId);

        commentListener.notifyPostBlock(replyId, isBlocked);
    }

    private void setCommentUserProfile(String userId, TextView textView, ImageView imageView) {
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            if(user.get("user_names") != null) {
                List<?> names = (List<?>)user.get("user_names");
                assert names != null;
                textView.setText((String)names.get(names.size() - 1));
            }

            Uri userImage = null;
            if(user.getString("user_pic") != null) userImage = Uri.parse(user.getString("user_pic"));
            Glide.with(context).load(userImage)
                    .placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imageView);
        });
    }

    // Implement the reply switch button method.
    private void showCommentReply(ViewHolder holder, DocumentSnapshot doc, boolean isChecked,
                                  LifecycleOwner lifecycleOwner) {
        if(isChecked) {
            // Create BoardReplyAdapter and set it to RecyclerView.
            replyAdapter = BoardReplyAdapter.getInstance();
            replyAdapter.initReplyAdapter(this, fragmentManager, holder, viewerId, lifecycleOwner);

            LinearLayoutManager layout = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
            holder.getRecyclerReplyView().setLayoutManager(layout);
            holder.getRecyclerReplyView().addItemDecoration(divider);
            holder.getRecyclerReplyView().setHasFixedSize(false);
            holder.getRecyclerReplyView().setItemAnimator(new DefaultItemAnimator());
            holder.getRecyclerReplyView().setAdapter(replyAdapter);

            // Set the visibility of the reply loading button
            holder.commentBinding.layoutReplyHeader.setVisibility(View.VISIBLE);

            final long cntReply = Objects.requireNonNull(doc.getLong("cnt_reply"));
            if(cntReply > 0) replyAdapter.queryCommentReply(doc.getReference(), "timestamp");

            int visible = (cntReply > PAGING_REPLY) ? View.VISIBLE : View.GONE;
            holder.commentBinding.btnLoadReply.setVisibility(visible);

            // One switch on, the other swich should be off.
            if(checkedPos != holder.getBindingAdapterPosition()){
                notifyItemChanged(checkedPos, false);
                commentListener.onReplySwitchChecked(checkedPos, holder.getBindingAdapterPosition());
                checkedPos = holder.getBindingAdapterPosition();
            }

        } else {
            holder.commentBinding.layoutReplyHeader.setVisibility(View.GONE);
            //holder.commentBinding.btnLoadReplies.setVisibility(View.GONE);
            if(imm.isActive()) imm.hideSoftInputFromWindow(holder.commentBinding.getRoot().getWindowToken(), 0);
        }

    }

    private void loadNextReplies(DocumentSnapshot doc) {
        final int cntReply = Objects.requireNonNull(doc.getLong("cnt_reply")).intValue();
        if(cntReply > replyAdapter.getItemCount()) replyAdapter.queryNextReply();
        else commentListener.notifyNoReply();
    }

    private void uploadReplyToComment(ViewHolder holder, DocumentSnapshot doc) {
        final DocumentReference commentRef = doc.getReference();
        final String content = holder.getReplyContent();
        if(TextUtils.isEmpty(content)) return;

        Map<String, Object> object = new HashMap<>();
        object.put("user_id", viewerId);
        object.put("timestamp", FieldValue.serverTimestamp());
        object.put("reply_content", content);

        commentRef.collection("replies").add(object).addOnSuccessListener(aVoid -> {
            replyAdapter.queryCommentReply(doc.getReference(), "timestamp");
            commentRef.update("cnt_reply", FieldValue.increment(1)).addOnSuccessListener(Void -> {
                int cntReply = Integer.parseInt(holder.getReplyCountView().getText().toString());
                cntReply++;
                holder.getReplyCountView().setText(String.valueOf(cntReply));
            });

            holder.commentBinding.etCommentReply.clearFocus();
            holder.commentBinding.etCommentReply.getText().clear();
            imm.hideSoftInputFromWindow(holder.commentBinding.getRoot().getWindowToken(), 0);
        });
    }

    private void showCommentPopupWindow(ViewHolder holder, DocumentSnapshot doc) {
        ViewGroup rootView = holder.commentBinding.getRoot();
        LayoutInflater inflater = LayoutInflater.from(rootView.getContext());
        View view = inflater.inflate(R.layout.board_comment_popup, rootView, false);

        final String commentId = doc.getString("user_id");
        assert commentId != null;

        final String commentOwner = holder.getUserNameView().getText().toString();

        //PopupDropdownUtil popupUtil = PopupDropdownUtil.getInstance();
        popupUtil.setInitParams(view, holder.getOverflowView(), doc);
        PopupWindow dropdown = popupUtil.createPopupWindow();
        log.i("popup util: %s", popupUtil.hashCode());

        BoardCommentPopupBinding binding = BoardCommentPopupBinding.bind(view);
        isBlocked = (boolean)holder.itemView.getTag();
        // Switch the block/unblock name in the popup window by whether the comment is blocked.
        log.i("menu item block check: %s", isBlocked);
        String itemName = (isBlocked)
                ? context.getString(R.string.board_popup_item2_unblock)
                : context.getString(R.string.board_popup_item2_block);
        binding.tvPopup2.setText(itemName);

        // When the viewerId(userId) equals the comment owner Id, show the delete item and the others
        // should be hidden.
        if(viewerId.equals(commentId)) {
            binding.tvPopup1.setVisibility(View.VISIBLE);
            binding.tvPopup2.setVisibility(View.GONE);
            binding.tvPopup3.setVisibility(View.GONE);

            binding.tvPopup1.setOnClickListener(v -> {
                doc.getReference().delete().addOnSuccessListener(aVoid -> {
                    commentList.remove(holder.getBindingAdapterPosition());
                    submitCommentList(commentList);
                    commentListener.deleteComment(doc);
                });

                dropdown.dismiss();
            });

        } else {
            binding.tvPopup2.setOnClickListener(v -> {
                PostBlockDialog blockDialog = new PostBlockDialog();
                Bundle args = new Bundle();
                args.putBoolean("isBlocked", isBlocked);
                args.putString("postOwner", commentOwner);
                args.putString("category", "comment");
                blockDialog.setArguments(args);
                blockDialog.show(fragmentManager, blockDialog.getTag());

                // Block or unblock a comment, the comment ownerId of which is add to the user(viewer)'s
                // blocklist collection.
                fragmentManager.setFragmentResultListener("comment", lifecycleOwner, (req, res) ->{
                    // Update the comment by whether it is blocked or not.
                    this.isBlocked = res.getBoolean("isBlocked");
                    notifyItemRangeChanged(0, getItemCount(), commentId);
                    // If there is any reply which has the same id with the comment owner id, the
                    // comment should be updated as well.
                    if(replyAdapter != null) {
                        //replyAdapter.notifyItemRangeChanged(0, replyAdapter.getItemCount(), commentOwner);
                        boolean isChecked = (checkedPos == holder.getBindingAdapterPosition());
                        showCommentReply(holder, doc, isChecked, lifecycleOwner);
                    }

                    // Notify the interface of the result to add or update the user(viewer) blocklist
                    commentListener.notifyPostBlock(commentId, isBlocked);



                    /*
                    if(isBlocked) {
                        Map<String, Object> object = new HashMap<>();
                        object.put("blocked", isBlocked);
                        object.put("timestamp", FieldValue.serverTimestamp());
                        viewerRef.collection("blocklist").document(commentId).set(object);
                    } else {
                        viewerRef.collection("blocklist").document(commentId).delete();
                    }

                    commentListener.notifyPostBlock(commentId, isBlocked);

                    //if(isBlocked) viewerRef.collection("blocklist").document(doc.getId()).set(object);
                    //else viewerRef.collection("blocklist").document(doc.getId()).update("isBlocked", isBlocked);
                    notifyItemRangeChanged(0, getItemCount(), commentId);

                    if(replyAdapter != null) {
                        //replyAdapter.notifyItemRangeChanged(0, replyAdapter.getItemCount(), commentOwner);
                        boolean isChecked = checkedPos == holder.getBindingAdapterPosition();
                        showCommentReply(holder, doc, isChecked, lifecycleOwner);
                    }

                     */

                });

                dropdown.dismiss();
            });

            // Report a comment wneh the comment infringes any regulations. The comment path is set
            // to the admin report collection with its full path.
            binding.tvPopup3.setOnClickListener(v -> {
                PostReportDialog dialog = new PostReportDialog();
                Bundle args = new Bundle();
                // Comments collection has the user_id field and should be required, which has been
                // done by setCommentUserProfie() and each holder has the value.
                args.putString("owner", commentOwner);
                args.putString("content", doc.getString("comment"));
                Date date = Objects.requireNonNull(doc.getTimestamp("timestamp")).toDate();
                String dateFormat = context.getString(R.string.date_format_1);
                SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
                String postingDate = sdf.format(date);
                args.putString("date", postingDate);

                // PostReportDialog receives the category value as requestKey, then send back
                // the result value to either BoardCommentAdapter or BoardReplyAdapter.
                args.putString("category", "comment");
                dialog.setArguments(args);
                dialog.show(fragmentManager, dialog.getTag());
                dropdown.dismiss();

                fragmentManager.setFragmentResultListener("comment", lifecycleOwner, (req, res) -> {
                    String checkedReason = res.getString("checkedItem");
                    commentListener.notifyCommentReport(doc);

                    Map<String, Object> obj = new HashMap<>();
                    obj.put("commentId", doc.getString("user_id"));
                    obj.put("commentName", commentOwner);
                    obj.put("viewerId", viewerId);
                    obj.put("viewerName", viewerName);
                    obj.put("category", "comment");
                    obj.put("path", doc.getReference().getPath());
                    obj.put("report", checkedReason);
                    obj.put("timestamp", FieldValue.serverTimestamp());

                    firestore.collection("admin_report").add(obj).addOnSuccessListener(docref -> {
                        Toast.makeText(context, "comment reported", Toast.LENGTH_SHORT).show();
                    });
                });

            });
        }
    }

    private static final DiffUtil.ItemCallback<DocumentSnapshot> DIFF_CALLBACK_COMMENT =
            new DiffUtil.ItemCallback<DocumentSnapshot>() {

        @Override
        public boolean areItemsTheSame(@NonNull DocumentSnapshot oldItem, @NonNull DocumentSnapshot newItem) {
            return oldItem.getId().equals(newItem.getId());
        }
        @Override
        public boolean areContentsTheSame(@NonNull DocumentSnapshot oldItem, @NonNull DocumentSnapshot newItem) {
            return oldItem.equals(newItem);
        }
        public Object getChangePayload(@NonNull DocumentSnapshot oldItem, @NonNull DocumentSnapshot newItem) {
            return super.getChangePayload(oldItem, newItem);
        }
    };

    // Turn off the reply switch, hiding the reply list, which is invoked when the comment switch is off
    // and defined in BoardReadFeedAdapter.
    public void switchCommentReplyOff(){
        notifyItemChanged(checkedPos, true);
    }


    public void setViewLifecycleOwner(LifecycleOwner lifecyclerOwner) {
        this.lifecycleOwner = lifecyclerOwner;
        //replyAdapter.setReplyLifecycleOwner(lifecyclerOwner);
    }

    public void checkCommentOwnerBlocked(String commentOwnerId, String content, TextView contentView) {
        if(isBlocked) {
            String postBlocked = context.getString(R.string.board_blocked_post);
            contentView.setText(Html.fromHtml(postBlocked));
        } else {
            contentView.setText(content);
        }



        /*
        viewerRef.collection("blocklist").document(commentOwnerId).get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                DocumentSnapshot doc = task.getResult();
//                if(!doc.exists()) {
//                    this.isBlocked = false;
//                    contentView.setText(content);
//                    return;
//                }


                if(doc.exists() && Objects.requireNonNull(doc.getBoolean("isBlocked"))) {
                //if(Boolean.TRUE.equals(doc.getBoolean("blocked"))) {
                        log.i("isBlocked");
                        this.isBlocked = true;
                        String postBlocked = context.getString(R.string.board_blocked_post);
                        contentView.setText(Html.fromHtml(postBlocked));

                } else {
                    log.i("unBlocked");
                    this.isBlocked = false;
                    contentView.setText(content);
                }


            }
        });

         */
    }
}
