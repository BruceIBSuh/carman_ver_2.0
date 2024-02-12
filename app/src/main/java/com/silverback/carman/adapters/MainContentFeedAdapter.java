package com.silverback.carman.adapters;

import static androidx.viewpager2.widget.ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT;
import static com.silverback.carman.fragments.MainContentFragment.ContentType.VIEWPAGER_EXPENSE;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ViewFlipper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.resource.gif.GifDrawable;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.databinding.MainContentAdsBinding;
import com.silverback.carman.databinding.MainContentCarlifeBinding;
import com.silverback.carman.databinding.MainContentExpenseBinding;
import com.silverback.carman.databinding.MainContentFlipperBinding;
import com.silverback.carman.databinding.MainContentFooterBinding;
import com.silverback.carman.databinding.MainContentNotificationBinding;
import com.silverback.carman.fragments.MainContentFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.YoutubePostingtUtil;

import java.util.List;
import java.util.Objects;

public class MainContentFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFeedAdapter.class);

    private static final int BoardRecent = 0;
    private static final int BoardNotification = 3;

    private Context context;
    private MainContentFragment.ContentType contentType;
    private final MainContentAdapterListener mCallback;
    private final FirebaseFirestore firestore;
    private MainRecentPostAdapter recentAdapter;

    private MainContentNotificationBinding notiBinding;
    private MainContentExpenseBinding expBinding;
    private MainContentFlipperBinding flipperBinding;
    private MainContentAdsBinding adsBinding;
    private MainContentCarlifeBinding carlifeBinding;
    private MainContentFooterBinding footerBinding;
    private ViewFlipper.LayoutParams flipperParams;

    private final FirebaseRemoteConfig config;
    private final int flipperTotalPage;
    private List<DocumentSnapshot> flipperList;

    private final MainExpensePagerAdapter mainExpPagerAdapter;

    public interface MainContentAdapterListener {
        void onClickPostingIcon(int category);
        void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position);
        void onClickFooterItem(MainContentFragment.FooterItem footerItem);
    }

    public MainContentFeedAdapter(Fragment f, int autoId) {
        this.mCallback = (MainContentAdapterListener)f;
        firestore = FirebaseFirestore.getInstance();
        config = FirebaseRemoteConfig.getInstance();
        flipperTotalPage = (int)config.getLong("viewflipper_total_page");
        mainExpPagerAdapter = new MainExpensePagerAdapter(f.getChildFragmentManager(), f.getLifecycle());
        mainExpPagerAdapter.setInitParams(autoId);
    }

    private static class ViewHolder extends RecyclerView.ViewHolder {
        public ViewHolder(View itemView) {
            super(itemView);
            ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(itemView.getLayoutParams());
            params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_MAIN);
            itemView.setLayoutParams(params);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        contentType = MainContentFragment.ContentType.values()[viewType];
        this.context = parent.getContext();

        switch (contentType) {
            case NOTIFICATION -> {
                notiBinding = MainContentNotificationBinding.inflate(inflater, parent, false);
                notiBinding.imgbtnNotification.setOnClickListener(view ->
                        mCallback.onClickPostingIcon(BoardNotification)
                );
                return new ViewHolder(notiBinding.getRoot());
            }

            case VIEWPAGER_EXPENSE -> {
                expBinding = MainContentExpenseBinding.inflate(inflater, parent, false);
                expBinding.mainPagerExpense.setOffscreenPageLimit(2);
                expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);
                return new ViewHolder(expBinding.getRoot());
            }

            case AUTOLIFE -> {
                carlifeBinding = MainContentCarlifeBinding.inflate(inflater, parent, false);
                carlifeBinding.imgbtnCarlife.setOnClickListener(view ->
                        mCallback.onClickPostingIcon(BoardRecent)
                );
                return new ViewHolder(carlifeBinding.getRoot());
            }

            case FLIPPER_AD -> {
                flipperBinding = MainContentFlipperBinding.inflate(inflater, parent, false);
                flipperParams = new FrameLayout.LayoutParams (
                        ViewFlipper.LayoutParams.MATCH_PARENT,
                        ViewFlipper.LayoutParams.MATCH_PARENT
                );

                createFlipperViewHolder();

                return new ViewHolder(flipperBinding.getRoot());
            }

            case BANNER_AD -> {
                adsBinding = MainContentAdsBinding.inflate(inflater, parent, false);
                adsBinding.imgviewAd.setVisibility(View.GONE);
                return new ViewHolder(adsBinding.getRoot());
            }

            case FOOTER -> {
                footerBinding = MainContentFooterBinding.inflate(inflater, parent, false);
                return new ViewHolder(footerBinding.getRoot());
            }

            default -> {
                return new ViewHolder(notiBinding.getRoot());
            }

        }
    }


    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        contentType = MainContentFragment.ContentType.values()[position];
        switch (contentType) {
            case NOTIFICATION -> firestore.collection("admin_post")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(Constants.MAIN_NOTI_POST_NUM)
                    .addSnapshotListener((querySanpshots, e) -> {
                        if (e != null || querySanpshots == null) return;
                        recentAdapter = new MainRecentPostAdapter(querySanpshots, BoardNotification, mCallback);
                        notiBinding.recyclerview.setAdapter(recentAdapter);

                        for (DocumentSnapshot snapshot : querySanpshots) {
                            if (snapshot.get("post_images") != null) {
                                attachThumbnailIcon(snapshot, notiBinding.thumbnail);
                                break;
                            }
                        }
                    });

            case VIEWPAGER_EXPENSE -> {
                mainExpPagerAdapter.notifyItemChanged(0, mainExpPagerAdapter.getItemCount());
            }

            case AUTOLIFE -> firestore.collection("user_post").whereEqualTo("isGeneral", true)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(Constants.MAIN_RECENT_POST_NUM)
                    .addSnapshotListener((querySnapshots, e) -> {
                        if (e != null || querySnapshots == null) return;
                        recentAdapter = new MainRecentPostAdapter(querySnapshots, BoardRecent, mCallback);

                        carlifeBinding.recyclerCarlife.setAdapter(recentAdapter);
                        for (DocumentSnapshot snapshot : querySnapshots) {
                            if (snapshot.get("post_images") != null) {
                                attachThumbnailIcon(snapshot, carlifeBinding.thumbnail);
                                break;
                            }
                        }
                    });

            case FLIPPER_AD -> firestore.collection("admin_ads")
                    .whereEqualTo("ad_category", "flipping")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(flipperTotalPage).get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        flipperList = queryDocumentSnapshots.getDocuments();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            bindFlipperImages(doc);
                        }
                    });


            case BANNER_AD -> {
                AdView adView = new AdView(context);
                adView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                adsBinding.getRoot().addView(adView);

                WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                Display display = wm.getDefaultDisplay();
                DisplayMetrics outMetrics = new DisplayMetrics();
                display.getMetrics(outMetrics);
                float pxWidth = outMetrics.widthPixels;
                float density = outMetrics.density;
                int adWidth = (int) (pxWidth / density);

                AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context, adWidth);
                AdRequest adRequest = new AdRequest.Builder().build();
                adView.setAdSize(adSize);
                adView.loadAd(adRequest);
            }

            case FOOTER -> {
                footerBinding.tvTerms.setOnClickListener(view ->
                        mCallback.onClickFooterItem(MainContentFragment.FooterItem.TERMS)
                );

                footerBinding.tvPrivacy.setOnClickListener(view ->
                        mCallback.onClickFooterItem(MainContentFragment.FooterItem.POLICY)
                );

                footerBinding.tvGuide.setOnClickListener(view ->
                        mCallback.onClickFooterItem(MainContentFragment.FooterItem.USAGE)
                );
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            for(Object obj : payloads) {
                if(obj instanceof Integer) {
                    contentType = MainContentFragment.ContentType.values()[position];
                    if(contentType == VIEWPAGER_EXPENSE) {
                        log.i("partial binding to ViewPager expense");
                        mainExpPagerAdapter.setInitParams((int)payloads.get(0));
                        expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);
                        mainExpPagerAdapter.notifyItemChanged(0, mainExpPagerAdapter.getItemCount());
                    }

                    break;
                }
            }

        }
    }

    @Override
    public int getItemCount() {
        return MainContentFragment.ContentType.values().length;
    }

    @Override
    public int getItemViewType(int position) {
        return MainContentFragment.ContentType.values()[position].ordinal();
    }

    private void createFlipperViewHolder() {
        flipperBinding.flipperAd.setAutoStart(true);
        flipperBinding.flipperAd.setFlipInterval(20000);
        flipperBinding.flipperAd.setOutAnimation(context, android.R.anim.slide_out_right);
        flipperBinding.flipperAd.setInAnimation(context, android.R.anim.slide_in_left);

        final int totalPage = (int)config.getLong("viewflipper_total_page");
        final String flipTitle = config.getString("ad_flipper_title");

        flipperBinding.tvFlipperTitle.setText(flipTitle);
        //flipperBinding.tvTotalPage.setText(String.valueOf(flipTotalPages));
        flipperBinding.tvFlipPage.setText(String.format("%s/%s", 1, totalPage));

        flipperBinding.flipperAd.getInAnimation().setAnimationListener(new Animation.AnimationListener()
        {
            @Override
            public void onAnimationStart(Animation animation) {
                int page = flipperBinding.flipperAd.getDisplayedChild();
                flipperBinding.tvFlipPage.setText(String.format("%s/%s", page + 1, totalPage));
                flipperBinding.tvAdTitle.setText(flipperList.get(page).getString("ad_title"));
                flipperBinding.tvAdAutomaker.setText(flipperList.get(page).getString("advertiser"));
            }
            @Override
            public void onAnimationEnd(Animation animation) {}
            @Override
            public void onAnimationRepeat(Animation animation) {}
        });



    }

    private void bindFlipperImages(QueryDocumentSnapshot doc) {
        final ImageView imgview = new ImageView(context);
        imgview.setLayoutParams(flipperParams);

        if(Objects.requireNonNull(doc.getString("ad_format")).matches("gif")) {
            Glide.with(context).asGif().load(doc.getString("ad_image"))
                    .error(R.drawable.emblem_hyundai)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .listener(new RequestListener<>() {
                        @Override
                        public boolean onLoadFailed(@Nullable @org.jetbrains.annotations.Nullable GlideException e,
                                                    @Nullable @org.jetbrains.annotations.Nullable Object model,
                                                    @NonNull Target<GifDrawable> target, boolean isFirstResource) {
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(@NonNull GifDrawable resource,
                                                       @NonNull Object model, Target<GifDrawable> target,
                                                       @NonNull DataSource dataSource,
                                                       boolean isFirstResource) {
                            imgview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                            flipperBinding.tvAdTitle.setText(doc.getString("ad_title"));
                            flipperBinding.tvAdAutomaker.setText(doc.getString("advertiser"));
                            resource.start();
                            return false;
                        }
                    }).into(imgview);

        } else {
            Glide.with(context).load(doc.getString("ad_image"))
                    .error(R.drawable.emblem_hyundai)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .listener(new RequestListener<>() {
                        @Override
                        public boolean onLoadFailed(
                                @Nullable @org.jetbrains.annotations.Nullable GlideException e,
                                @Nullable @org.jetbrains.annotations.Nullable Object model,
                                @NonNull Target<Drawable> target, boolean isFirstResource) {
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(
                                @NonNull Drawable resource, @NonNull Object model,
                                Target<Drawable> target, @NonNull DataSource dataSource,
                                boolean isFirstResource)
                        {
                            imgview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                            flipperBinding.tvAdTitle.setText(doc.getString("ad_title"));
                            flipperBinding.tvAdAutomaker.setText(doc.getString("advertiser"));
                            return false;
                        }
                    }).into(imgview);
        }

        flipperBinding.flipperAd.addView(imgview);
        imgview.setOnClickListener(view -> {
            if(!TextUtils.isEmpty(doc.getString("ad_link"))) {
                Intent adIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(doc.getString("ad_link")));
                context.startActivity(adIntent);
            }
        });
    }

    private void attachThumbnailIcon(DocumentSnapshot snapshot, ImageView imgview) {
        if(snapshot.get("post_images") != null) {
            YoutubePostingtUtil youtubeUtil = new YoutubePostingtUtil();
            List<?> imageList = (List<?>)snapshot.get("post_images");
            assert imageList != null;

            Uri imgUri = Uri.parse((String)imageList.get(0));
            if(((String)imageList.get(0)).contains("img.youtube.com")) {
                youtubeUtil.applyGlideToYoutube(context, imgUri, imgview);

            } else Glide.with(context).load(imgUri).fitCenter().into(imgview);
        }
    }
}