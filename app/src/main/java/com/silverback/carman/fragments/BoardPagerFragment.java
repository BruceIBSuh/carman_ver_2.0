package com.silverback.carman.fragments;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.PointF;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.BoardPostingAdapter;
import com.silverback.carman.databinding.BoardFragmentPagerBinding;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.MultiTypePostingItem;
import com.silverback.carman.utils.QueryPostPaginationUtil;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class BoardPagerFragment extends Fragment implements
        QueryPostPaginationUtil.OnQueryPaginationCallback,
        BoardPostingAdapter.OnPostingAdapterCallback {

    //private SnappingLinearLayoutManager snappingLinearLayoutManager;
    private LinearLayoutManager layout;
    private FirebaseFirestore firestore;
    private CollectionReference colRef;
    private QueryPostPaginationUtil queryPagingUtil;
    private BoardPostingAdapter postingAdapter;
    private ApplyImageResourceUtil imgutil;
    private FragmentSharedModel fragmentModel;
    private MenuHost menuHost;
    private BoardFragmentPagerBinding binding;
    private ProgressBar progbar;
    private ObjectAnimator rotation;
    private List<MultiTypePostingItem> multiTypeItemList;
    private ArrayList<String> autofilter;
    private String automaker;
    private String userId;
    private int autoId;
    private int currentPage;
    private boolean isViewOrder;
    private boolean isScrollable;
    private int postingNum;
    private int autoClubPage;
    private String autoEmblem;
    private int emblemRes;
    private int AD_POSITION;
    private boolean IS_AD_FIRST;
    private int PAGINATION;
    private boolean isItemChanged;
    private SparseIntArray compathy;

    @Keep
    private BoardReadFragment readPostFragment;

    public static BoardPagerFragment newInstance(int page, String userId, int autoId,
                                                 ArrayList<String> values)
    {
        BoardPagerFragment fragment = new BoardPagerFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId);
        args.putInt("autoId", autoId);
        args.putInt("currentPage", page);
        args.putStringArrayList("autofilter", values);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            userId = getArguments().getString("userId");
            autoId = getArguments().getInt("autoId", -1);
            currentPage = getArguments().getInt("currentPage");
            autofilter = getArguments().getStringArrayList("autofilter");
            if(autofilter != null && !autofilter.isEmpty()) automaker = autofilter.get(0);
        }

        firestore = FirebaseFirestore.getInstance();
        imgutil = new ApplyImageResourceUtil(getContext());
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        multiTypeItemList = new ArrayList<>();
        postingAdapter = new BoardPostingAdapter(this);
        autoClubPage = BoardActivity.PostingBoard.AUTOCLUB.ordinal();

        FirebaseRemoteConfig config = FirebaseRemoteConfig.getInstance();
        AD_POSITION = (int)config.getLong("ad_insert_position");
        IS_AD_FIRST = config.getBoolean("ad_insert_first");
        PAGINATION = (int)config.getLong("paging_post");

        queryPagingUtil = new QueryPostPaginationUtil(firestore, config, this);
        colRef = firestore.collection("user_post");
        if(currentPage == autoClubPage) queryPagingUtil.setAutoClubOrder(isViewOrder);

        queryPagingUtil.setPostQuery(colRef, currentPage);
        isScrollable = false;
        isItemChanged = false;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = BoardFragmentPagerBinding.inflate(inflater, container, false);
        progbar = binding.progbarBoardLoading;
        progbar.getIndeterminateDrawable().setColorFilter(
                ContextCompat.getColor(requireContext(), android.R.color.holo_blue_dark),
                android.graphics.PorterDuff.Mode.SRC_IN);

        //snappingLinearLayoutManager = new SnappingLinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        /*LinearLayoutManager*/ layout = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        final int dividerColor = ContextCompat.getColor(requireContext(), R.color.bgDivider);
        RecyclerItemDecoUtil itemDeco = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST, 0, dividerColor);

        binding.recyclerBoardPostings.setLayoutManager(layout);
        binding.recyclerBoardPostings.addItemDecoration(itemDeco);
        binding.recyclerBoardPostings.setHasFixedSize(false);
        binding.recyclerBoardPostings.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerBoardPostings.setItemViewCacheSize(15);
        binding.recyclerBoardPostings.setDrawingCacheEnabled(true);
        binding.recyclerBoardPostings.addOnScrollListener(scrollListener);

        binding.recyclerBoardPostings.setAdapter(postingAdapter);

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.board_options, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                return menuItem.getItemId() == R.id.action_automaker_emblem;
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                if(currentPage == autoClubPage) {
                    View actionView = menu.getItem(0).getActionView();
                    ImageView imgEmblem = Objects.requireNonNull(actionView).findViewById(R.id.img_action_emblem);
                    ProgressBar pbEmblem = actionView.findViewById(R.id.pb_emblem);

                    if(TextUtils.isEmpty(automaker)) {
                        menu.getItem(0).setVisible(false);
                        actionView.setVisibility(View.GONE);
                    } else {
                        menu.getItem(0).setVisible(true);
                        actionView.setVisibility(View.VISIBLE);

                        emblemRes = getAutoMakerEmblem(automaker);
                        if(emblemRes > 0) imgEmblem.setImageResource(emblemRes);
                        else loadAutoMakerEmblem(pbEmblem, imgEmblem);

                        actionView.setOnClickListener(view -> {
                            rotateAutoEmblem(menu.getItem(0)).start();
                        });
                    }
                } else if(menu.getItem(0).isVisible()) menu.getItem(1).setVisible(false);
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        fragmentModel.getNewPosting().observe(getViewLifecycleOwner(), postRef ->
                postRef.get().addOnSuccessListener(doc -> {
                    if(doc.exists()) {
                        isItemChanged = true;
                        queryPagingUtil.setPostQuery(colRef, currentPage);
                    }
                })
        );

        fragmentModel.getNotifyPostChanged().observe(getViewLifecycleOwner(), isRemoved -> {
            if(isRemoved) {
                //isItemChanged = true;
                queryPagingUtil.setPostQuery(colRef, currentPage);
            }
        });

        fragmentModel.getEditedPosting().observe(getViewLifecycleOwner(), sparseArray -> {
            final DocumentReference docRef = (DocumentReference)sparseArray.valueAt(0);
            docRef.get().addOnSuccessListener(doc -> {
                //isItemChanged = true;
                queryPagingUtil.setPostQuery(colRef, currentPage);
            });
        });

        fragmentModel.getCommentCount().observe(getViewLifecycleOwner(), sparseArray -> {
            //isItemChanged = true;
            postingAdapter.notifyItemChanged(sparseArray.keyAt(0), sparseArray.valueAt(0));
            queryPagingUtil.setPostQuery(colRef, currentPage);
        });

        fragmentModel.getCompathyCount().observe(getViewLifecycleOwner(),
                sparseCompathyArray -> compathy = sparseCompathyArray
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.recyclerBoardPostings.removeOnScrollListener(scrollListener);
        binding = null;
    }

    @Override
    public void onPostItemClicked(DocumentSnapshot snapshot, int position) {
        FragmentTransaction ft = requireActivity().getSupportFragmentManager().beginTransaction();
        if(readPostFragment == null) readPostFragment = BoardReadFragment.getInstance();
        else ft.remove(readPostFragment);

        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);
        Bundle bundle = new Bundle();
        if(compathy != null && compathy.keyAt(0) == position) {
            assert toObject != null;
            toObject.cntCompathy = compathy.valueAt(0);
        }

        bundle.putParcelable("postingObj", toObject);
        bundle.putInt("page", currentPage);
        bundle.putInt("position", position);
        bundle.putString("viewerId", userId);
        bundle.putInt("autoId", autoId);
        bundle.putString("autoEmblem", autoEmblem);
        bundle.putInt("emblemRes", emblemRes);
        bundle.putString("documentId", snapshot.getId());

        readPostFragment.setArguments(bundle);
        ft.add(android.R.id.content, readPostFragment).commit();

        addViewCount(snapshot.getReference(), position);
    }

    @Override
    public void getFirstQueryResult(QuerySnapshot querySnapshot) {
        if(currentPage == autoClubPage || isItemChanged) multiTypeItemList.clear();

        if(querySnapshot == null || querySnapshot.isEmpty()) {
            binding.recyclerBoardPostings.setVisibility(View.GONE);
            binding.tvEmptyView.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerBoardPostings.setVisibility(View.VISIBLE);
            binding.tvEmptyView.setVisibility(View.GONE);

            isScrollable = true;
            postingNum = 0;
            addPostByCategory(querySnapshot, false);
        }
    }

    @Override
    public void getNextQueryResult(QuerySnapshot nextShots) {
        isScrollable = true;
        addPostByCategory(nextShots, false);
    }

    @Override
    public void getLastQueryResult(QuerySnapshot lastShots) {
        isScrollable = false;
        addPostByCategory(lastShots, true);
    }

    @Override
    public void getQueryErrorResult(Exception e) {
        isScrollable = false;
        progbar.setVisibility(View.GONE);
        binding.recyclerBoardPostings.removeOnScrollListener(scrollListener);
        Toast.makeText(getActivity(), e.getMessage(), Toast.LENGTH_SHORT).show();
    }

    private void addPostByCategory(QuerySnapshot querySnapshot, boolean isLast) {
        BoardActivity.PostingBoard board = BoardActivity.PostingBoard.values()[currentPage];
        final int POST_TYPE = 0;
        final int AD_TYPE = 1;
        final int HEADER_TYPE = 2;

        for(DocumentSnapshot doc : querySnapshot) {
            boolean isAdFirst = postingNum == 0 && IS_AD_FIRST;
            switch (board) {
                case AUTOCLUB -> {
                    if (autofilter == null || autofilter.isEmpty()) break;

                    ArrayList<String> filters = new ArrayList<>();
                    ArrayList<?> docFilters = (ArrayList<?>) doc.get("auto_filter");
                    if (docFilters == null || docFilters.isEmpty()) return;

                    for (Object obj : docFilters) filters.add((String) obj);
                    if (filters.containsAll(autofilter)) {
                        if (isAdFirst || (postingNum > 0 && postingNum % AD_POSITION == 0)) {
                            multiTypeItemList.add(new MultiTypePostingItem(AD_TYPE));
                        }
                        postingNum++;
                        multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                    }
                }

                case NOTI -> {
                    Object isHeader = doc.get("isHeader");
                    assert isHeader != null;

                    if ((boolean) isHeader) {
                        multiTypeItemList.add(new MultiTypePostingItem(doc, HEADER_TYPE, postingNum));

                    } else {
                        if (postingNum > 0 && postingNum % AD_POSITION == 0) {
                            multiTypeItemList.add(new MultiTypePostingItem(AD_TYPE));
                        }
                        postingNum++;
                        multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                    }
                }

                case RECENT, POPULAR -> {
                    if (isAdFirst || (postingNum > 0 && postingNum % AD_POSITION == 0)) {
                        multiTypeItemList.add(new MultiTypePostingItem(AD_TYPE));
                    }
                    postingNum++;
                    multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                }
            }
        }

        if(currentPage == autoClubPage) {
            if (!isLast && multiTypeItemList.size() < PAGINATION) {
                isScrollable = false;
                queryPagingUtil.setNextPostQuery();
                return;

            } else if(isLast && multiTypeItemList.size() == 0) {
                binding.recyclerBoardPostings.setVisibility(View.GONE);
                binding.tvEmptyView.setVisibility(View.VISIBLE);
                progbar.setVisibility(View.GONE);
                return;
            }
        }

        postingAdapter.submitPostList(multiTypeItemList);
        progbar.setVisibility(View.GONE);

        if(isItemChanged) {
            int index = (multiTypeItemList.size() > 0) ? multiTypeItemList.get(0).getItemIndex() - 1 : 0;
            binding.recyclerBoardPostings.smoothScrollToPosition(index);
            //layout.scrollToPositionWithOffset(0, 0);
            isItemChanged = !isItemChanged;
        }
    }

    public void resetAutoFilter(ArrayList<String> autofilter) {
        isScrollable = false;
        isItemChanged = true;

        progbar.setVisibility(View.VISIBLE);

        this.autofilter = autofilter;
        this.automaker = autofilter.get(0);
        String field = (isViewOrder) ? "cnt_view" : "timestamp";
        queryPagingUtil.setAutofilterQuery(field);

        menuHost.invalidateMenu();
    }

    private ObjectAnimator rotateAutoEmblem(MenuItem item) {
        isViewOrder = !isViewOrder;
        isItemChanged = true;
        String label = (isViewOrder)?
                getString(R.string.board_autoclub_sort_view):
                getString(R.string.board_autoclub_sort_time);

        TextView tvSorting = Objects.requireNonNull(item.getActionView()).findViewById(R.id.tv_sorting_order);
        tvSorting.setText(label);

        rotation = ObjectAnimator.ofFloat(item.getActionView(), "rotationY", 0.0f, 360f);
        rotation.setDuration(500);
        rotation.setInterpolator(new AccelerateDecelerateInterpolator());

        rotation.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(@NonNull Animator animator) {
                progbar.setVisibility(View.VISIBLE);
                queryPagingUtil.setAutoClubOrder(isViewOrder);
                queryPagingUtil.setPostQuery(colRef, currentPage);
            }
            @Override
            public void onAnimationEnd(@NonNull Animator animator) { rotation.cancel();}
            @Override
            public void onAnimationCancel(@NonNull Animator animator) {}
            @Override
            public void onAnimationRepeat(@NonNull Animator animator) {}
        });

        return rotation;
    }

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            super.onScrolled(recyclerView, dx, dy);
            LinearLayoutManager layout = (LinearLayoutManager)recyclerView.getLayoutManager();
            if (layout != null) {
                int firstVisibleProductPosition = layout.findFirstVisibleItemPosition();
                int visiblePostCount = layout.getChildCount();
                int totalPostCount = layout.getItemCount();

                if (isScrollable && (firstVisibleProductPosition + visiblePostCount >= (totalPostCount))) {
                    isScrollable = false;
                    if(currentPage != autoClubPage && totalPostCount >= PAGINATION) {
                        progbar.setVisibility(View.VISIBLE);
                        queryPagingUtil.setNextPostQuery();
                    }
                }
            }
        }

    };

    public void addViewCount(DocumentReference docref, int pos) {
        DocumentReference viewerRef = docref.collection("viewers").document(userId);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot viewershot = transaction.get(viewerRef);
            if(!viewershot.exists()) {
                docref.update("cnt_view", FieldValue.increment(1));
                Map<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                docref.collection("viewers").document(userId).set(data, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> docref.get().addOnSuccessListener(
                                doc -> postingAdapter.notifyItemChanged(pos, doc.getLong("cnt_view"))
                        )).addOnFailureListener(Throwable::printStackTrace);
            }

            return null;
        });
    }

    private void loadAutoMakerEmblem(ProgressBar pb, ImageView imgview) {
        pb.setVisibility(View.VISIBLE);
        firestore.collection("autodata").document(automaker).get().addOnSuccessListener(doc -> {
            autoEmblem = doc.getString("auto_emblem");
            if(!TextUtils.isEmpty(autoEmblem)) {
                Uri uri = Uri.parse(autoEmblem);
                final int x = imgview.getMeasuredWidth();
                final int y = imgview.getMeasuredHeight();
                imgutil.applyGlideToEmblem(uri, x, y, imgview);
            }

            pb.setVisibility(View.GONE);
        });
    }

    private int getAutoMakerEmblem(String automaker) {
        return switch (automaker) {
            case "현대차" -> R.drawable.emblem_hyundai;
            case "기아차" -> R.drawable.emblem_kia;
            case "제네시스" -> R.drawable.emblem_genesis;
            case "쌍용차" -> R.drawable.emblem_ssangyong;
            case "토요타" -> R.drawable.emblem_toyota;
            case "쉐보레" -> R.drawable.emblem_chevrolet;
            case "벤츠" -> R.drawable.emblem_mercedes;
            case "BMW" -> R.drawable.emblem_bmw;
            case "렉서스" -> R.drawable.emblem_lexus;
            case "혼다" -> R.drawable.emblem_honda;
            case "포르쉐" -> R.drawable.emblem_porsche;
            case "재규어" -> R.drawable.emblem_jaguar;
            default -> -1;
        };
    }

    /*
    private class SnappingLinearLayoutManager extends LinearLayoutManager {

        public SnappingLinearLayoutManager(Context context, int orientation, boolean reverseLayout) {
            super(context, orientation, reverseLayout);
        }

        @Override
        public void smoothScrollToPosition(RecyclerView recyclerView, RecyclerView.State state,
                                           int position) {
            RecyclerView.SmoothScroller smoothScroller = new TopSnappedSmoothScroller(recyclerView.getContext());
            smoothScroller.setTargetPosition(position);
            startSmoothScroll(smoothScroller);
        }

        private class TopSnappedSmoothScroller extends LinearSmoothScroller {
            public TopSnappedSmoothScroller(Context context) {
                super(context);
            }

            @Override
            public PointF computeScrollVectorForPosition(int targetPosition) {
                return SnappingLinearLayoutManager.this
                        .computeScrollVectorForPosition(targetPosition);
            }

            @Override
            protected int getVerticalSnapPreference() {
                return SNAP_TO_START;
            }
        }
    }

     */
}


