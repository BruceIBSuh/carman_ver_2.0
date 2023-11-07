package com.silverback.carman.fragments;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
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
        BoardPostingAdapter.OnPostingAdapterCallback,
        RecyclerItemDecoUtil.RecyclerStickyHeaderListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardPagerFragment.class);

    private FirebaseFirestore firestore;
    private CollectionReference colRef;
    private QueryPostPaginationUtil queryPagingUtil;
    private BoardPostingAdapter postingAdapter;
    private ApplyImageResourceUtil imgutil;
    private FragmentSharedModel fragmentModel;
    private MenuHost menuHost;
    private BoardFragmentPagerBinding binding;
    private ProgressBar progbar;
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
    private SparseIntArray updateCompathy;

    @Keep
    private BoardReadFragment readPostFragment;

    private final int POST_TYPE = 0;
    private final int AD_TYPE = 1;
    private final int HEADER_TYPE = 2;

    public static BoardPagerFragment newInstance(int page, String userId, int autoId, ArrayList<String> values){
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
            if(autofilter != null && autofilter.size() > 0) automaker = autofilter.get(0);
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
                ContextCompat.getColor(requireContext(), android.R.color.holo_blue_light),
                android.graphics.PorterDuff.Mode.SRC_IN);

        LinearLayoutManager layout = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        final int dividerColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil itemDeco = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAP, 0, dividerColor, this);
        //RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST, 0, dividerColor);

        binding.recyclerBoardPostings.setLayoutManager(layout);
        binding.recyclerBoardPostings.addItemDecoration(itemDeco);
        binding.recyclerBoardPostings.setHasFixedSize(false);
        binding.recyclerBoardPostings.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerBoardPostings.setItemViewCacheSize(15);
        binding.recyclerBoardPostings.setDrawingCacheEnabled(true);


        binding.recyclerBoardPostings.setAdapter(postingAdapter);
        binding.recyclerBoardPostings.addOnScrollListener(scrollListener);

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.recyclerBoardPostings.smoothScrollToPosition(0);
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

                        actionView.setOnClickListener(view -> rotateAutoEmblem(menu.getItem(0)).start());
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
                isItemChanged = true;
                queryPagingUtil.setPostQuery(colRef, currentPage);
            }
        });

        fragmentModel.getEditedPosting().observe(getViewLifecycleOwner(), sparseArray -> {
            final DocumentReference docRef = (DocumentReference)sparseArray.valueAt(0);
            docRef.get().addOnSuccessListener(doc -> {
                isItemChanged = true;
                queryPagingUtil.setPostQuery(colRef, currentPage);
            });
        });

        fragmentModel.getCommentCount().observe(getViewLifecycleOwner(), sparseArray -> {
            postingAdapter.notifyItemChanged(sparseArray.keyAt(0), sparseArray.valueAt(0));
            queryPagingUtil.setPostQuery(colRef, currentPage);
        });

        fragmentModel.getCompathyCount().observe(getViewLifecycleOwner(), sparseArray ->
                updateCompathy = sparseArray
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
        if(readPostFragment == null) readPostFragment = BoardReadFragment.getInstance();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);
        Bundle bundle = new Bundle();
        if(updateCompathy != null && updateCompathy.keyAt(0) == position) {
            assert toObject != null;
            toObject.cntCompathy = updateCompathy.valueAt(0);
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
        requireActivity().getSupportFragmentManager().beginTransaction()
                .add(android.R.id.content, readPostFragment)
                .commit();

        addViewCount(snapshot.getReference(), position);
    }

    @Override
    public void getFirstQueryResult(QuerySnapshot querySnapshot) {
        progbar.setVisibility(View.GONE);
        isScrollable = true;
        postingNum = 0;
        if(isItemChanged || currentPage == autoClubPage) multiTypeItemList.clear();

        if(querySnapshot.isEmpty() || querySnapshot.size() == 0) {
            binding.recyclerBoardPostings.setVisibility(View.GONE);
            binding.tvEmptyView.setVisibility(View.VISIBLE);
            return;
        }

        addPostByCategory(querySnapshot, false);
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
        for(DocumentSnapshot doc : querySnapshot) {
            BoardActivity.PostingBoard board = BoardActivity.PostingBoard.values()[currentPage];

            switch(board) {
                case AUTOCLUB:
                    if(autofilter == null || autofilter.size() == 0) break;

                    ArrayList<String> filters = new ArrayList<>();
                    ArrayList<?> autoFilters = (ArrayList<?>)doc.get("auto_filter");
                    if(autoFilters == null || autoFilters.size() == 0) return;
                    for(Object obj : autoFilters) filters.add((String)obj);

                    if(filters.containsAll(autofilter)) {
                        if((postingNum == 0 && IS_AD_FIRST) || postingNum % AD_POSITION == 0) {
                            multiTypeItemList.add(new MultiTypePostingItem(AD_TYPE));
                        }
                        postingNum++;
                        multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                    }

                    break;

                case NOTI:
                    Object isHeader = doc.get("isHeader");
                    if(isHeader == null) return;
                    log.i("Header: %s", (boolean)isHeader);
                    if((boolean)isHeader) {
                        multiTypeItemList.add(new MultiTypePostingItem(HEADER_TYPE));
                        break;
                    }


                default:
                    if((postingNum == 0 && IS_AD_FIRST) || postingNum % AD_POSITION == 0) {
                        multiTypeItemList.add(new MultiTypePostingItem(AD_TYPE));
                    }

                    postingNum++;
                    multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                    break;
            }

            /*
            if(currentPage == autoClubPage) {
                if(autofilter == null || autofilter.size() == 0) break;

                ArrayList<String> filters = new ArrayList<>();
                ArrayList<?> autoFilters = (ArrayList<?>)doc.get("auto_filter");
                if(autoFilters == null || autoFilters.size() == 0) return;
                for(Object obj : autoFilters) filters.add((String)obj);

                if(filters.containsAll(autofilter)) {
                    if((postingNum == 0 && IS_AD_FIRST) || postingNum % AD_POSITION == 0) {
                        multiTypeItemList.add(new MultiTypePostingItem(AD_VIEW_TYPE));
                    }
                    postingNum++;
                    multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
                }

            } else {
                if((postingNum == 0 && IS_AD_FIRST) || postingNum % AD_POSITION == 0) {
                    multiTypeItemList.add(new MultiTypePostingItem(AD_VIEW_TYPE));
                }

                postingNum++;
                multiTypeItemList.add(new MultiTypePostingItem(doc, POST_TYPE, postingNum));
            }

             */
        }

        if(currentPage == autoClubPage) {
            if (!isLast && multiTypeItemList.size() < PAGINATION) {
                isScrollable = false;
                queryPagingUtil.setNextPostQuery();
                return;
            } else {
                progbar.setVisibility(View.GONE);
                postingAdapter.submitPostList(multiTypeItemList);

                if(isItemChanged) {
                    binding.recyclerBoardPostings.smoothScrollToPosition(0);
                    isItemChanged = false;
                }
            }

        } else {
            progbar.setVisibility(View.GONE);
            postingAdapter.submitPostList(multiTypeItemList);

            if(isItemChanged) {
                binding.recyclerBoardPostings.smoothScrollToPosition(0);
                isItemChanged = false;
            }
        }

        if(isLast && multiTypeItemList.size() == 0) {
            binding.recyclerBoardPostings.setVisibility(View.GONE);
            binding.tvEmptyView.setVisibility(View.VISIBLE);

            if(currentPage == autoClubPage) {
                String msg = getString(R.string.board_emptyview_autoclub);
                binding.tvEmptyView.setText(msg);
            }
        } else {
            try {
                binding.tvEmptyView.setVisibility(View.GONE);
                binding.recyclerBoardPostings.setVisibility(View.VISIBLE);
            } catch (NullPointerException e) {
                binding.recyclerBoardPostings.setVisibility(View.VISIBLE);
            }
        }

    }

    public void resetAutoFilter(ArrayList<String> autofilter) {
        isScrollable = false;
        this.autofilter = autofilter;
        this.automaker = autofilter.get(0);
        String field = (isViewOrder) ? "cnt_view" : "timestamp";
        queryPagingUtil.setAutofilterQuery(field);

        menuHost.invalidateMenu();
    }

    private ObjectAnimator rotateAutoEmblem(MenuItem item) {
        isViewOrder = !isViewOrder;
        String label = (isViewOrder)?getString(R.string.board_autoclub_sort_view):getString(R.string.board_autoclub_sort_time);

        TextView tvSorting = Objects.requireNonNull(item.getActionView()).findViewById(R.id.tv_sorting_order);
        tvSorting.setText(label);

        ObjectAnimator rotation = ObjectAnimator.ofFloat(item.getActionView(), "rotationY", 0.0f, 360f);
        rotation.setDuration(500);
        rotation.setInterpolator(new AccelerateDecelerateInterpolator());

        rotation.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(@NonNull Animator animator) {}
            @Override
            public void onAnimationEnd(@NonNull Animator animator) {
                queryPagingUtil.setAutoClubOrder(isViewOrder);
                queryPagingUtil.setPostQuery(colRef, currentPage);
                rotation.cancel();
            }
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
        try(FileInputStream fis = Objects.requireNonNull(requireActivity()).openFileInput("userId");
            BufferedReader br = new BufferedReader(new InputStreamReader(fis))) {
            final String viewerId = br.readLine();

            DocumentReference viewerRef = docref.collection("viewers").document(viewerId);
            firestore.runTransaction(transaction -> {
                DocumentSnapshot viewershot = transaction.get(viewerRef);
                if(!viewershot.exists()) {
                    docref.update("cnt_view", FieldValue.increment(1));
                    Map<String, Object> data = new HashMap<>();
                    data.put("timestamp", FieldValue.serverTimestamp());
                    docref.collection("viewers").document(viewerId).set(data, SetOptions.merge())
                            .addOnSuccessListener(aVoid -> docref.get().addOnSuccessListener(doc ->
                                postingAdapter.notifyItemChanged(pos, doc.getLong("cnt_view"))
                            )).addOnFailureListener(Throwable::printStackTrace);
                }

                return null;
            });

        } catch(IOException e) { e.printStackTrace();}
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
        switch(automaker) {
            case "현대차": return R.drawable.emblem_hyundai;
            case "기아차": return R.drawable.emblem_kia;
            case "제네시스": return R.drawable.emblem_genesis;
            case "쌍용차": return R.drawable.emblem_ssangyong;
            case "토요타": return R.drawable.emblem_toyota;
            case "쉐보레": return R.drawable.emblem_chevrolet;
            case "벤츠": return R.drawable.emblem_mercedes;
            case "BMW": return R.drawable.emblem_bmw;
            case "렉서스": return R.drawable.emblem_lexus;
            case "포르쉐": return R.drawable.emblem_porsche;
            default: return -1;
        }
    }

    @Override
    public boolean isHeader(int position) {
        return postingAdapter.isHeaderView(position);
    }

    @Override
    public View getHeaderLayoutView(RecyclerView recyclerView, int position) {
        return postingAdapter.getHeaderView(recyclerView, position);
    }

    @Override
    public void setHeaderHeight(int height) {
        log.i("setHeaderHeight: %s", height);
        CoordinatorLayout.LayoutParams params = (CoordinatorLayout.LayoutParams) binding.recyclerBoardPostings.getLayoutParams();
        params.setMargins(0, height, 0, 0);
    }
}


