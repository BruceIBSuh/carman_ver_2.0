package com.silverback.carman.adapters;

import android.content.Context;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.MainContentAdsBinding;
import com.silverback.carman.databinding.MainContentCarlifeBinding;
import com.silverback.carman.databinding.MainContentExpenseBinding;
import com.silverback.carman.databinding.MainContentFooterBinding;
import com.silverback.carman.databinding.MainContentNotificationBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

public class MainContentFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(MainContentFeedAdapter.class);

    // Main content components which is displayed in RecyclerView based on Enum, which makes add or
    // remove a component enabled in MainActivity.
    public enum ContentType {
        NOTIFICATION,
        BANNER_AD_1,
        VIEWPAGER_EXPENSE,
        CARLIFE,
        BANNER_AD_2,
        FOOTER
    }

    // Objects
    private Context context;
    private ContentType contentType;
    private final MainContentAdapterListener mCallback;
    private final FirebaseFirestore firestore;

    private MainContentNotificationBinding notiBinding;
    private MainContentExpenseBinding expBinding;
    private MainContentAdsBinding adsBinding;
    private MainContentCarlifeBinding carlifeBinding;
    private MainContentFooterBinding footerBinding;

    private final MainExpensePagerAdapter mainExpPagerAdapter;


    // Interface to notify the parent activity of any event
    public interface MainContentAdapterListener {
        void onClickPostingIcon(int category);
        void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position);
        void onClickFooterItem(MainActivity.FooterItem item);
    }

    // Constructor
    // The reason to typecase to FragmentActivity as param is that content feeds may have nested
    // framents, which requires
    public MainContentFeedAdapter(FragmentActivity fa, Fragment fragment) {
        this.mCallback = (MainContentAdapterListener)fa;
        //this.mCallback = callback;
        firestore = FirebaseFirestore.getInstance();
        //mainExpPagerAdapter = new MainExpensePagerAdapter(fa.getSupportFragmentManager(), fa.getLifecycle());
        mainExpPagerAdapter = new MainExpensePagerAdapter(fragment.getChildFragmentManager(), fragment.getLifecycle());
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

        switch(contentType) {
            case NOTIFICATION:
                notiBinding = MainContentNotificationBinding.inflate(inflater, parent, false);
                notiBinding.imgbtnNotification.setOnClickListener(view ->
                    mCallback.onClickPostingIcon(Constants.BOARD_NOTIFICATION)
                );

                return new ViewHolder(notiBinding.getRoot());

            case VIEWPAGER_EXPENSE:
                expBinding = MainContentExpenseBinding.inflate(inflater, parent, false);
                return new ViewHolder(expBinding.getRoot());

            case CARLIFE:
                carlifeBinding = MainContentCarlifeBinding.inflate(inflater, parent, false);
                carlifeBinding.imgbtnCarlife.setOnClickListener(view ->
                    mCallback.onClickPostingIcon(Constants.BOARD_RECENT)
                );
                return new ViewHolder(carlifeBinding.getRoot());

            case BANNER_AD_1: //case BANNDER_AD_2:
                adsBinding = MainContentAdsBinding.inflate(inflater, parent, false);
                return new ViewHolder(adsBinding.getRoot());

            case BANNER_AD_2:
                // ViewHolder views must not be attached when created. Ensure that you are not passing
                // 'true' to the attachToRoot parameter of LayoutInflater.inflate(..., boolean attachToRoot)
                adsBinding = MainContentAdsBinding.inflate(inflater, parent, false);
                adsBinding.imgviewAd.setVisibility(View.GONE);
                return new ViewHolder(adsBinding.getRoot());

            case FOOTER:
                footerBinding = MainContentFooterBinding.inflate(inflater, parent, false);
                return new ViewHolder(footerBinding.getRoot());

            default: return new ViewHolder(notiBinding.getRoot());
        }
    }


    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        contentType = ContentType.values()[position];
        switch(contentType) {
            case NOTIFICATION:
                firestore.collection("admin_post").orderBy("timestamp", Query.Direction.DESCENDING)
                        .limit(Constants.MAIN_NOTI_POST_NUM)
                        .addSnapshotListener((querySanpshots, e) -> {
                            if(e != null || querySanpshots == null) return;

                            MainRecentPostAdapter adapter = new MainRecentPostAdapter(
                                    querySanpshots, Constants.BOARD_NOTIFICATION, mCallback
                            );

                            notiBinding.recyclerview.setAdapter(adapter);
                            // Attach a thumbnail if any post contains an image.
                            for(DocumentSnapshot snapshot : querySanpshots) {
                                if(snapshot.get("post_images") != null) {
                                    attachThumbnailIcon(snapshot, notiBinding.thumbnail);
                                    break;
                                }
                            }
                        });
                break;

            case VIEWPAGER_EXPENSE:
                log.i("VIEWPAGER_EXPENSE");
                expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);
                //mainExpPagerAdapter.notifyItemRangeChanged(0, mainExpPagerAdapter.getItemCount());
                //mainExpPagerAdapter.notifyDataSetChanged();
                break;

            case CARLIFE:
                firestore.collection("user_post").orderBy("timestamp", Query.Direction.DESCENDING)
                        .limit(Constants.MAIN_RECENT_POST_NUM)
                        .addSnapshotListener((querySnapshots, e) -> {
                            if(e != null || querySnapshots == null) return;

                            MainRecentPostAdapter adapter = new MainRecentPostAdapter(
                                    querySnapshots, Constants.BOARD_RECENT, mCallback
                            );

                            carlifeBinding.recyclerCarlife.setAdapter(adapter);

                            for(DocumentSnapshot snapshot : querySnapshots) {
                                if(snapshot.get("post_images") != null) {
                                    attachThumbnailIcon(snapshot, carlifeBinding.thumbnail);
                                    break;
                                }
                            }
                        });
                break;

            case BANNER_AD_1:
                adsBinding.imgviewAd.setImageResource(R.drawable.ad_ioniq5);
                break;

            case BANNER_AD_2:
                AdView adView = new AdView(context);
                adView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                adsBinding.getRoot().addView(adView);

                WindowManager wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                Display display = wm.getDefaultDisplay();
                DisplayMetrics outMetrics = new DisplayMetrics();
                display.getMetrics(outMetrics);
                float pxWidth = outMetrics.widthPixels;
                float density = outMetrics.density;

                int adWidth = (int) (pxWidth / density);
                AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context,adWidth);

                AdRequest adRequest = new AdRequest.Builder().build();
                adView.setAdSize(adSize);
                adView.loadAd(adRequest);

                //DisplayMetrics metrics = context.getResources().getDisplayMetrics();
                //int width = metrics.widthPixels;
                /*
                AdView bannerView = new AdView(context);
                AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context, 320);
                bannerView.setAdSize(adSize);
                bannerView.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
                AdRequest adRequest = new AdRequest.Builder().build();
                bannerView.loadAd(adRequest);
                adsBinding.getRoot().addView(bannerView);

                 */
                break;

            case FOOTER:
                footerBinding.tvTerms.setOnClickListener(view -> {
                    mCallback.onClickFooterItem(MainActivity.FooterItem.TERMS);
                });

                footerBinding.tvPrivacy.setOnClickListener(view -> {
                    mCallback.onClickFooterItem(MainActivity.FooterItem.POLICY);
                });

                footerBinding.tvGuide.setOnClickListener(view -> {
                    mCallback.onClickFooterItem(MainActivity.FooterItem.MENUTREE);
                });
                break;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            log.i("partial binding: %s", payloads.get(0));
            contentType = ContentType.values()[position];
            if(contentType == ContentType.VIEWPAGER_EXPENSE) {
                log.i("Content expense pager: %s", payloads.get(0)); // payloads.get(0) autoId
                //if((Integer)payloads.get(0) >= 0) {
                mainExpPagerAdapter.setInitParams((int)payloads.get(0));
                mainExpPagerAdapter.notifyItemRangeChanged(0, mainExpPagerAdapter.getItemCount(), payloads.get(0));
                //expBinding.mainPagerExpense.setAdapter(mainExpPagerAdapter);
                //final int total = (Integer)obj;

                //}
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
            List<?> imageList = (List<?>)snapshot.get("post_images");
            assert imageList != null;
            Uri imgUri = Uri.parse((String)imageList.get(0));
            Glide.with(context).load(imgUri).fitCenter().into(imgview);
        }
    }
}