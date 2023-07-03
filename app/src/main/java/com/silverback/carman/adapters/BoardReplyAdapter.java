package com.silverback.carman.adapters;

import static com.silverback.carman.BoardActivity.PAGING_REPLY;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.common.collect.Lists;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardCommentPopupBinding;
import com.silverback.carman.databinding.BoardItemviewReplyBinding;
import com.silverback.carman.dialogs.PostBlockDialog;
import com.silverback.carman.dialogs.PostReportDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.PopupDropdownUtil;

import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class BoardReplyAdapter extends RecyclerView.Adapter<BoardReplyAdapter.ViewHolder> {

    final LoggingHelper log = LoggingHelperFactory.create(BoardReplyAdapter.class);

    private WeakReference<Context> weakContextRef;
    private FirebaseFirestore firestore;
    private ReplyCallback replyCallback;
    private BoardCommentAdapter.ViewHolder commentHolder;
    private AsyncListDiffer<DocumentSnapshot> mDiffer;
    private Query query;
    private DocumentReference viewerRef;
    private DocumentReference commentRef;
    private QuerySnapshot querySnapshot;
    private List<DocumentSnapshot> replyList;
    private FragmentManager fragmentManager;
    private LifecycleOwner lifecycleOwner;
    private SimpleDateFormat sdf;
    private String viewerId;
    private PopupDropdownUtil popupDropdownUtil;
    private BoardCommentPopupBinding popupBinding;

    private String block, unblock, replyContent;
    private String viewerName;

    // This boolean value is used to update the content when notifyItemRangeChanged() is called by
    // clicking the popup window block item.
    private boolean isBlocked;

    private boolean isReplyReported;

    public interface ReplyCallback {
        void onReplyRemoved(BoardCommentAdapter.ViewHolder holder);
        void notifyReplyReport(JSONObject jsonObject);
        void notifyReplyBlock(String replyId, boolean isBlocked);
    }

    // static instance using the lazy holder class which should be safe for multi-thread.
    private static class InnerReplyAdapterClazz {
        private static final BoardReplyAdapter sInstance = new BoardReplyAdapter();
    }

    public static BoardReplyAdapter getInstance() {
        return InnerReplyAdapterClazz.sInstance;
    }

    public void initReplyAdapter(ReplyCallback callback, FragmentManager fragmentManager,
                                 BoardCommentAdapter.ViewHolder holder, String viewerId,
                                 LifecycleOwner lifecycleOwner) {

        this.replyCallback = callback;
        this.commentHolder = holder;
        this.viewerId = viewerId;
        this.fragmentManager = fragmentManager;
        this.lifecycleOwner = lifecycleOwner;

        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_REPLY);
        replyList = new ArrayList<>();
        sdf = new SimpleDateFormat("MM.dd HH:mm", Locale.getDefault());

        viewerRef = firestore.collection("users").document(viewerId);
        viewerRef.get().addOnSuccessListener(doc -> {
            // Bug here when the user hasn't set the user name yet.
            List<?> viewerNames = (List<?>)doc.get("user_names");
            if(viewerNames != null) {
                log.i("viewer(user) name: %s", viewerName);
                viewerName = (String)viewerNames.get(0);
            }
//            assert viewerNames != null;
//            viewerName = (String)viewerNames.get(0);
        });
    }

    // AsyncListDiffer which computes the difference between two lists via DiffUtil on a background
    // thread.
    public void submitReplyList(List<DocumentSnapshot> replyList){
        mDiffer.submitList(Lists.newArrayList(replyList));//, recyclerListener::onRecyclerUpdateDone);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewReplyBinding replyBinding;
        public ViewHolder(View replyView) {
            super(replyView);
            this.replyBinding = BoardItemviewReplyBinding.bind(replyView);
        }

        TextView getUserNameView() { return replyBinding.tvUserName; }
        TextView getReplyContentView() { return replyBinding.tvReplyContent; }
        ImageView getReplyUserImage() { return replyBinding.imgReplyUser; }
        TextView getTimestampView() { return replyBinding.tvReplyTimestamp; }
        ImageView getOverflowView() { return replyBinding.imgReplyOverflow; }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View replyView = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.board_itemview_reply, parent, false
        );

        weakContextRef = new WeakReference<>(parent.getContext());
        block = weakContextRef.get().getString(R.string.board_popup_block);
        unblock = weakContextRef.get().getString(R.string.board_popup_unblock);
        return new ViewHolder(replyView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        log.i("binding");
        DocumentSnapshot doc = mDiffer.getCurrentList().get(position);
        String replyId = doc.getString("user_id");
        assert replyId != null;
        String replyContent = doc.getString("reply_content");

        setReplyUserProfile(replyId, holder.getUserNameView(), holder.getReplyUserImage());
        checkReplyUserIdBlocked(holder, replyId, replyContent);
        //holder.getReplyContentView().setText(replyContent);
        //checkReplyOwnerBlocked(replyId, replyContent, holder.getReplyContentView());

        final Date date = doc.getDate("timestamp");
        if(date != null) holder.getTimestampView().setText(sdf.format(date));

        holder.getOverflowView().setOnClickListener(v -> showReplyPopupWindow(v, holder, doc));

    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos, @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, pos, payloads);
        else {
            log.i("partial binding");

            for(Object obj : payloads) {
                if(obj instanceof String) {
                    DocumentSnapshot doc = mDiffer.getCurrentList().get(pos);
                    String commentId = (String)obj;

                    if(commentId.equals(doc.getString("user_id"))) {
                        log.i("isBlocked: %s", this.isBlocked);
                        if(isBlocked) {
                            String msg = weakContextRef.get().getString(R.string.board_blocked_post);
                            holder.replyBinding.tvReplyContent.setText(Html.fromHtml(msg));
                        } else holder.replyBinding.tvReplyContent.setText(doc.getString("reply_content"));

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

    public void queryCommentReply(DocumentReference commentRef, String field) {
        this.commentRef = commentRef;
        this.querySnapshot = null;
        replyList.clear();

        query = commentRef.collection("replies").orderBy(field, Query.Direction.DESCENDING);
        query.limit(PAGING_REPLY).get().addOnSuccessListener(querySnapshot -> {
            if(querySnapshot.isEmpty()) return;
            this.querySnapshot = querySnapshot;

            log.i("queried replyshot: %s", querySnapshot.size());
            for(DocumentSnapshot doc : querySnapshot) replyList.add(doc);
            submitReplyList(replyList);
        });


    }

    public void queryNextReply() {
        DocumentSnapshot lastVisible = querySnapshot.getDocuments().get(querySnapshot.size() - 1);
        query.startAfter(lastVisible).limit(PAGING_REPLY).get().addOnSuccessListener(nextShots -> {
            this.querySnapshot = nextShots;
            for(DocumentSnapshot comment : nextShots) replyList.add(comment);
            submitReplyList(replyList);

        }).addOnFailureListener(Throwable::printStackTrace);
    }

    private void setReplyUserProfile(String userId, TextView textView, ImageView imageView) {
       firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            if(user.get("user_names") != null) {
                List<?> names = (List<?>)user.get("user_names");
                assert names != null;
                textView.setText((String)names.get(names.size() - 1));
            }

            Uri userImage = null;
            if(user.getString("user_pic") != null) userImage = Uri.parse(user.getString("user_pic"));
            Glide.with(weakContextRef.get()).load(userImage)
                    .placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imageView);
       });
    }


    private void showReplyPopupWindow(View view, ViewHolder holder, DocumentSnapshot doc) {
        LayoutInflater inflater = LayoutInflater.from(view.getContext());
        View contentView = inflater.inflate(R.layout.board_comment_popup, holder.replyBinding.getRoot(), false);
        final String replyId = doc.getString("user_id");
        final String replyOwner = holder.getUserNameView().getText().toString();

        popupDropdownUtil = PopupDropdownUtil.getInstance();
        popupDropdownUtil.setInitParams(contentView, holder.getOverflowView(), doc);
        PopupWindow dropdown = popupDropdownUtil.createPopupWindow();

        popupBinding = BoardCommentPopupBinding.bind(contentView);
        isBlocked = (boolean)holder.itemView.getTag();
        // Set the item name of the popup window according to whether the post owner is enlisted in
        // the viewer's blocklist.
        String item = (isBlocked) ? weakContextRef.get().getString(R.string.board_popup_item2_unblock)
                : weakContextRef.get().getString(R.string.board_popup_item2_block);
        popupBinding.tvPopup2.setText(item);

        // Check if the report has been done by the user(viewer)
        checkReplyReported(doc.getReference().getPath(), viewerId);

        if(viewerId.equals(replyId)) {
            popupBinding.tvPopup1.setVisibility(View.VISIBLE);
            popupBinding.tvPopup2.setVisibility(View.GONE);
            popupBinding.tvPopup3.setVisibility(View.GONE);

            popupBinding.tvPopup1.setOnClickListener(v -> {
                doc.getReference().delete().addOnSuccessListener(Void -> {
                    commentRef.update("cnt_reply",FieldValue.increment(-1));
                    replyList.remove(holder.getBindingAdapterPosition());
                    submitReplyList(replyList);

                    replyCallback.onReplyRemoved(commentHolder);
                });
                dropdown.dismiss();
            });

        } else {
            // Block or unblock a reply
            popupBinding.tvPopup2.setOnClickListener(v -> {
                PostBlockDialog blockDialog = new PostBlockDialog();
                Bundle args = new Bundle();
                args.putBoolean("isBlocked", isBlocked);
                args.putString("postOwner", replyOwner);
                args.putString("category", "reply");
                blockDialog.setArguments(args);
                blockDialog.show(fragmentManager, blockDialog.getTag());

                fragmentManager.setFragmentResultListener("reply", lifecycleOwner, (req, res) -> {
                    // Update the reply if the reply id equals the
                    this.isBlocked = res.getBoolean("isBlocked");
                    notifyItemRangeChanged(0, getItemCount(), replyId);
                    replyCallback.notifyReplyBlock(replyId, isBlocked);
                });

                dropdown.dismiss();
            });

            // Report a reply
            popupBinding.tvPopup3.setOnClickListener(v -> {

                if(isReplyReported) {
                    String msg = weakContextRef.get().getString(R.string.board_report_reply);
                    Toast.makeText(weakContextRef.get(), msg, Toast.LENGTH_SHORT).show();
                    return;
                }

                PostReportDialog dialog = new PostReportDialog();
                Bundle args = new Bundle();
                args.putString("owner", replyOwner);
                args.putString("content", doc.getString("reply_content"));

                Date date = Objects.requireNonNull(doc.getTimestamp("timestamp")).toDate();
                String dateFormat = weakContextRef.get().getString(R.string.date_format_1);
                SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
                String postingDate = sdf.format(date);
                args.putString("date", postingDate);
                args.putString("category", "reply");

                dialog.setArguments(args);
                dialog.show(fragmentManager, dialog.getTag());

                fragmentManager.setFragmentResultListener("reply", lifecycleOwner, (req, res) -> {
                    String checkedReason = res.getString("checkedItem");
                    Map<String, Object> obj = new HashMap<>();
                    obj.put("postOwnerId", doc.getString("user_id"));
                    obj.put("postOwnerName", replyOwner);
                    obj.put("viewerId", viewerId);
                    obj.put("viewerName", viewerName);
                    obj.put("category", "reply");
                    obj.put("path", doc.getReference().getPath());
                    obj.put("reason", checkedReason);

                    replyCallback.notifyReplyReport(new JSONObject(obj));

                });

                dropdown.dismiss();
            });
        }


    }

    private static final DiffUtil.ItemCallback<DocumentSnapshot> DIFF_CALLBACK_REPLY =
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


    /**
     * When the reply switch changes, check if the user(viewer) blocklist contains the reply id and
     * block or unblock the reply.
     *
     * @param holder RecyclerView.ViewHolder
     * @param replyUserId reply owner's id
     * @param content reply content by the block or unblock state
     */
    private void checkReplyUserIdBlocked(ViewHolder holder, String replyUserId, String content) {
        viewerRef.collection("blocklist").document(replyUserId).get()
                .addOnSuccessListener(doc -> {
                    if(doc.exists()) isBlocked = Objects.requireNonNull(doc.getBoolean("isBlocked"));
                    holder.itemView.setTag(isBlocked);
                    if(isBlocked) {
                        String blocked = weakContextRef.get().getString(R.string.board_blocked_post);
                        holder.getReplyContentView().setText(Html.fromHtml(blocked));
                    } else holder.getReplyContentView().setText(content);

                }).addOnFailureListener(Throwable::printStackTrace);

        /*
        viewerRef.collection("blocklist").document(replyUserId).get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                DocumentSnapshot blockshot = task.getResult();
                this.isBlocked = blockshot.exists() && Objects.requireNonNull(blockshot.getBoolean("isBlocked"));
                // Tag is used to switch the popup window block item name b/w blocked and unblocked
                holder.itemView.setTag(isBlocked);

                if(isBlocked) {
                    String blocked = weakContextRef.get().getString(R.string.board_blocked_post);
                    holder.getReplyContentView().setText(Html.fromHtml(blocked));
                } else holder.getReplyContentView().setText(content);
            }
        });

         */
    }

    private void checkReplyReported(String replyPath, String viewerId) {
        final CollectionReference colref = firestore.collection("admin_report");
        colref.whereEqualTo("path", replyPath).limit(1).get().addOnCompleteListener(task -> {
            if(task.isComplete()) {
                QuerySnapshot querySnapshot = task.getResult();
                for(DocumentSnapshot doc : querySnapshot) {
                    if (doc.exists()) {
                        doc.getReference().collection("reporters").document(viewerId).get()
                                .addOnSuccessListener(snapshot -> isReplyReported = true)
                                .addOnFailureListener(e -> isReplyReported = false);
                        return;

                    } else isReplyReported = false;
                }
            }
        });
    }

    /**
     * This method is called when the popup window block item of the comment adapter clicks as
     * the reply list stays open in order to sync the boolean value, then the comment adapter
     * calls notifyItemRangeChanged() to block or unblock any reply if the reply id equals the
     * comment id.
     * @param isBlocked comment is blocked or unblocked by the comment popup window.
     */
    public void setReplyUserBlocked(boolean isBlocked) {
        this.isBlocked = isBlocked;
    }

}
