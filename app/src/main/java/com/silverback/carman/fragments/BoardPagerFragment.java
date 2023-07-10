package com.silverback.carman.fragments;


import static com.silverback.carman.BoardActivity.AD_VIEW_TYPE;
import static com.silverback.carman.BoardActivity.PAGINATION;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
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
        QueryPostPaginationUtil.OnQueryPaginationCallback,//MenuProvider,
        BoardPostingAdapter.OnPostingAdapterCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardPagerFragment.class);

    private FirebaseFirestore firestore;
    //private ListenerRegistration regListener;
    private CollectionReference colRef;
    private QueryPostPaginationUtil queryPagingUtil;
    private BoardPostingAdapter postingAdapter;
    private ApplyImageResourceUtil imgutil;
    private FragmentSharedModel fragmentModel;
    private MenuHost menuHost;

    private BoardFragmentPagerBinding binding;
    private Menu menu;
    private ProgressBar progbar;
    private FloatingActionButton fabWrite;

    private List<MultiTypePostingItem> multiTypeItemList;
    private ArrayList<String> autofilter;
    private String automaker;
    private String userId;
    private int currentPage;
    private boolean isViewOrder;
    private boolean isScrollable;//to block recyclerview from scrolling while loading posts.
    //private int adPosition;
    private int postingNumber;
    private final int autoClubPage = BoardActivity.PostingBoard.AUTOCLUB.ordinal();
    private String autoEmblem;
    private int emblemRes;

    public static BoardPagerFragment newInstance(int page, String userId, ArrayList<String> values){
        BoardPagerFragment fragment = new BoardPagerFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId);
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
            currentPage = getArguments().getInt("currentPage");
            autofilter = getArguments().getStringArrayList("autofilter");
            if(autofilter != null && autofilter.size() > 0) automaker = autofilter.get(0);
        }

        firestore = FirebaseFirestore.getInstance();
        imgutil = new ApplyImageResourceUtil(getContext());
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        multiTypeItemList = new ArrayList<>();
        postingAdapter = new BoardPostingAdapter(this);
        postingNumber = 0;

        queryPagingUtil = new QueryPostPaginationUtil(firestore, this);
        colRef = firestore.collection("user_post");
        if(currentPage == autoClubPage) queryPagingUtil.setAutoClubOrder(isViewOrder);

        //regListener = queryPagingUtil.setPostQuery(colRef, currentPage);
        queryPagingUtil.setPostQuery(colRef, currentPage);
        isScrollable = false;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = BoardFragmentPagerBinding.inflate(inflater);
        progbar = binding.progbarBoardLoading;
        progbar.getIndeterminateDrawable().setColorFilter(
                ContextCompat.getColor(requireContext(), android.R.color.holo_blue_light),
                android.graphics.PorterDuff.Mode.SRC_IN);

        LinearLayoutManager layout = new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false);
        final int dividerColor = ContextCompat.getColor(requireContext(), R.color.recyclerDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_POST, 0, dividerColor);

        binding.recyclerBoardPostings.setHasFixedSize(false);
        binding.recyclerBoardPostings.setLayoutManager(layout);
        binding.recyclerBoardPostings.addItemDecoration(divider);
        binding.recyclerBoardPostings.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerBoardPostings.setAdapter(postingAdapter);
        binding.recyclerBoardPostings.addOnScrollListener(scrollListener);

        fabWrite = ((BoardActivity)Objects.requireNonNull(requireActivity())).getFAB();

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Menu should be show up only when the autoclub page comes in.
        menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                BoardPagerFragment.this.menu = menu;
                menuInflater.inflate(R.menu.board_options, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                return menuItem.getItemId() == R.id.action_automaker_emblem;
            }
            
            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                if(currentPage == autoClubPage) {
                    log.i("onPrepareMenu: %s", automaker);
                    View actionView = menu.getItem(0).getActionView();
                    ImageView imgEmblem = Objects.requireNonNull(actionView).findViewById(R.id.img_action_emblem);
                    ProgressBar pbEmblem = actionView.findViewById(R.id.pb_emblem);

                    if(TextUtils.isEmpty(automaker)) {
                        log.i("automaker in onPrepareMenu");
                        menu.getItem(0).setVisible(false);
                        actionView.setVisibility(View.GONE);

                    } else {
                        menu.getItem(0).setVisible(true);
                        actionView.setVisibility(View.VISIBLE);

                        // An emblem which is frequently used is embeded in the drawable resource
                        // but other emblems should be downloaded from Storage.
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
                        //DocumentSnapshot snapshot = task.getResult();
                        //MultiTypePostingItem newPosting = new MultiTypePostingItem(doc, CONTENT_VIEW_TYPE, 1);
                        //multiTypeItemList.add(0, newPosting);
                        //postingAdapter.submitPostList(multiTypeItemList);
                        //postingAdapter.notifyItemRangeChanged(0, multiTypeItemList.size(), "postIndex");
                        queryPagingUtil.setPostQuery(colRef, currentPage);
                    }
                })
        );

        //fragmentModel.getRemovedPosting().observe(getViewLifecycleOwner(), position -> {
        fragmentModel.getNotifyPostChanged().observe(getViewLifecycleOwner(), isRemoved -> {
            //postingList.remove(post);
            //multiTypeItemList.remove(new MultiTypePostingItem(post, 0, ));
            //postingAdapter.submitPostList(postingList);
            //postingAdapter.updatePostList(postingList);
            //multiTypeItemList.remove(multiTypeItemList.get(position));
            if(isRemoved) queryPagingUtil.setPostQuery(colRef, currentPage);
        });

        fragmentModel.getEditedPosting().observe(getViewLifecycleOwner(), sparseArray -> {
            //final int position = sparseArray.keyAt(0);
            final DocumentReference docRef = (DocumentReference)sparseArray.valueAt(0);
            docRef.get().addOnSuccessListener(doc -> {
                //postingList.set(position, doc);
                //multiTypeItemList.set(position, new MultiTypePostingItem(0, doc));
                queryPagingUtil.setPostQuery(colRef, currentPage);
            });
        });

        // Update the comment count
        fragmentModel.getCommentCount().observe(getViewLifecycleOwner(), sparseArray -> {
            postingAdapter.notifyItemChanged(sparseArray.keyAt(0), sparseArray.valueAt(0));
            queryPagingUtil.setPostQuery(colRef, currentPage);
        });
    }

    @Override
    public void onDestroyView() {
        //if(regListener != null) regListener.remove();
        binding.recyclerBoardPostings.removeOnScrollListener(scrollListener);
        super.onDestroyView();
    }

    // Implement BoardPostingAdapter.OnPostingAdapterCallback
    @Override
    public void onPostItemClicked(DocumentSnapshot snapshot, int position) {
        BoardReadFragment readPostFragment = new BoardReadFragment();
        Bundle bundle = new Bundle();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);
        assert toObject != null;

        bundle.putParcelable("postingObj", toObject);
        bundle.putInt("page", currentPage);
        bundle.putInt("position", position);
        bundle.putString("viewerId", userId);
        bundle.putString("autoEmblem", autoEmblem);
        bundle.putInt("emblemRes", emblemRes);
        bundle.putString("documentId", snapshot.getId());
        readPostFragment.setArguments(bundle);
        requireActivity().getSupportFragmentManager().beginTransaction()
                .add(android.R.id.content, readPostFragment)
                //.addToBackStack(null)
                .commit();

        // Update the field of "cnt_view" increasing the number.
        //DocumentReference docref = snapshot.getReference();
        addViewCount(snapshot.getReference(), position);
    }

    @Override
    public void getFirstQueryResult(QuerySnapshot querySnapshot) {
        postingNumber = 0;
        multiTypeItemList.clear();
        progbar.setVisibility(View.GONE);

        if(querySnapshot.size() == 0) {
            binding.recyclerBoardPostings.setVisibility(View.GONE);
            binding.tvEmptyView.setVisibility(View.VISIBLE);
        } else {
            if(binding.tvEmptyView.getVisibility() == View.VISIBLE) {
                binding.tvEmptyView.setVisibility(View.GONE);
                binding.recyclerBoardPostings.setVisibility(View.VISIBLE);
            }

            addPostByCategory(querySnapshot, false);
            isScrollable = true;
        }

        // Once the first query is done, get the fab and set it to be visible.
        // Bug here.
        // java.lang.IllegalStateException: Fragment BoardPagerFragment not attached to an activity.
        if(getActivity() != null && currentPage != BoardActivity.PostingBoard.NOTI.ordinal()) {
            ((BoardActivity)getActivity()).getFAB().setVisibility(View.VISIBLE);
        }


    }

    @Override
    public void getNextQueryResult(QuerySnapshot nextShots) {
        addPostByCategory(nextShots, false);
        isScrollable = true;
    }

    @Override
    public void getLastQueryResult(QuerySnapshot lastShots) {
        addPostByCategory(lastShots, true);
        isScrollable = false;
    }


    @Override
    public void getQueryErrorResult(Exception e) {
        progbar.setVisibility(View.GONE);
        Toast.makeText(getActivity(), e.getMessage(), Toast.LENGTH_SHORT).show();
        isScrollable = false;
        binding.recyclerBoardPostings.removeOnScrollListener(scrollListener);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // Once the first query is done, get the fab and set it to be visible.
        // Bug here.
        // java.lang.IllegalStateException: Fragment BoardPagerFragment not attached to an activity.
        if(currentPage != BoardActivity.PostingBoard.NOTI.ordinal()) {
            ((BoardActivity)requireActivity()).getFAB().setVisibility(View.VISIBLE);
        }


    }

    private void addPostByCategory(QuerySnapshot querySnapshot, boolean isLast) {
        //if(currentPage == autoClubPage && autofilter == null) return;
        for(DocumentSnapshot doc : querySnapshot) {
            if(currentPage == autoClubPage) {
                if(autofilter == null || autofilter.size() == 0) break;

                CustomPostingObject toObject = doc.toObject(CustomPostingObject.class);
                if(toObject == null) return;

                ArrayList<String> filters = new ArrayList<>(toObject.getAutofilter());
                if(filters.containsAll(autofilter)) {
                    postingNumber++;
                    // Insert the ad slot except for the first slot in the autoclub page
                    if(postingNumber > 0 && (postingNumber % 5) == 0) {
                        multiTypeItemList.add(new MultiTypePostingItem(AD_VIEW_TYPE));
                    }

                    multiTypeItemList.add(new MultiTypePostingItem(doc, 0, postingNumber));
                }

            } else {
                postingNumber++;
                if(postingNumber > 0 && (postingNumber % 5) == 0) {
                    multiTypeItemList.add(new MultiTypePostingItem(AD_VIEW_TYPE));
                }
                multiTypeItemList.add(new MultiTypePostingItem(doc, 0, postingNumber));
            }
        }


        if(currentPage == autoClubPage) {
            if (!isLast && multiTypeItemList.size() < PAGINATION) {
                queryPagingUtil.setNextPostQuery();
                isScrollable = false;
                return;
            } else {
                progbar.setVisibility(View.GONE);
                addAdvertisePost();
                postingAdapter.submitPostList(multiTypeItemList);
            }

        } else {
            progbar.setVisibility(View.GONE);
            addAdvertisePost();
            postingAdapter.submitPostList(multiTypeItemList);
        }


        // Visibility control relying on whether the posting list exists. Refactor required.
        if(isLast && multiTypeItemList.size() == 0) {
            binding.recyclerBoardPostings.setVisibility(View.GONE);
            binding.tvEmptyView.setVisibility(View.VISIBLE);
            // Show the message for the autoclub when there is no post.
            if(currentPage == autoClubPage) {
                String msg = getString(R.string.board_emptyview_autoclub);
                binding.tvEmptyView.setText(msg);
            }
        } else {
            binding.tvEmptyView.setVisibility(View.GONE);
            binding.recyclerBoardPostings.setVisibility(View.VISIBLE);
            binding.recyclerBoardPostings.smoothScrollToPosition(0);
        }

    }

    /*
    @Override
    public void onSubmitPostingListDone() {
        log.i("Posting Item size in the callback: %s", multiTypeItemList.size());
        postingAdapter.notifyItemRangeChanged(0, multiTypeItemList.size(), "postingNumber");
    }
     */

    // Called from BoardPagerAdapter when the autofilter changes.
    public void resetAutoFilter(ArrayList<String> autofilter) {
        log.i("reset autofilter: %s", autofilter);
        //if(!menu.getItem(0).isVisible()) requireActivity().invalidateOptionsMenu();
        //requireActivity().invalidateMenu();
        this.autofilter = autofilter;
        // The auto emblem menu will be shown only when the auto maker is set.
        this.automaker = autofilter.get(0);
        isScrollable = false;
        String field = (isViewOrder) ? "cnt_view" : "timestamp";
        queryPagingUtil.setAutofilterQuery(field);

        // When a new automaker comes in, invalidate the options menu based on the automaker.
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
                log.i("animation end");
                //resetAutoFilter(autofilter);
                queryPagingUtil.setAutoClubOrder(isViewOrder);
                queryPagingUtil.setPostQuery(colRef, currentPage);
                rotation.cancel();
            }
            @Override
            public void onAnimationCancel(@NonNull Animator animator) {}
            @Override
            public void onAnimationRepeat(@NonNull Animator animator) {}
        });
        /*
        // Use AnimatorListenerAdapter to take callback methods seletively.
        // Seems not working with Android API 24(Android6.0
        rotation.addListener(new AnimatorListenerAdapter(){
            @Override
            public void onAnimationEnd(Animator animation, boolean isReverse) {
                //currentPage = AUTOCLUB;
                log.i("rotation ends");
                resetAutoFilter(autofilter);
                rotation.cancel();
            }
        });
         */

        return rotation;
    }

    // RecyclerView.OnScrollListener is an abstract class to receive messages when a scrolling event
    // has occurred on that RecyclerView, which has 2 abstract methods of onScrollStateChanged() and
    // onScrolled(); the former is to be invoked when RecyclerView's scroll state changes and the
    // latter invoked when the RecyclerView has been scrolled.
    //private RecyclerView.OnScrollListener setRecyclerViewScrollListener() {
    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener(){
        /* Callback to be invoked when the RecyclerView has been scrolled, which will be called
         * right after the scroll has completed. This callback will also be called if visible
         * item range changes after a layout calculation, in which dx and dy will be 0.
         * @param recyclerView being scrolled
         * @param dx The amount of horizontal scroll
         * @param dy The amount of vertical scroll
         */
        @Override
        public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            super.onScrolled(recyclerView, dx, dy);
            fabWrite.setAlpha(0.8f);
            LinearLayoutManager layout = (LinearLayoutManager)recyclerView.getLayoutManager();

            if (layout != null) {
                int firstVisibleProductPosition = layout.findFirstVisibleItemPosition();
                int visiblePostCount = layout.getChildCount();
                int totalPostCount = layout.getItemCount();

                if (isScrollable && (firstVisibleProductPosition + visiblePostCount == totalPostCount)) {
                    isScrollable = false;
                    if(currentPage != autoClubPage && totalPostCount >= PAGINATION) {
                        queryPagingUtil.setNextPostQuery();
                    }
                }
            }
        }

    };



    /*
     * Check if a user is the post's owner or has read the post before in order to increate the view
     * count. In order to do so, get the user id from the internal storage and from the post as well.
     * Get the user id and query the "viewers" sub-collection to check if the user id exists in the
     * documents, which means whether the user has read the post before. If so, do not increase
     * the view count. Otherwise, add the user id to the "viewers" collection and increase the
     * view count;
     */
    public void addViewCount(DocumentReference docref, int pos) {
        try(FileInputStream fis = Objects.requireNonNull(requireActivity()).openFileInput("userId");
            BufferedReader br = new BufferedReader(new InputStreamReader(fis))) {
            final String viewerId = br.readLine();

            //CollectionReference subCollection = docref.collection("viewers");
            DocumentReference viewerRef = docref.collection("viewers").document(viewerId);
            firestore.runTransaction(transaction -> {
                DocumentSnapshot viewershot = transaction.get(viewerRef);
                if(!viewershot.exists()) {
                    docref.update("cnt_view", FieldValue.increment(1));
                    Map<String, Object> data = new HashMap<>();
                    data.put("timestamp", FieldValue.serverTimestamp());
                    data.put("viewer_ip", "192.0.0.255"); // code for getting the viewer id required.
                    docref.collection("viewers").document(viewerId).set(data, SetOptions.merge())
                            .addOnSuccessListener(aVoid -> docref.get().addOnSuccessListener(doc ->
                                postingAdapter.notifyItemChanged(pos, doc.getLong("cnt_view"))
                            )).addOnFailureListener(Throwable::printStackTrace);
                }

                return null;
            });
        } catch(IOException e) { e.printStackTrace();}
    }

    // Attemp to retrieve the emblem uri from Firestore only when an auto maker is provided. For this
    // reason, the method should be placed at the end of createAutoFilterCheckBox() which receives
    // auto data as json type.
    private void loadAutoMakerEmblem(ProgressBar pb, ImageView imgview) {
        // Make the progressbar visible until getting the emblem from Firetore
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

    // Have the ad post set in the post list.
    private void addAdvertisePost() {
        int adpos = Math.round((float)multiTypeItemList.size() / 2);
        //multiTypeItemList.add(adpos, new MultiTypePostingItem(AD_VIEW_TYPE));
    }
}


