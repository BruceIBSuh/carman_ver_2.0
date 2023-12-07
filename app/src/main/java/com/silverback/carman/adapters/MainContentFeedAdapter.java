package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ViewAnimator;
import android.widget.ViewFlipper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.silverback.carman.MainActivity;
import com.silverback.carman.databinding.MainContentAdsBinding;
import com.silverback.carman.databinding.MainContentCarlifeBinding;
import com.silverback.carman.databinding.MainContentExpenseBinding;
import com.silverback.carman.databinding.MainContentFooterBinding;
import com.silverback.carman.databinding.MainContentNotificationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.YoutubePostingtUtil;

import java.util.List;

public class MainContentFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFeedAdapter.class);

    public enum ContentType {
        NOTIFICATION,
        FLIPPER_AD,
        VIEWPAGER_EXPENSE,
        CARLIFE,
        BANNER_AD,
        FOOTER
    }

    private static final int BoardRecent = 0;
    private static final int BoardNotification = 3;

    private Context context;
    private ContentType contentType;
    private final MainContentAdapterListener mCallback;
    private final FirebaseFirestore firestore;
    private ViewFlipper viewFlipper;

    private MainContentNotificationBinding notiBinding;
    private MainContentExpenseBinding expBinding;
    private MainContentAdsBinding adsBinding;
    private MainContentCarlifeBinding carlifeBinding;
    private MainContentFooterBinding footerBinding;

    private final MainExpensePagerAdapter mainExpPagerAdapter;

    public interface MainContentAdapterListener {
        void onClickPostingIcon(int category);
        void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position);
        void onClickFooterItem(MainActivity.FooterItem item);
    }

    public MainContentFeedAdapter(FragmentActivity fa, Fragment fragment) {
        this.mCallback = (MainContentAdapterListener)fa;
        firestore = FirebaseFirestore.getInstance();

        mainExpPagerAdapter = new MainExpensePagerAdapter(
                fragment.getChildFragmentManager(), fragment.getLifecycle()
        );
    }

    public void setExpenseFeedParams(int autoId) {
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
        contentType = ContentType.values()[viewType];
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
                return new ViewHolder(expBinding.getRoot());
            }

            case CARLIFE -> {
                carlifeBinding = MainContentCarlifeBinding.inflate(inflater, parent, false);
                carlifeBinding.imgbtnCarlife.setOnClickListener(view ->
                        mCallback.onClickPostingIcon(BoardRecent)
                );
                return new ViewHolder(carlifeBinding.getRoot());
            }

            case FLIPPER_AD -> {
                viewFlipper = new ViewFlipper(context);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 300
                );

                params.gravity = Gravity.CENTER;
                viewFlipper.setLayoutParams(params);
                viewFlipper.setFlipInterval(10000);
                viewFlipper.setAutoStart(true);
                viewFlipper.setInAnimation(context, android.R.anim.slide_in_left);
                viewFlipper.setOutAnimation(context, android.R.anim.slide_out_right);

                return new ViewHolder(viewFlipper);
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
        contentType = ContentType.values()[position];
        switch (contentType) {
            case NOTIFICATION ->
                    firestore.collection("admin_post").orderBy("timestamp", Query.Direction.DESCENDING)
                            .limit(Constants.MAIN_NOTI_POST_NUM)
                            .addSnapshotListener((querySanpshots, e) -> {
                                if (e != null || querySanpshots == null) return;
                                MainRecentPostAdapter notiAdapter = new MainRecentPostAdapter(
                                        querySanpshots, BoardNotification, mCallback
                                );

                                notiBinding.recyclerview.setAdapter(notiAdapter);
                                for (DocumentSnapshot snapshot : querySanpshots) {
                                    if (snapshot.get("post_images") != null) {
                                        attachThumbnailIcon(snapshot, notiBinding.thumbnail);
                                        break;
                                    }
                                }
                            });

            case VIEWPAGER_EXPENSE -> expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);

            case CARLIFE -> firestore.collection("user_post").whereEqualTo("isGeneral", true)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(Constants.MAIN_RECENT_POST_NUM)
                    .addSnapshotListener((querySnapshots, e) -> {
                        if (e != null || querySnapshots == null) return;
                        MainRecentPostAdapter recentAdapter = new MainRecentPostAdapter(
                                querySnapshots, BoardRecent, mCallback
                        );

                        carlifeBinding.recyclerCarlife.setAdapter(recentAdapter);
                        for (DocumentSnapshot snapshot : querySnapshots) {
                            if (snapshot.get("post_images") != null) {
                                attachThumbnailIcon(snapshot, carlifeBinding.thumbnail);
                                break;
                            }
                        }
                    });

            case FLIPPER_AD ->
                firestore.collection("admin_ads").whereEqualTo("ad_category", "banner")
                        .orderBy("timestamp", Query.Direction.DESCENDING).limit(3)
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            log.i("admin ads queried");
                            for(QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                                ImageView imgview = new ImageView(context);
                                LinearLayout.LayoutParams imgParam = new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                );

                                imgParam.gravity = Gravity.CENTER;
                                imgview.setLayoutParams(imgParam);
                                imgview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

                                final Uri uri = Uri.parse(doc.getString("ad_image"));
                                Glide.with(context).load(uri).listener(new RequestListener<>() {
                                    @Override
                                    public boolean onLoadFailed(
                                            @Nullable @org.jetbrains.annotations.Nullable GlideException e,
                                            @Nullable @org.jetbrains.annotations.Nullable Object model,
                                            @NonNull Target<Drawable> target, boolean isFirstResource) {
                                        log.e("image loading failed");
                                        return false;
                                    }

                                    @Override
                                    public boolean onResourceReady(
                                            @NonNull Drawable resource,
                                            @NonNull Object model, Target<Drawable> target,
                                            @NonNull DataSource dataSource, boolean isFirstResource) {
                                        log.e("image loading done");
                                        viewFlipper.addView(imgview);
                                        return true;
                                    }
                                }).into(imgview);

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
                        mCallback.onClickFooterItem(MainActivity.FooterItem.TERMS)
                );

                footerBinding.tvPrivacy.setOnClickListener(view ->
                        mCallback.onClickFooterItem(MainActivity.FooterItem.POLICY)
                );

                footerBinding.tvGuide.setOnClickListener(view ->
                        mCallback.onClickFooterItem(MainActivity.FooterItem.USAGE)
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
                    contentType = ContentType.values()[position];
                    if(contentType == ContentType.VIEWPAGER_EXPENSE) {
                        mainExpPagerAdapter.setInitParams((int)payloads.get(0));
                        expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);
                        mainExpPagerAdapter.notifyItemRangeChanged(0, mainExpPagerAdapter.getItemCount());
                    }
                    break;
                }
            }

        }
    }

    @Override
    public int getItemCount() {
        return ContentType.values().length;
    }

    @Override
    public int getItemViewType(int position) {
        return ContentType.values()[position].ordinal();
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