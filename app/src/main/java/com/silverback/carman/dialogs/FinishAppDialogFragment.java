package com.silverback.carman.dialogs;


import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FileDownloadTask;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogFinishAppBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.File;
import java.io.IOException;

import retrofit2.http.Url;

/**
 * A simple {@link DialogFragment} subclass.
 */
public class FinishAppDialogFragment extends DialogFragment implements View.OnClickListener{
    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(FinishAppDialogFragment.class);
    private static final String AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111";

    private CollectionReference colRef;
    private Context context;
    private DialogFinishAppBinding binding;
    private AdView adView;
    private boolean initialLayoutComplete = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();
        //MobileAds.initialize(context);
        adView = new AdView(context);
        colRef = FirebaseFirestore.getInstance().collection("admin_ads");

    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = DialogFinishAppBinding.inflate(inflater, container, false);

        if(adView.getParent() != null) ((ViewGroup)adView.getParent()).removeView(adView);
        binding.frameAd.addView(adView);


        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(() -> {

            colRef.orderBy("ad_datetime", Query.Direction.DESCENDING).limit(1).get()
                    .addOnSuccessListener(snapshots -> {
                        for(QueryDocumentSnapshot snapshot : snapshots) {
                            String adImage = snapshot.getString("ad_image");
                            Uri adUri = Uri.parse(adImage);
                            Glide.with(this).load(adUri).into(binding.imgviewFinishAds);
                        }

                    }).addOnFailureListener(Throwable::printStackTrace);

//            storageRef.child("savethearctic.png").getDownloadUrl().addOnSuccessListener(uri -> {
//                log.i("image uri: %s", uri);
//                Glide.with(this).load(uri).into(binding.imgviewFinishAds);
//            });

            // The ad unit ID can only be set once on AdView.
            if(!initialLayoutComplete) {
                initialLayoutComplete = true;
                loadBanner();
            }
        });

        binding.btnExit.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(this);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        //binding.frameAd.addView(adView);

//        try {
//            /*
//            File localFile = File.createTempFile("greenpeace", "png");
//            log.i("ad view local file: %s", localFile);
//            Glide.with(this).load(localFile).into(binding.imgviewFinishAd);
//
//             */
//            /*
//            storageRef.getFile(localFile).addOnSuccessListener(taskSnapshot -> {
//                log.i("local file downloaded");
//                Glide.with(this).load(localFile).into(binding.advertiseView);
//            });
//
//             */
//
//            });
//
//        } catch(IOException e) {e.printStackTrace();}
//        });
//    }
    }


    @Override
    public void onClick(View view) {
        if(view.getId() == R.id.btn_exit) {
            Bundle bundle = new Bundle();
            bundle.putInt("resultKey", 0);
            getParentFragmentManager().setFragmentResult("reqFinish", bundle);
        }

        this.dismiss();
    }

    private void loadBanner() {
        adView.setAdUnitId(AD_UNIT_ID);
        AdSize adSize = getAdSize();
        adView.setAdSize(adSize);

        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    private AdSize getAdSize() {
        WindowManager wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        DisplayMetrics outMetrics = new DisplayMetrics();
        display.getMetrics(outMetrics);
        float pxWidth = outMetrics.widthPixels;
        float density = outMetrics.density;
        int adWidth = (int) (pxWidth / density);

        //AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context,adWidth);
        //AdRequest adRequest = new AdRequest.Builder().build();
        //advertiseView.setAdSize(adSize);
        //advertiseView.loadAd(adRequest);

        /* Alternative code
        DisplayMetrics displayMetrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);

        float adWidthPixels = binding.frameAd.getWidth();
        // If the ad hasn't been laid out, default to the full screen width.
        if (adWidthPixels == 0f) {
            adWidthPixels = displayMetrics.widthPixels;
        }

        float density = getResources().getDisplayMetrics().density;
        int adWidth = (int) (adWidthPixels / density);

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth);
         */

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth);
    }
}
