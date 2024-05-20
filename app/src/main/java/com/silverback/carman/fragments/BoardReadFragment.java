package com.silverback.carman.fragments;

import static android.content.Context.INPUT_METHOD_SERVICE;
import static com.silverback.carman.adapters.BoardReadFeedAdapter.COMMENT_HEADER;
import static com.silverback.carman.adapters.BoardReadFeedAdapter.COMMENT_LIST;

import android.annotation.SuppressLint;
import android.app.ActionBar;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.storage.FirebaseStorage;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.SettingActivity;
import com.silverback.carman.adapters.BoardCommentAdapter;
import com.silverback.carman.adapters.BoardReadFeedAdapter;
import com.silverback.carman.databinding.BoardFragmentReadBinding;
import com.silverback.carman.dialogs.GeneralAlertDialog;
import com.silverback.carman.dialogs.MemoPadDialog;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.QueryPostPaginationUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.ImageViewModel;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class BoardReadFragment extends DialogFragment implements
        Toolbar.OnMenuItemClickListener,
        BoardReadFeedAdapter.ReadFeedAdapterCallback,
        BoardCommentAdapter.CommentAdapterListener,
        QueryPostPaginationUtil.OnQueryPaginationCallback {

    private static final int STATE_COLLAPSED = 0;
    private static final int STATE_EXPANDED = 1;
    private static final int STATE_IDLE = 2;

    private FirebaseFirestore firestore;
    private CustomPostingObject oPosting;
    private QueryPostPaginationUtil queryPaginationUtil;
    private SharedPreferences mSettings;

    private BoardReadFeedAdapter boardReadFeedAdapter;
    private BoardCommentAdapter commentAdapter;

    private DocumentReference postRef;
    private List<DocumentSnapshot> commentShotList;
    private ApplyImageResourceUtil imgUtil;

    private ImageViewModel imgViewModel;
    private FragmentSharedModel sharedModel;

    private View customView;

    private ArrayList<String> uriStringList, autofilter;
    private String documentId, viewerId, postOwnerId;
    private InputMethodManager imm;

    private DialogFragment generalDialogFragment;
    private BoardFragmentReadBinding binding;
    private SpannableStringBuilder autoTitle;
    private String pageTitle;
    private String autoEmblem;
    private int emblemRes;
    private int autoId;
    private int page, position;
    private int cntComment, cntCompathy;
    private boolean isCommentVisible;
    private boolean hasCompathy;
    private boolean hasUserName;
    private boolean isLinkedMode;
    private int youtubeWidth, youtubeHeight;
    private int maxCommentLength;
    private boolean isPostEditable;

    final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), this::getActivityResultCallback);

    public BoardReadFragment(){}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                oPosting = getArguments().getParcelable("postingObj", CustomPostingObject.class);
            } else oPosting = getArguments().getParcelable("postingObj");

            assert oPosting != null;

            isLinkedMode = getArguments().getBoolean("isLinkedMode", false);
            page = getArguments().getInt("page");
            position = getArguments().getInt("position");
            viewerId = getArguments().getString("viewerId");
            autoId = getArguments().getInt("autoId", autoId);
            documentId = getArguments().getString("documentId");
            autoEmblem = getArguments().getString("autoEmblem");
            emblemRes = getArguments().getInt("emblemRes");
            postOwnerId = oPosting.userId;
            cntComment = oPosting.cntComment;
            cntCompathy = oPosting.cntCompathy;

            uriStringList = new ArrayList<>();
            autofilter = new ArrayList<>();

            if(oPosting.getPostImages() != null && !oPosting.getPostImages().isEmpty()) {
                uriStringList.addAll(oPosting.getPostImages());
            }

            Log.d("uriStringList in Read", String.valueOf(uriStringList.size()));

            if(oPosting.autofilter != null && !oPosting.autofilter.isEmpty()) {
                autofilter.addAll(oPosting.autofilter);
            }
        }

        firestore = FirebaseFirestore.getInstance();
        FirebaseRemoteConfig config = FirebaseRemoteConfig.getInstance();
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        imgUtil = new ApplyImageResourceUtil(requireContext());
        imm = (InputMethodManager) requireContext().getSystemService(INPUT_METHOD_SERVICE);
        this.maxCommentLength = (int)FirebaseRemoteConfig.getInstance().getLong("post_comment_length");

        sharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        imgViewModel = new ViewModelProvider(requireActivity()).get(ImageViewModel.class);

        queryPaginationUtil = new QueryPostPaginationUtil(firestore, config, this);
        commentShotList = new ArrayList<>();

        commentAdapter = new BoardCommentAdapter(this, firestore, config, commentShotList, viewerId);
        boardReadFeedAdapter = new BoardReadFeedAdapter(oPosting, config, commentAdapter, this);

        String target = (page == BoardActivity.PostingBoard.NOTI.ordinal()) ? "admin_post" : "user_post";
        postRef = firestore.collection(target).document(documentId);
        queryPaginationUtil.setCommentQuery(postRef, "timestamp");

        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                dismiss();
            }
        });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        commentAdapter.setViewLifecycleOwner(getViewLifecycleOwner());
        binding = BoardFragmentReadBinding.inflate(inflater, container, false);
        pageTitle = getResources().getStringArray(R.array.board_tab_title)[page];

        if(page == BoardActivity.PostingBoard.AUTOCLUB.ordinal()) {
            autoTitle = ((BoardActivity)requireActivity()).getAutoClubTitle();
            showAutoClubEmblem();
        }

        binding.toolbarBoardRead.setNavigationOnClickListener(v -> {
            dismiss();
        });

        if(oPosting.userId != null && oPosting.userId.equals(viewerId)) {
            isPostEditable = true;
            binding.toolbarBoardRead.inflateMenu(R.menu.board_options_read);
            binding.toolbarBoardRead.setOnMenuItemClickListener(this);
        } else isPostEditable = false;

        setUserProfile(oPosting, binding.tvUsername, binding.imgUserpic);
        binding.tvPostTitle.setText(oPosting.postTitle);

        Date date = oPosting.timestamp;
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);

        String dateFormat = getString(R.string.date_format_9);
        SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.KOREAN);
        String postDate = sdf.format(oPosting.timestamp);
        binding.tvPostingDate.setText(postDate);

        binding.includePostReadNum.tvCntComment.setText(String.valueOf(cntComment));
        binding.includePostReadNum.tvCntCompathy.setText(String.valueOf(cntCompathy));

        LinearLayoutManager layout = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        binding.recyclerReadFeed.setHasFixedSize(false);
        binding.recyclerReadFeed.setLayoutManager(layout);
        binding.recyclerReadFeed.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerReadFeed.setAdapter(boardReadFeedAdapter);

        binding.appbarBoardRead.addOnOffsetChangedListener(new AppBarStateChangeListener() {
            @Override
            public void onStateChanged(AppBarLayout appBarLayout, int state) {
                binding.appbarBoardRead.post(() -> animToolbarTitleIcon(state));
            }
        });

        return binding.getRoot();
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        requireDialog().requestWindowFeature(Window.FEATURE_NO_TITLE);
        return requireDialog();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        DisplayMetrics metrics = requireContext().getResources().getDisplayMetrics();
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics windowMetrics = requireActivity().getWindowManager().getCurrentWindowMetrics();
            Insets insets = windowMetrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars());
            int x = windowMetrics.getBounds().width() - insets.left - insets.right;
            float density = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ?
                    windowMetrics.getDensity() : metrics.density;
            youtubeWidth = (int)(x / density);
        } else youtubeWidth = (int)(metrics.widthPixels / metrics.density);

        youtubeHeight = (youtubeWidth * 9) / 16;

        imgViewModel.getGlideDrawableTarget().observe(this, drawable -> {
            binding.toolbarBoardRead.setLogo(drawable);
            binding.toolbarBoardRead.setLogoDescription("usreImage");
            for(int i = 0; i < binding.toolbarBoardRead.getChildCount(); i++) {
                View childView = binding.toolbarBoardRead.getChildAt(i);
                if(!TextUtils.isEmpty(childView.getContentDescription())) {
                    childView.setOnClickListener(v -> dismiss());
                    break;
                }
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if(isLinkedMode) new Handler(Looper.getMainLooper()).postDelayed(this::dismiss, 100);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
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
            editBundle.putString("postTitle", oPosting.postTitle);
            editBundle.putString("postContent", oPosting.postContent);
            editBundle.putInt("autoId", autoId);
            editBundle.putInt("page", page);
            editBundle.putInt("position", position);
            editBundle.putStringArrayList("uriImgList", uriStringList);
            editBundle.putStringArrayList("autofilter", autofilter);

            editFragment.setArguments(editBundle);
            requireActivity().getSupportFragmentManager().beginTransaction()
                    //.addToBackStack("editFragment")
                    .replace(android.R.id.content, editFragment)
                    .commit();
            return true;

        } else if(menuItem.getItemId() == R.id.action_board_delete) {

            String title = getString(R.string.board_alert_delete);
            String msg = getString(R.string.board_alert_msg);

            if(generalDialogFragment == null || !generalDialogFragment.isAdded()) {
                generalDialogFragment = GeneralAlertDialog.newInstance(title, msg, Constants.BOARD);
                generalDialogFragment.show(getChildFragmentManager(), generalDialogFragment.getTag());
            } else return false;

            getChildFragmentManager().setFragmentResultListener("alert", generalDialogFragment, (req, res) -> {
                if(res.getBoolean("confirmed")) {
                    if(oPosting.postImages != null && oPosting.postImages.size() > 0) {
                        FirebaseStorage storage = FirebaseStorage.getInstance();
                        for(String url : oPosting.postImages) {
                            boolean isYouTube = url.contains("youtube") || url.contains("youtu.be");
                            if(!isYouTube) {
                                storage.getReferenceFromUrl(url).delete().addOnSuccessListener(aVoid -> {
                                    Log.d("attached image deleted", url);
                                }).addOnFailureListener(error -> {
                                    Log.d("Storage deletion failed", url);
                                });
                            }
                        }
                    }

                    postRef.delete().addOnSuccessListener(Void -> {
                        Log.d("deleted postRef", postRef.toString());
                        sharedModel.getDeletedPosting().setValue(true);
                        dismiss();

                    }).addOnFailureListener(e -> {
                        sharedModel.getDeletedPosting().setValue(false);
                        StackTraceElement[] elements = e.getStackTrace();
                        for(StackTraceElement element : elements) {
                            Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                        }
                        dismiss();
                    });
                }
            });

            return true;
        }
        return false;
    }


    @Override
    public void onPostEvaluation(boolean isLike) {
        Vibrator vib = ContextCompat.getSystemService(requireContext(), Vibrator.class);
        if(vib != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE));
            } else vib.vibrate(100);
        }
        setCompathyCount(isLike);
    }

    @Override
    public void onCommentSwitchChanged(boolean isChecked) {
        if(!isChecked) {
            ((InputMethodManager)requireActivity().getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
            binding.appbarBoardRead.setExpanded(true, true);
            binding.recyclerReadFeed.smoothScrollToPosition(0);

        } else {
            if (commentAdapter.getItemCount() == oPosting.cntComment) {
                boardReadFeedAdapter.notifyItemChanged(COMMENT_LIST, false);
            } else {
                binding.appbarBoardRead.setExpanded(false, true);
                binding.recyclerReadFeed.smoothScrollToPosition(boardReadFeedAdapter.getItemCount());
            }
        }
    }


    @Override
    public void onCommentClicked(View view) {
        checkUserName();
        if(!hasUserName) view.clearFocus();
        else {
            String title = getString(R.string.board_title_comment);
            String comment = ((TextView)view).getText().toString();
            showMemoPad(view, title, comment);
        }
    }

    @Override
    public void onReplyClicked(View view) {
        checkUserName();
        if(!hasUserName) view.clearFocus();
        else {
            String title = getString(R.string.board_comment_reply_writing);
            String reply = ((TextView)view).getText().toString();
            showMemoPad(view, title, reply);
        }
    }

    private void showMemoPad(View view, String title, String content) {
        MemoPadDialog memoPad = MemoPadDialog.getInstance();
        if(memoPad.isAdded()) return;

        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("memo", content);
        args.putInt("maxLength", maxCommentLength);
        memoPad.setArguments(args);
        memoPad.show(getChildFragmentManager(), memoPad.getTag());

        getChildFragmentManager().setFragmentResultListener("memoPad", this, (req, res) -> {
            if(req.equalsIgnoreCase("memoPad") && !TextUtils.isEmpty(res.getString("memo"))) {
                String result = res.getString("memo");
                assert result != null;
                ((TextView)view).setText(result);
            }
        });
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
        if(commentShotList.size() < oPosting.cntComment) {
            queryPaginationUtil.setNextCommentQuery();
        } else {
            String msg = getString(R.string.board_msg_no_comments);
            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            boardReadFeedAdapter.notifyItemChanged(COMMENT_LIST,  false);
        }
    }

    @SuppressLint("setJavaScriptEnabled")
    @Override
    public void onYoutubeFullscreen(WebView webview, String vid) {
        String htmlData = getHTMLData(vid, youtubeWidth, youtubeHeight);
        webview.getSettings().setJavaScriptEnabled(true);
        webview.loadData(htmlData, "text/html", "utf-8");

        webview.setWebViewClient(new WebViewClient(){
           @Override
           public void onPageFinished(WebView webview, String url) {
               webview.setWebChromeClient(new WebChromeClient(){
                   @Override
                   public void onShowCustomView(View view,  WebChromeClient.CustomViewCallback callback) {
                       super.onShowCustomView(view, callback);
                       customView = view;
                       requireActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);

                       WindowManager.LayoutParams params = new WindowManager.LayoutParams();
                       params.width = WindowManager.LayoutParams.MATCH_PARENT;
                       params.height = WindowManager.LayoutParams.MATCH_PARENT;

                       binding.getRoot().addView(customView, params);

                   }

                   @Override
                   public void onHideCustomView() {
                       super.onHideCustomView();
                       requireActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                       binding.getRoot().removeView(customView);
                       customView = null;
                   }
               });

           }
        });
    }

    @Override
    public void getFirstQueryResult(QuerySnapshot commentShots) {
        commentShotList.clear();
        commentShotList.addAll(commentShots.getDocuments());
        commentAdapter.submitCommentList(commentShotList);
    }

    @Override
    public void getNextQueryResult(QuerySnapshot nextShots) {
        commentShotList.addAll(nextShots.getDocuments());
        commentAdapter.submitCommentList(commentShotList);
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

    @Override
    public void deleteComment(DocumentSnapshot doc) {
        postRef.update("cnt_comment", FieldValue.increment(-1)).addOnSuccessListener(bVoid -> {
            cntComment--;
            binding.includePostReadNum.tvCntComment.setText(String.valueOf(cntComment));
            binding.includeToolbarPostEvalNum.tvCntComment.setText(String.valueOf(cntComment));

            boardReadFeedAdapter.notifyItemChanged(COMMENT_HEADER, cntComment);
            SparseIntArray sparseArray = new SparseIntArray(1);
            sparseArray.put(position, cntComment);
            sharedModel.getCommentCount().setValue(sparseArray);

        }).addOnFailureListener(Throwable::printStackTrace);
    }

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

        } catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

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
        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onReplySwitchChecked(int checkedPos, int bindingPos) {
        if(imm.isActive()) imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
    }

    private abstract static class AppBarStateChangeListener implements AppBarLayout.OnOffsetChangedListener {
        abstract void onStateChanged(AppBarLayout appBarLayout, int state);
        int mCurrentState = STATE_IDLE;

        @Override
        public final void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
            if (verticalOffset == 0) {
                if (mCurrentState != STATE_EXPANDED) onStateChanged(appBarLayout, STATE_EXPANDED);
                mCurrentState = STATE_EXPANDED;

            } else if (Math.abs(verticalOffset) == appBarLayout.getTotalScrollRange()) {
                if (mCurrentState != STATE_COLLAPSED) onStateChanged(appBarLayout, STATE_COLLAPSED);
                mCurrentState = STATE_COLLAPSED;

            } else {
                if(mCurrentState != STATE_IDLE) onStateChanged(appBarLayout, STATE_IDLE);
                mCurrentState = STATE_IDLE;
            }

        }
    }

    private void animToolbarTitleIcon(int state) {
        SpannableString spannable = new SpannableString(oPosting.postTitle);
        LinearLayoutCompat layout = binding.layoutEmblem;
        ViewGroup.LayoutParams params = layout.getLayoutParams();

        int visibility = (isPostEditable)? View.GONE : View.VISIBLE;
        layout.setVisibility(visibility);

        switch(state) {
            case STATE_COLLAPSED -> {
                String userPic = TextUtils.isEmpty(oPosting.userPic)
                        ? Constants.imgPath + "ic_user_blank"
                        : oPosting.userPic;
                imgUtil.applyGlideToDrawable(userPic, Constants.ICON_SIZE_TOOLBAR_USERPIC, imgViewModel);

                binding.toolbarEmblem.getLayoutParams().height = (int) (params.height * 0.7);
                binding.toolbarEmblem.requestLayout();

                binding.includeToolbarPostEvalNum.layoutPostEval.setVisibility(View.VISIBLE);
                binding.includeToolbarPostEvalNum.tvCntComment.setText(String.valueOf(cntComment));
                binding.includeToolbarPostEvalNum.tvCntCompathy.setText(String.valueOf(cntCompathy));

                binding.toolbarBoardRead.setTitle(spannable);
                binding.toolbarBoardRead.setSubtitle(oPosting.userName);
                binding.toolbarBoardRead.setTitleMarginEnd(0);
                binding.toolbarBoardRead.setNavigationIcon(null);

            }


            case STATE_EXPANDED -> {
                binding.toolbarBoardRead.setNavigationIcon(R.drawable.ic_action_navigation);
                binding.includeToolbarPostEvalNum.layoutPostEval.setVisibility(View.GONE);

                if(page == BoardActivity.PostingBoard.AUTOCLUB.ordinal()) {
                    binding.toolbarBoardRead.setTitle(autoTitle);
                    binding.toolbarEmblem.getLayoutParams().height = ActionBar.LayoutParams.MATCH_PARENT;
                    binding.toolbarEmblem.requestLayout();
                } else binding.toolbarBoardRead.setTitle(pageTitle);

                binding.toolbarBoardRead.setSubtitle("");
                binding.toolbarBoardRead.setLogo(null);
            }

            case STATE_IDLE -> {}
        }
    }

    private void uploadComment(String str) {
        Map<String, Object> comment = new HashMap<>();
        comment.put("cnt_reply", 0);
        comment.put("comment", str);
        comment.put("timestamp", FieldValue.serverTimestamp());
        comment.put("user_id", viewerId);

        postRef.collection("comments").add(comment).addOnSuccessListener(commentRef -> {
            queryPaginationUtil.setCommentQuery(postRef, "timestamp");
            postRef.update("cnt_comment", FieldValue.increment(1)).addOnSuccessListener(Void -> {
                cntComment++;
                binding.includePostReadNum.tvCntComment.setText(String.valueOf(cntComment));
                binding.includeToolbarPostEvalNum.tvCntComment.setText(String.valueOf(cntComment));

                boardReadFeedAdapter.notifyItemChanged(COMMENT_HEADER, cntComment);

                SparseIntArray sparseArray = new SparseIntArray();
                sparseArray.put(position, cntComment);
                sharedModel.getCommentCount().setValue(sparseArray);
            });

        }).addOnFailureListener(Throwable::printStackTrace);

        imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        isCommentVisible = !isCommentVisible;
    }

    private void setCompathyCount(boolean isLike) {
        final String msg = getString(R.string.board_msg_compathy);
        Snackbar sb = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT);
        if(hasCompathy) {
            sb.setGestureInsetBottomIgnored(true).show();
            return;
        }

        final DocumentReference compathyRef = postRef.collection("compathy").document(viewerId);
        compathyRef.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot snapshot = task.getResult();
                if(snapshot != null && snapshot.exists()) {
                    hasCompathy = true;
                    sb.setGestureInsetBottomIgnored(true).show();
                } else {
                    int inc = isLike ? 1 : -1;
                    postRef.update("cnt_compathy", FieldValue.increment(inc)).addOnSuccessListener(aVoid -> {
                        Map<String, Object> data = new HashMap<>();
                        data.put("timestamp", FieldValue.serverTimestamp());
                        compathyRef.set(data);
                        cntCompathy += inc;

                        SparseIntArray sparseArray = new SparseIntArray(1);
                        sparseArray.put(position, cntCompathy);
                        sharedModel.getCompathyCount().setValue(sparseArray);
                        binding.includePostReadNum.tvCntCompathy.setText(String.valueOf(cntCompathy));
                        binding.includeToolbarPostEvalNum.tvCntCompathy.setText(String.valueOf(cntCompathy));

                    });
                }
            }
        });
    }

    private void getActivityResultCallback(ActivityResult result) {
        if(result.getData() != null) {
            String userName = result.getData().getStringExtra("userName");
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
                intent.putExtra("postingboard", Constants.REQ_BOARD_SETTING_USERNAME);
                activityResultLauncher.launch(intent);
            }).show();

        } else hasUserName = true;
    }

    public void setUserProfile(CustomPostingObject obj, TextView userName, ImageView postOwnerPic) {
        if(TextUtils.isEmpty(obj.userId)) {
            userName.setText(getString(R.string.board_posting_admin));
            Glide.with(this).load((Uri)null).placeholder(R.drawable.ic_user_blank)
                    .fitCenter().circleCrop().into(postOwnerPic);
        } else {
            userName.setText(obj.userName);
            firestore.collection("users").document(obj.userId).get().addOnSuccessListener(doc -> {
                String userPic = doc.getString("user_pic");
                if(userPic == null || TextUtils.isEmpty(userPic)) {
                    Glide.with(this).load((Uri)null)
                            .placeholder(R.drawable.ic_user_blank)
                            .fitCenter().circleCrop()
                            .into(postOwnerPic);
                } else {
                    Glide.with(this).load(Uri.parse(userPic))
                            .skipMemoryCache(false)
                            .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                            .fitCenter().circleCrop()
                            .into(postOwnerPic);
                }
            });

//            if(!TextUtils.isEmpty(postOwnerImage)) {
//                Uri imguri = Uri.parse(postOwnerImage);
//                Glide.with(this).load(imguri).fitCenter().circleCrop().into(postOwnerPic);
//            } else {
//                Glide.with(this).load((Uri)null).placeholder(R.drawable.ic_user_blank)
//                        .fitCenter().circleCrop().into(postOwnerPic);
//            }
        }
    }

    private void showAutoClubEmblem() {
        if(autofilter.get(0) != null  && !viewerId.matches(postOwnerId)) {
            ImageView imgview = binding.toolbarEmblem;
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

    private final String getHTMLData(String id, int width, int height) {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "  <head><meta name=\"viewport\" content=\"target-densityDpi=device-dpi\"/></head>\n" +
                "  <body style=\"margin:0;padding:0\">\n" +
                "    <div id=\"player\"></div>\n" +
                "    <script>\n" +
                "      var tag = document.createElement('script');\n" +
                "      tag.src = \"https://www.youtube.com/iframe_api\";\n" +
                "      var firstScriptTag = document.getElementsByTagName('script')[0];\n" +
                "      firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);\n" +
                "      var player;\n" +
                "      function onYouTubeIframeAPIReady() {\n" +
                "        player = new YT.Player('player', {\n" +
                "          height:'" + height + "',\n" +
                "          width: '" + width + "',\n" +
                "          videoId:'" + id + "',\n" +
                "          playerVars: {\n" +
                "            'playsinline': 1, \n" +
                "          },\n" +
                "          events: {\n" +
                "            'onReady': onPlayerReady,\n" +
                "            'onStateChange': onPlayerStateChange\n" +
                "          }\n" +
                "        });\n" +
                "      }\n" +
                "      function onPlayerReady(event) {\n" +
                "        event.target.playVideo();\n" +
                "      }\n" +
                "      var done = false;\n" +
                "      function onPlayerStateChange(event) {\n" +
                "        if (event.data == YT.PlayerState.PLAYING && !done) {\n" +
                "          setTimeout(stopVideo, 1200000);\n" +
                "          done = true;\n" +
                "        }\n" +
                "      }\n" +
                "      function stopVideo() {\n" +
                "        player.stopVideo();" +
                "      }\n" +
                "    </script>\n" +
                "  </body>\n" +
                "</html>";
    }
}
