package com.silverback.carman.adapters;

import static android.content.Context.INPUT_METHOD_SERVICE;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.Spanned;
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
import androidx.core.text.HtmlCompat;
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
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardCommentPopupBinding;
import com.silverback.carman.databinding.BoardItemviewCommentBinding;
import com.silverback.carman.dialogs.PostBlockDialog;
import com.silverback.carman.dialogs.PostReportDialog;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.PopupDropdownUtil;
import com.silverback.carman.utils.RecyclerItemDecoUtil;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class BoardCommentAdapter extends RecyclerView.Adapter<BoardCommentAdapter.ViewHolder> implements
        BoardReplyAdapter.ReplyCallback {

    private final CommentAdapterListener commentListener;
    private final FirebaseFirestore firestore;
    private final FirebaseRemoteConfig config;
    private final AsyncListDiffer<DocumentSnapshot> mDiffer;
    private final List<DocumentSnapshot> commentList;
    private final RecyclerItemDecoUtil divider;
    private final SimpleDateFormat sdf;
    private final InputMethodManager imm;
    private LifecycleOwner lifecycleOwner;

    private final Context context;
    private final DocumentReference viewerRef;
    private final PopupDropdownUtil popupUtil;
    private BoardReplyAdapter replyAdapter;
    private final FragmentManager fragmentManager;
    private final String viewerId;
    private String viewerName;
    private int checkedPos;
    private boolean isBlocked;
    private boolean isCommentReported;
    private final int pagingReply;

    public interface CommentAdapterListener {
        void onReplyClicked(View view);
        void deleteComment(DocumentSnapshot snapshot);
        void notifyPostReport(JSONObject jsonObject);
        void notifyPostBlock(String commentOwnerId, boolean isBlocked);
        void notifyNoReply();
        void onReplySwitchChecked(int checkedPos, int bindingPos);
    }

    public BoardCommentAdapter(BoardReadFragment fragment,
                               FirebaseFirestore firestore, FirebaseRemoteConfig config,
                               List<DocumentSnapshot> commentList,
                               String viewerId) {

        this.context = fragment.getContext();
        this.firestore = firestore;
        this.config = config;
        this.commentList = commentList;
        this.commentListener = fragment;
        this.viewerId = viewerId;
        fragmentManager = fragment.getChildFragmentManager();

        pagingReply = (int)config.getLong("paging_reply");


        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_COMMENT);
        popupUtil = PopupDropdownUtil.getInstance();
        sdf = new SimpleDateFormat("MM.dd HH:mm", Locale.getDefault());
        imm = ((InputMethodManager)fragment.requireContext().getSystemService(INPUT_METHOD_SERVICE));
        divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST,
                0, ContextCompat.getColor(fragment.requireContext(), R.color.bgDivider));

        viewerRef = firestore.collection("users").document(viewerId);
        viewerRef.get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                DocumentSnapshot doc = task.getResult();
                if(doc.exists()) {
                    List<?> viewerNames = (List<?>)doc.get("user_names");
                    if(viewerNames != null && !viewerNames.isEmpty()) viewerName = (String)viewerNames.get(0);
                    else viewerName = Objects.requireNonNull(context).getString(R.string.def_autoname);
                }
            }
        });
    }

    public void submitCommentList(List<DocumentSnapshot> snapshotList) {
        mDiffer.submitList(Lists.newArrayList(snapshotList));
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
            String content = commentBinding.tvCommentReply.getText().toString();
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

        commentBinding.switchReply.setOnCheckedChangeListener((v, isChecked) -> {
            int visible = (isChecked) ? View.VISIBLE : View.GONE;
            commentBinding.btnLoadReply.setVisibility(visible);
        });

        commentBinding.tvCommentReply.setOnClickListener(commentListener::onReplyClicked);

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

        int cntReply = Objects.requireNonNull(doc.getLong("cnt_reply")).intValue();
        holder.getReplyCountView().setText(String.valueOf(cntReply));

        checkCommentUserIdBlocked(holder, commentId, commentContent);

        holder.getOverflowView().setOnClickListener(v -> showCommentPopupWindow(holder, doc));
        holder.getSendReplyView().setOnClickListener(v -> uploadReplyToComment(holder, doc));
        holder.getLoadReplyButton().setOnClickListener(v -> loadNextReplies(doc));
        holder.getReplySwitchView().setOnCheckedChangeListener((v, isChecked) ->
                showCommentReply(holder, doc, isChecked, lifecycleOwner)
        );
    }

    @SuppressWarnings("deprecation")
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
                } else if(obj instanceof String commentId) {
                    DocumentSnapshot doc = mDiffer.getCurrentList().get(pos);
                    if(commentId.equals(doc.getString("user_id"))) {
                        if(isBlocked) {
                            String msg = context.getString(R.string.board_blocked_post);
                            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                Spanned spanned = HtmlCompat.fromHtml(msg, HtmlCompat.FROM_HTML_MODE_LEGACY);
                                holder.getCommentContentView().setText(spanned);
                            } else holder.getCommentContentView().setText(Html.fromHtml(msg));

                        } else holder.getCommentContentView().setText(doc.getString("comment"));

                        holder.itemView.setTag(isBlocked);
                    }
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    @Override
    public void onReplyRemoved(ViewHolder holder) {
        int cntReply = Integer.parseInt(holder.getReplyCountView().getText().toString());
        cntReply--;
        holder.getReplyCountView().setText(String.valueOf(cntReply));
    }

    @Override
    public void notifyReplyReport(JSONObject jsonObject) {
        commentListener.notifyPostReport(jsonObject);
    }

    @Override
    public void notifyReplyBlock(String replyId, boolean isBlocked) {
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
                    .placeholder(R.drawable.ic_user_blank)
                    .fitCenter().circleCrop().into(imageView);
        });
    }

    private void showCommentReply(ViewHolder holder, DocumentSnapshot doc, boolean isChecked,
                                  LifecycleOwner lifecycleOwner) {
        if(isChecked) {
            replyAdapter = BoardReplyAdapter.getInstance();
            replyAdapter.initReplyAdapter(this, firestore, config, fragmentManager, holder, viewerId, lifecycleOwner);

            LinearLayoutManager layout = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
            holder.getRecyclerReplyView().setLayoutManager(layout);
            holder.getRecyclerReplyView().addItemDecoration(divider);
            holder.getRecyclerReplyView().setHasFixedSize(false);
            holder.getRecyclerReplyView().setItemAnimator(new DefaultItemAnimator());
            holder.getRecyclerReplyView().setAdapter(replyAdapter);

            holder.commentBinding.layoutReplyHeader.setVisibility(View.VISIBLE);

            final long cntReply = Objects.requireNonNull(doc.getLong("cnt_reply"));
            if(cntReply > 0) replyAdapter.queryCommentReply(doc.getReference(), "timestamp");

            int visible = (cntReply > pagingReply) ? View.VISIBLE : View.GONE;
            holder.commentBinding.btnLoadReply.setVisibility(visible);

            if(checkedPos != holder.getBindingAdapterPosition()){
                notifyItemChanged(checkedPos, false);
                commentListener.onReplySwitchChecked(checkedPos, holder.getBindingAdapterPosition());
                checkedPos = holder.getBindingAdapterPosition();
            }

        } else {
            holder.commentBinding.layoutReplyHeader.setVisibility(View.GONE);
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

            holder.commentBinding.tvCommentReply.clearFocus();
            holder.commentBinding.tvCommentReply.setText(null);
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

        popupUtil.setInitParams(view, holder.getOverflowView());
        PopupWindow dropdown = popupUtil.createPopupWindow();


        BoardCommentPopupBinding binding = BoardCommentPopupBinding.bind(view);
        this.isBlocked = (boolean)holder.itemView.getTag();
        String itemName = (isBlocked)
                ? context.getString(R.string.board_popup_item2_unblock)
                : context.getString(R.string.board_popup_item2_block);
        binding.tvPopup2.setText(itemName);

        checkCommentReported(doc.getReference().getPath(), viewerId);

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

                fragmentManager.setFragmentResultListener("comment", lifecycleOwner, (req, res) ->{
                    this.isBlocked = res.getBoolean("isBlocked");
                    holder.itemView.setTag(isBlocked);

                    notifyItemRangeChanged(0, getItemCount(), commentId);
                    commentListener.notifyPostBlock(commentId, isBlocked);

                    if(replyAdapter != null) {
                        replyAdapter.setReplyUserBlocked(isBlocked);
                        replyAdapter.notifyItemRangeChanged(0, replyAdapter.getItemCount(), commentId);
                    }

                });

                dropdown.dismiss();
            });

            binding.tvPopup3.setOnClickListener(v -> {
                if(isCommentReported) {
                    String msg = context.getString(R.string.board_report_comment);
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                    return;
                }


                PostReportDialog dialog = new PostReportDialog();
                Bundle args = new Bundle();
                args.putString("owner", commentOwner);
                args.putString("content", doc.getString("comment"));
                Date date = Objects.requireNonNull(doc.getTimestamp("timestamp")).toDate();
                String dateFormat = context.getString(R.string.date_format_1);
                SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
                String postingDate = sdf.format(date);
                args.putString("date", postingDate);
                args.putString("category", "comment");
                dialog.setArguments(args);
                dialog.show(fragmentManager, dialog.getTag());
                dropdown.dismiss();

                fragmentManager.setFragmentResultListener("comment", lifecycleOwner, (req, res) -> {
                    String checkedReason = res.getString("checkedItem");
                    Map<String, Object> obj = new HashMap<>();
                    obj.put("postOwnerId", doc.getString("user_id"));
                    obj.put("postOwnerName", commentOwner);
                    obj.put("viewerId", viewerId);
                    obj.put("viewerName", viewerName);
                    obj.put("category", "comment");
                    obj.put("path", doc.getReference().getPath());
                    obj.put("reason", checkedReason);

                    commentListener.notifyPostReport(new JSONObject(obj));
                });

            });
        }
    }

    private static final DiffUtil.ItemCallback<DocumentSnapshot> DIFF_CALLBACK_COMMENT =
            new DiffUtil.ItemCallback<>() {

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


    public void switchCommentReplyOff(){
        notifyItemChanged(checkedPos, true);
    }


    public void setViewLifecycleOwner(LifecycleOwner lifecyclerOwner) {
        this.lifecycleOwner = lifecyclerOwner;
    }


    @SuppressWarnings("deprecation")
    public void checkCommentUserIdBlocked(ViewHolder holder, String commentId, String content) {
        viewerRef.collection("blocklist").document(commentId).get()
                .addOnSuccessListener(doc -> {
                    if(doc.exists()) this.isBlocked = Objects.requireNonNull(doc.getBoolean("isBlocked"));
                    else this.isBlocked = false;

                    if (isBlocked) {
                        String msgBlocked = context.getString(R.string.board_blocked_post);
                        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            Spanned spanned = HtmlCompat.fromHtml(msgBlocked, HtmlCompat.FROM_HTML_MODE_LEGACY);
                            holder.getCommentContentView().setText(spanned);
                        } else holder.getCommentContentView().setText(Html.fromHtml(msgBlocked));

                    } else holder.getCommentContentView().setText(content);

                    holder.itemView.setTag(isBlocked);

                }).addOnFailureListener(Throwable::printStackTrace);
    }

    private void checkCommentReported(String commentPath, String viewerId) {
        final CollectionReference colref = firestore.collection("admin_report");
        colref.whereEqualTo("path", commentPath).get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                QuerySnapshot querySnapshot = task.getResult();
                for(DocumentSnapshot doc : querySnapshot) {
                    if (doc.exists()) {
                        doc.getReference().collection("reporters").document(viewerId).get()
                                .addOnSuccessListener(snapshot -> isCommentReported = true)
                                .addOnFailureListener(e -> isCommentReported = false);
                    } else isCommentReported = false;
                }
            }
        });

    }
}
