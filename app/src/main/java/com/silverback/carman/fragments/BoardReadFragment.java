/*
 * Copyright (C) 2012 The Carman Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.silverback.carman.fragments;

import static android.content.Context.INPUT_METHOD_SERVICE;

import static com.silverback.carman.adapters.BoardReadFeedAdapter.COMMENT_HEADER;
import static com.silverback.carman.adapters.BoardReadFeedAdapter.COMMENT_LIST;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.TextUtils;
import android.text.style.AbsoluteSizeSpan;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.BoardCommentAdapter;
import com.silverback.carman.adapters.BoardReadFeedAdapter;
import com.silverback.carman.databinding.BoardFragmentReadBinding;
import com.silverback.carman.databinding.BoardReadHeaderBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.QueryPostPaginationUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.ImageViewModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BoardReadFragment extends DialogFragment implements
        Toolbar.OnMenuItemClickListener,
        BoardReadFeedAdapter.ReadFeedAdapterCallback,
        BoardCommentAdapter.CommentAdapterListener,
        QueryPostPaginationUtil.OnQueryPaginationCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardReadFragment.class);

    private static final int STATE_COLLAPSED = 0;
    private static final int STATE_EXPANDED = 1;
    private static final int STATE_IDLE = 2;

    private FirebaseFirestore firestore;
    private CustomPostingObject postingObject;
    //private ListenerRegistration regListener;
    private QueryPostPaginationUtil queryPaginationUtil;
    private SharedPreferences mSettings;

    private BoardReadFeedAdapter boardReadFeedAdapter;
    private BoardCommentAdapter commentAdapter;

    private DocumentReference postRef;
    private List<DocumentSnapshot> commentShotList;
    private ApplyImageResourceUtil imgUtil;

    private ImageViewModel imgViewModel;
    private FragmentSharedModel sharedModel;

    private ArrayList<String> uriStringList, autofilter;
    private String documentId, viewerId, postOwnerId;
    private InputMethodManager imm;

    //private FragmentBoardReadBinding binding;
    private BoardFragmentReadBinding binding;
    private BoardReadHeaderBinding headerBinding;

    private SpannableStringBuilder autoTitle;
    private String pageTitle;
    private String autoEmblem;
    private String userPic;
    private int emblemRes;
    private int page, position;
    private int checkedPos;
    private int appbarOffset;
    private int cntComment, cntCompathy;
    private boolean isCommentVisible;
    private boolean hasCompathy;
    private boolean hasUserName;
    private boolean isReadMode;


    // Constructor default.
    public BoardReadFragment() {
        // Required empty public constructor
    }

    final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), this::getActivityResultCallback);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Arguments from either onPostItemClicked() in BoardPagerFragment or onClickPostingTitle()
        // in MainActivity
        if(getArguments() != null) {
            postingObject = getArguments().getParcelable("postingObj");
            assert postingObject != null;

            //isReadMode indicates that this fragment is initiated from MainContentFragment(true) or
            //BoardPagerFragment(false).
            isReadMode = getArguments().getBoolean("isReadMode", false);
            page = getArguments().getInt("page");
            position = getArguments().getInt("position");
            viewerId = getArguments().getString("viewerId");
            documentId = getArguments().getString("documentId");
            autoEmblem = getArguments().getString("autoEmblem");
            emblemRes = getArguments().getInt("emblemRes");
            postOwnerId = postingObject.userId;
            cntComment = postingObject.cntComment;
            cntCompathy = postingObject.cntCompathy;

            // If any image is attached to the post, put the image uris to ArrayList
            if(postingObject.getPostImages() != null) {
                uriStringList = new ArrayList<>(postingObject.getPostImages());
            }

            if(postingObject.autofilter != null && postingObject.autofilter.size() > 0) {
                //autofilter.clear();
                autofilter = new ArrayList<>(postingObject.autofilter);
            }
        }

        firestore = FirebaseFirestore.getInstance();
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        imgUtil = new ApplyImageResourceUtil(requireContext());
        imm = (InputMethodManager) requireContext().getSystemService(INPUT_METHOD_SERVICE);
        sharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        imgViewModel = new ViewModelProvider(requireActivity()).get(ImageViewModel.class);

        queryPaginationUtil = new QueryPostPaginationUtil(firestore, this);
        commentShotList = new ArrayList<>();

        commentAdapter = new BoardCommentAdapter(this, commentShotList, viewerId);
        boardReadFeedAdapter = new BoardReadFeedAdapter(postingObject, commentAdapter, this);

        String target = (page == BoardActivity.PostingBoard.NOTI.ordinal())?"admin_post":"user_post";
        postRef = firestore.collection(target).document(documentId);
        queryPaginationUtil.setCommentQuery(postRef, "timestamp");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // LifecycleOwner is required to call the popup dialog fragment as param
        commentAdapter.setViewLifecycleOwner(getViewLifecycleOwner());
        binding = BoardFragmentReadBinding.inflate(inflater, container, false);
        //headerBinding = BoardReadHeaderBinding.inflate(inflater, container, false);

        // Set the stand-alone toolabr which works in the same way that the action bar does in most
        // cases, but you do not set the toolbar to act as the action bar. In standalone mode, you
        // need to manually populate the toolbar with content and actions as follows. Also, the
        // navigation icon(back arrow) is handled in setToolbarTitleIcon().
        binding.toolbarBoardRead.setNavigationOnClickListener(view -> {
            if(isReadMode) startActivity(new Intent(requireActivity(), MainActivity.class));
            else dismiss();
        });

        pageTitle = getResources().getStringArray(R.array.board_tab_title)[page];
        autoTitle = ((BoardActivity)requireActivity()).getAutoClubTitle();

        // If the user(viewer) reads a user's own post , display the edit and the delete menu in
        // the toolbar, which should use MenuInflater and create menu dynimically.
        // It seems that neither onCreateOptionsMenu nor MenuProvider does work in DialogFragment.
        // Instead, use infalteMenu() and OnMenuItemClickListener
        //setHasOptionsMenu(true);
        if(postingObject.userId != null && postingObject.userId.equals(viewerId)) {
            binding.toolbarBoardRead.inflateMenu(R.menu.board_options_read);
            binding.toolbarBoardRead.setOnMenuItemClickListener(this);
        }

        // Attach the user image in the header, if any, using Glide. Otherwise, the blank image
        // is set.
        setUserProfile(postingObject, binding.tvUsername, binding.imgUserpic);

        // Show the auto emblem unless the user owns the post, in which the edit and delete menu
        // should be placed in the same position.
        log.i("postion and emblem:%s, %s", position, autoEmblem);
        showAutoClubEmblem(page);

        // Retreive the auto data from the server and set it to the view
        // UPADTE THE FIRESTORE FIELD NAMES REQUIRED !!
        //showPostOwnerAutoClub(binding.tvAutoinfo);

        binding.tvPostTitle.setText(postingObject.postTitle);

        String dateFormat = getString(R.string.date_format_3);
        SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
        String postDate = sdf.format(postingObject.timestamp);
        binding.tvPostingDate.setText(postDate);

        binding.tvCntComment.setText(String.valueOf(cntComment));
        binding.tvCntCompathy.setText(String.valueOf(cntCompathy));

        LinearLayoutManager layout = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
//        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST, 0,
//                ContextCompat.getColor(requireContext(), R.color.colorPrimary));
//        binding.recyclerReadFeed.addItemDecoration(divider);
        binding.recyclerReadFeed.setHasFixedSize(false);
        binding.recyclerReadFeed.setLayoutManager(layout);
        binding.recyclerReadFeed.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerReadFeed.setAdapter(boardReadFeedAdapter);

        // Event handler for buttons
        //binding.imgbtnComment.setOnClickListener(this);
        //binding.imgbtnLoadComment.setOnClickListener(this);
        //binding.imgbtnCompathy.setOnClickListener(view -> setCompathyCount());
        //binding.imgbtnSendComment.setOnClickListener(this);

        // Implements the abstract method of AppBarStateChangeListener to be notified of the state
        // of appbarlayout as it is scrolling, which changes the toolbar title and icon by the
        // scroling state.
        binding.appbarBoardRead.addOnOffsetChangedListener(new AppBarStateChangeListener() {
            @Override
            public void onStateChanged(AppBarLayout appBarLayout, int state) {
                int totalRange = appBarLayout.getTotalScrollRange();
                animToolbarTitleIcon(totalRange, state);
            }
        });

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        //Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // SET THE USER IMAGE ICON
        // ImageViewModel receives a drawable as LiveData from ApplyImageResourceUtil.applyGlideToDrawable()
        // in which Glide creates the custom target that translates an image fitting to a given
        // size and returns a drawable.
        imgViewModel.getGlideDrawableTarget().observe(this, drawable -> {
            binding.toolbarBoardRead.setLogo(drawable);
            binding.toolbarBoardRead.setContentInsetStartWithNavigation(0);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
    }
    @Override
    public void onPause() {
        super.onPause();
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
    }

    @Override
    public boolean onMenuItemClick(MenuItem menuItem) {
        if(menuItem.getItemId() == R.id.action_board_edit) {
            BoardEditFragment editFragment = new BoardEditFragment();
            Bundle editBundle = new Bundle();
            editBundle.putString("documentId", documentId);
            editBundle.putString("postTitle", postingObject.postTitle);
            editBundle.putString("postContent", postingObject.postContent);
            editBundle.putInt("position", position);

            if (uriStringList != null && uriStringList.size() > 0) {
                editBundle.putStringArrayList("uriImgList", uriStringList);
            }

            if(autofilter != null && autofilter.size() > 0){
                editBundle.putStringArrayList("autofilter", autofilter);
            }

            editFragment.setArguments(editBundle);
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .addToBackStack(null)
                    .replace(android.R.id.content, editFragment)
                    .commit();
            dismiss();
            return true;

        } else if(menuItem.getItemId() == R.id.action_board_delete) {
            String title = getString(R.string.board_alert_delete);
            String msg = getString(R.string.board_alert_msg);

            DialogFragment fragment = CustomDialogFragment.newInstance(title, msg, Constants.BOARD);
            getChildFragmentManager().setFragmentResultListener("removePost", fragment, (req, res) -> {
                //if(req.matches("removePost") && (res.getBoolean("confirmed"))) {
                if(res.getBoolean("confirmed")) {
                    postRef.delete().addOnSuccessListener(Void -> {
                        //sharedModel.getRemovedPosting().setValue(position);
                        sharedModel.getNotifyPostChanged().setValue(true);
                        dismiss();
                    }).addOnFailureListener(e -> {
                        sharedModel.getNotifyPostChanged().setValue(false);
                        e.printStackTrace();
                        dismiss();
                    });
                    /*
                    postRef.get().addOnSuccessListener(post -> {
                        sharedModel.getRemovedPosting().setValue(post);
                        postRef.delete().addOnSuccessListener(aVoid -> dismiss());
                    });

                     */
                }
            });

            fragment.show(getChildFragmentManager(), "removePost");
            return true;

        } else return false;
    }

    @Override
    public void onPostEvaluation(boolean isLike) {
        setCompathyCount(isLike);
//        if(isLike) setCompathyCount();
//        else log.i("dislike clicked");
    }

    @Override
    public void onCommentSwitchChanged(boolean isChecked) {
        if(!isChecked) {
            ((InputMethodManager)requireActivity().getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
            binding.appbarBoardRead.setExpanded(true, true);
            binding.recyclerReadFeed.smoothScrollToPosition(0);

        } else {
            if (commentAdapter.getItemCount() == postingObject.cntComment) {
                // No more comments queried makes the bottom commment button invisible
                boardReadFeedAdapter.notifyItemChanged(COMMENT_LIST, false);
            } else {
                // Queried comments makes the recyclerview scrolling down to the last comment
                binding.appbarBoardRead.setExpanded(false, true);
                binding.recyclerReadFeed.smoothScrollToPosition(boardReadFeedAdapter.getItemCount());
            }
        }
    }

    @Override
    public void onCommentFocused(View view) {
        checkUserName();
        if(!hasUserName) view.clearFocus();

//        binding.appbarBoardRead.setExpanded(false, true);
//        binding.recyclerReadFeed.smoothScrollToPosition(boardReadFeedAdapter.getItemViewType(COMMENT_HEADER));
    }

    @Override
    public void onCommentUpload(String comment) {
        if(TextUtils.isEmpty(comment)) {
            final String msg = getString(R.string.board_msg_no_comment);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
        } else uploadComment(comment);
    }

    @Override
    public void onLoadComment() {
        if(commentShotList.size() < postingObject.cntComment) {
            queryPaginationUtil.setNextCommentQuery();
        } else {
            String msg = getString(R.string.board_msg_no_comments);
            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            boardReadFeedAdapter.notifyItemChanged(COMMENT_LIST,  false);
        }
    }

    // Implement QueryPostPaginationUtil.OnQueryPaginationCallback overriding the follwoing methods
    // to show comments on the post by the pagination.
    @Override
    public void getFirstQueryResult(QuerySnapshot commentShots) {
        commentShotList.clear();
        //for(DocumentSnapshot comment : commentShots) commentShotList.add(comment);
        commentShotList.addAll(commentShots.getDocuments());
        commentAdapter.submitCommentList(commentShotList);
    }

    @Override
    public void getNextQueryResult(QuerySnapshot nextShots) {
        log.i("query next comments");
        commentShotList.addAll(nextShots.getDocuments());
        commentAdapter.submitCommentList(commentShotList);
        //binding.recyclerReadFeed.smoothScrollToPosition(2000);
    }

    @Override
    public void getLastQueryResult(QuerySnapshot lastShots) {
        commentShotList.addAll(lastShots.getDocuments());
        commentAdapter.submitCommentList(commentShotList);

        final String msg = getString(R.string.board_msg_no_comments);
        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        boardReadFeedAdapter.getLoadCommentView().setVisibility(View.GONE);

    }

    @Override
    public void getQueryErrorResult(Exception e) {
        Toast.makeText(getActivity(), e.getMessage(), Toast.LENGTH_SHORT).show();
    }

    // The BoardCommentAdapter.CommentAdapterListener interface impelemts the following methods
    @Override
    public void deleteComment(DocumentSnapshot doc) {
        postRef.update("cnt_comment", FieldValue.increment(-1)).addOnSuccessListener(bVoid -> {
            cntComment--;
            //if(cntComment <= PAGING_COMMENT) binding.imgbtnLoadComment.setVisibility(View.GONE);

            binding.tvCntComment.setText(String.valueOf(cntComment));

            // Update the comment count in BoardReadFragment.
            boardReadFeedAdapter.notifyItemChanged(COMMENT_HEADER, cntComment);

            // Update the comment count in BoardPagerFragment
            SparseIntArray sparseArray = new SparseIntArray(1);
            sparseArray.put(position, cntComment);
            sharedModel.getCommentCount().setValue(sparseArray);
        }).addOnFailureListener(Throwable::printStackTrace);
    }

    /**
     * Implements BoardCommentAdapter.CommentAdapterListener to add a new report or add a new
     * reporter to the admin_report collection.
     * @param jsonObject passed from either BoardCommentAdapter or BoardReplyAdapter as JSONObject
     */
    @Override
    public void notifyPostReport(JSONObject jsonObject) {
        Map<String, Object> object = new HashMap<>();
        final CollectionReference colref = firestore.collection("admin_report");
        try {
            String category = jsonObject.getString("category");
            String path = jsonObject.getString("path");
            String postOwnerId = jsonObject.getString("postOwnerId");
            String postOwnerName = jsonObject.getString("postOwnerName");
            String viewerId = jsonObject.getString("viewerId");
            String viewerName = jsonObject.getString("viewerName");
            String reason = jsonObject.getString("reason");


            colref.whereEqualTo("path", path).limit(1).get().addOnCompleteListener(task -> {
                if(task.isComplete()) {
                    QuerySnapshot querySnapshot = task.getResult();
                    DocumentReference documentReference;
                    for(DocumentSnapshot doc : querySnapshot) {
                        if (doc.exists()) {
                            documentReference = doc.getReference();
                            documentReference.update("count", FieldValue.increment(1));
                            object.put("viewerName", viewerName);
                            object.put("report_time", FieldValue.serverTimestamp());
                            object.put("reason", reason);
                            documentReference.collection("reporters").document(viewerId).set(object);
                            return;
                        }
                    }


                    object.put("category", category);
                    object.put("path", path);
                    object.put("postOwnerId", postOwnerId);
                    object.put("postOwnerName", postOwnerName);
                    object.put("count", 1);


                    colref.add(object).addOnSuccessListener(docref -> {
                        object.clear();
                        object.put("viewerName", viewerName);
                        object.put("report_time", FieldValue.serverTimestamp());
                        object.put("reason", reason);
                        docref.collection("reporters").document(viewerId).set(object);
                    }).addOnFailureListener(Throwable::printStackTrace);

                }
            });

        } catch(JSONException e) { e.printStackTrace(); }

    }

    @Override
    public void notifyPostBlock(String postOwnerId, boolean isBlocked) {
        Map<String, Object> object = new HashMap<>();
        object.put("isBlocked", isBlocked);
        object.put("timestamp", FieldValue.serverTimestamp());
        firestore.collection("users").document(viewerId).collection("blocklist")
                .document(postOwnerId).set(object);
    }

    @Override
    public void notifyNoReply() {
        final String msg = getString(R.string.board_msg_no_replies);
        //Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onReplySwitchChecked(int checkedPos, int bindingPos) {
        if(imm.isActive()) imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);

        // Hide the comment input if the reply switch turns on.
//        if(binding.etComment.isFocused()) {
//            binding.constraintComment.setVisibility(View.GONE);
//            isCommentVisible = false;
//        }

        this.checkedPos = bindingPos;
    }

    @Override
    public void onReplyContentFocused(View view) {
        checkUserName();
        if(!hasUserName) view.clearFocus();
    }


    // This abstract class notifies the state of the appbarlayout by implementing the listener.
    // The reason that the listener should be implemented first is that the listener notifies every
    // scrolling changes which keep the view being invalidated. The abstract class may, in turn,
    // receive changes and only notifies the specified state to the view.
    private abstract class AppBarStateChangeListener implements AppBarLayout.OnOffsetChangedListener {
        abstract void onStateChanged(AppBarLayout appBarLayout, int state);
        int mCurrentState = STATE_IDLE;

        @Override
        public final void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
            //log.i("offset changed: %s", verticalOffset);
            if (verticalOffset == 0) {
                if (mCurrentState != STATE_EXPANDED) onStateChanged(appBarLayout, STATE_EXPANDED);
                mCurrentState = STATE_EXPANDED;

            } else if (Math.abs(verticalOffset) == appBarLayout.getTotalScrollRange()) {
                if (mCurrentState != STATE_COLLAPSED) onStateChanged(appBarLayout, STATE_COLLAPSED);
                mCurrentState = STATE_COLLAPSED;

            } else {
                if(appbarOffset != verticalOffset) {
                    appbarOffset = verticalOffset;
                    onStateChanged(appBarLayout, STATE_IDLE);
                }
                mCurrentState = STATE_IDLE;
            }
        }
    }

    // Set the toolbar Icon and title as the appbarlayout is scrolling, which is notified by
    // AppBarStateChangeListener.
    private void animToolbarTitleIcon(int totalRange, int state) {
        SpannableString spannable = new SpannableString(postingObject.postTitle);
        int size = Math.abs(appbarOffset) / 6;
        int flag = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        spannable.setSpan(new AbsoluteSizeSpan(size), 0, spannable.length(), flag);
        binding.toolbarBoardRead.setTitle(spannable);

        switch(state) {
            case STATE_COLLAPSED:
                String userPic = TextUtils.isEmpty(postingObject.userPic)
                        ? Constants.imgPath + "ic_user_blank_gray"
                        : postingObject.userPic;

                imgUtil.applyGlideToDrawable(userPic, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgViewModel);

                // Handle click event in imgViewModel.getGlideDrawableTarget().observe()
                //binding.toolbarBoardRead.setOnClickListener(view -> dismiss());
                final int range = totalRange / 6;
                spannable.setSpan(new AbsoluteSizeSpan(range), 0, spannable.length(), flag);
                binding.toolbarBoardRead.setTitle(spannable);
                binding.toolbarBoardRead.setSubtitle(postingObject.userName);
                binding.toolbarBoardRead.setNavigationIcon(null);

                break;

            case STATE_EXPANDED:
                log.i("STATE_EXPANDED");
                binding.toolbarBoardRead.setNavigationIcon(R.drawable.ic_action_navigation);

                if(page == BoardActivity.PostingBoard.AUTOCLUB.ordinal()) {
                    log.i("auto club title and icon");
                    binding.toolbarBoardRead.setTitle(autoTitle);
                } else binding.toolbarBoardRead.setTitle(pageTitle);

                binding.toolbarBoardRead.setSubtitle("");
                binding.toolbarBoardRead.setLogo(null);
                break;

            case STATE_IDLE: break;

        }
    }

    // Method for uploading the comment to Firestore.
    private void uploadComment(String str) {
        Map<String, Object> comment = new HashMap<>();
        comment.put("cnt_reply", 0);
        //comment.put("comment", binding.etComment.getText().toString());
        comment.put("comment", str);
        comment.put("timestamp", FieldValue.serverTimestamp());
        comment.put("user_id", viewerId);

        postRef.collection("comments").add(comment).addOnSuccessListener(commentRef -> {
            queryPaginationUtil.setCommentQuery(postRef, "timestamp");
            postRef.update("cnt_comment", FieldValue.increment(1)).addOnSuccessListener(Void -> {
                cntComment++;
                binding.tvCntComment.setText(String.valueOf(cntComment));
                boardReadFeedAdapter.notifyItemChanged(COMMENT_HEADER, cntComment);
                // Update the number of comments in the posting adapter.
                SparseIntArray sparseArray = new SparseIntArray();
                sparseArray.put(position, cntComment);
                sharedModel.getCommentCount().setValue(sparseArray);
            });
        }).addOnFailureListener(Throwable::printStackTrace);

        imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        //binding.constraintComment.setVisibility(View.GONE);
        isCommentVisible = !isCommentVisible;
    }

    // Check if the user has already picked a post as favorite doing queries the compathy collection,
    // documents of which contains user ids
    private void setCompathyCount(boolean lsLike) {
        // Prevent repeated connection to Firestore every time when users click the button.
        final String msg = getString(R.string.board_msg_compathy);
        if(hasCompathy) {
            //Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            return;
        }

        final DocumentReference compathyRef = postRef.collection("compathy").document(viewerId);
        compathyRef.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();
                if(snapshot != null && snapshot.exists()) {
                    hasCompathy = true;
                    //Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                } else {
                    postRef.update("cnt_compathy", FieldValue.increment(1)).addOnSuccessListener(aVoid -> {
                        Map<String, Object> data = new HashMap<>();
                        data.put("timestamp", FieldValue.serverTimestamp());
                        compathyRef.set(data);

                        if(lsLike) cntCompathy++;
                        else cntCompathy--;

                        binding.tvCntCompathy.setText(String.valueOf(cntCompathy));

                    });
                }
            }
        });
    }

    // Show the user's autoclub as long as the user has set it.
    private void showPostOwnerAutoClub(TextView autoclub) {
        // for xxcluding the admin post.
        if(TextUtils.isEmpty(postOwnerId)) return;

        firestore.collection("users").document(postOwnerId).get().addOnSuccessListener(snapshot -> {
            if(snapshot.exists()) {
                String jsonAutoClub = snapshot.getString("auto_data");
                log.i("autoclub: %s", jsonAutoClub);
                if(jsonAutoClub == null) return;
                try {
                    JSONArray json = new JSONArray((jsonAutoClub));
                    if(json.length() == 0) return;

                    StringBuilder sb = new StringBuilder();
                    for(int i = 0; i < json.length(); i++) {
                        if(!json.isNull(i)) {
                        //if(!json.optString(i).equalsIgnoreCase("null")) {
                            sb.append(json.optString(i)).append(" ");
                        }
                    }
                    autoclub.setText(sb.toString());

                } catch(JSONException e) { e.printStackTrace(); }
            }

        }).addOnFailureListener(e -> log.e("query post owner failed: %s", e.getMessage()));
    }

    // Implement ActivityResultLauncher.ActivityResultCallback for setting the user name. The result
    // data sets hasUserName, the value of which should be true for writing any comment or reply.
    private void getActivityResultCallback(ActivityResult result) {
        log.i("activity oil: %s", result.getData());
        if(result.getData() != null) {
            String userName = result.getData().getStringExtra("userName");
            //if(TextUtils.isEmpty(userName)) hasUserName = true;
            hasUserName = TextUtils.isEmpty(userName);
        }
    }

    private void checkUserName() {
        String userName = mSettings.getString(Constants.USER_NAME, null);
        if (TextUtils.isEmpty(userName)) {
            Snackbar snackbar = Snackbar.make(binding.getRoot(),
                    getString(R.string.board_msg_username), Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.board_msg_action_setting, view -> {
                Intent intent = new Intent(getActivity(), SettingActivity.class);
                intent.putExtra("postingboard", Constants.REQUEST_BOARD_SETTING_USERNAME);
                activityResultLauncher.launch(intent);
            }).show();

        } else hasUserName = true;
    }

    public void setUserProfile(CustomPostingObject obj, TextView textView, ImageView imgView) {
    //public void setUserProfile(String userId, TextView textView, ImageView imageView) {
        // Handle the admin noti and tip page
        if(TextUtils.isEmpty(obj.userId)) {
            textView.setText(getString(R.string.board_posting_admin));
            Glide.with(this).load((Uri) null).placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imgView);
        } else {
            textView.setText(obj.userName);

            if(!TextUtils.isEmpty(obj.userPic)) {
                Uri imguri = Uri.parse(obj.userPic);
                Glide.with(this).load(imguri).fitCenter().circleCrop().into(imgView);
            } else {
                Glide.with(this).load((Uri)null).placeholder(R.drawable.ic_user_blank_white)
                        .fitCenter().circleCrop().into(imgView);
            }

            // Refactor to have the option to hide/show the autoclub and indicate how many menbers
            // in each tier in the autoclub page.
            if(page != BoardActivity.PostingBoard.AUTOCLUB.ordinal() && obj.autofilter != null) {
                log.i("autofilter: %s", autofilter);
                StringBuilder sb = new StringBuilder();
                sb.append(getString(R.string.board_header_club)).append(" ");
                for(String filter : obj.autofilter) sb.append(" ").append(filter);
                binding.tvAutoinfo.setText(sb.toString());
            }
        }

        /*
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            log.i("user names");
            if(user.get("user_names") != null) {
                log.i("queried names");
                List<?> names = (List<?>)user.get("user_names");
                assert names != null;
                textView.setText((String)names.get(names.size() - 1));

            } else log.i("queried fail");

            // Set the user image
            Uri userImage = null;
            if(user.getString("user_pic") != null) userImage = Uri.parse(user.getString("user_pic"));
            Glide.with(this).load(userImage).placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imageView);
        });

         */
    }

    // The autoclub page shows its auto emblem instead of indicating the post owner's autoclub in
    // other pages.
    private void showAutoClubEmblem(int page) {
        if(page != BoardActivity.PostingBoard.AUTOCLUB.ordinal()) return;

        if(autofilter.get(0) != null  && !viewerId.matches(postOwnerId)) {
            ImageView imgview = binding.toobarEmblem;
            final int x = imgview.getMeasuredWidth();
            final int y = imgview.getMeasuredHeight();

            if(emblemRes > 0) imgview.setImageResource(emblemRes);
            else if(!TextUtils.isEmpty(autoEmblem)) {
                Uri uri = Uri.parse(autoEmblem);
                imgUtil.applyGlideToEmblem(uri, x, y, imgview);

            } else {
                Glide.with(this).load((Uri) null)
                        .placeholder(R.drawable.ic_car_blank_white)
                        .fitCenter().circleCrop().into(imgview);
            }
        }

    }


}
