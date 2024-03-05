package com.silverback.carman.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.gif.GifDrawable;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.R;
import com.silverback.carman.databinding.ActivityMainBinding;
import com.silverback.carman.dialogs.FinishingAdDialog;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class AdvertiseManager {

    private final Context context;
    private final FirebaseFirestore firestore;
    private final AdManagerCallback callback;
    private DocumentSnapshot snapshot;
    private AdvertiseObj adObj;
    private boolean isAdChecked;

    public interface AdManagerCallback {
        void initAdSequence(String title, String content, boolean isExpired);
        void notifyBottomSheetAd(boolean isVisible, int period);
        void notifyBottomSheetChecked(boolean isChecked);
        void notifyFinishApp();
    }

    public AdvertiseManager(Context context) {
        this.context = context;
        firestore = FirebaseFirestore.getInstance();
        this.callback = (AdManagerCallback)context;


    }

    public Task<QuerySnapshot> queryAdvertise(String category) {
        return firestore.collection("admin_ads").whereEqualTo("ad_category", category)
                .orderBy("timestamp", Query.Direction.DESCENDING).limit(1)
                .get();

    }

    private boolean isAdExpired(Date postingDate, int period) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(postingDate);
        cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + period);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        Date expired = cal.getTime();

        return Calendar.getInstance().getTime().after(expired) ;
    }

    public void checkOpeningAlertExpired() {
        CollectionReference colRef = firestore.collection("admin_alert");
        Query query = colRef.orderBy("posting_time", Query.Direction.DESCENDING).limit(1);
        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                if (doc.exists()) {
                    NotificationObj notiObj = doc.toObject(NotificationObj.class);
                    assert notiObj != null;

                    int period = notiObj.postingPeriod;
                    String title = notiObj.notiTitle;
                    String content = notiObj.content;

                    Date postingDate = notiObj.postingTime;
                    Date now = Calendar.getInstance().getTime();

                    long lapse = now.getTime() - postingDate.getTime();
                    boolean isNotificationExpired = period < TimeUnit.MILLISECONDS.toDays(lapse);

                    callback.initAdSequence(title, content, isNotificationExpired);
                }
            }
        });
    }

    public void checkBottomSheetAdVisible(int period, long checkedTime, boolean isChecked) {
        boolean isCheckedTimeLapsed;
        if(isChecked) {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(checkedTime);
            cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + period);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            Date invisibleTime = cal.getTime();
            isCheckedTimeLapsed = Calendar.getInstance().getTime().after(invisibleTime);
        } else isCheckedTimeLapsed = true;

        if(isCheckedTimeLapsed) {
            queryAdvertise("opening").addOnSuccessListener(querySnapshot -> {
                snapshot = querySnapshot.getDocuments().get(0);
                adObj = snapshot.toObject(AdvertiseObj.class);
                assert adObj != null;

                int postingDays = adObj.days;
                Date postingDate = adObj.timestamp;
                boolean isBottomSheetExpired = isAdExpired(postingDate, postingDays);

                callback.notifyBottomSheetAd(isBottomSheetExpired, period);
            });
        }
    }

    public void showBottomSheetAd(ActivityMainBinding binding, int days) {
        RelativeLayout layout = binding.includeBottomsheet.bottomSheet;
        layout.setVisibility(View.VISIBLE);

        BottomSheetBehavior<RelativeLayout> behavior = BottomSheetBehavior.from(layout);
        behavior.setHideable(true);
        behavior.setFitToContents(true);
        behavior.setDraggable(false);

        ImageView adHolder = binding.includeBottomsheet.frameBottomsheetAdd;
        String imgUrl = adObj.imgUrl;
        final int height = adHolder.getMeasuredHeight();

        RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );

        if(adObj.adFormat.matches("gif")) {
            Glide.with(context).asGif().load(imgUrl)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .override(params.width, height)
                    .into(new CustomTarget<GifDrawable>() {
                        @Override
                        public void onResourceReady(@NonNull GifDrawable resource,
                                                    @Nullable @org.jetbrains.annotations.Nullable
                                                    Transition<? super GifDrawable> transition) {
                            int marginTop = binding.includeBottomsheet.viewHeader.getHeight();
                            params.setMargins(0, marginTop, 0, 0);
                            adHolder.setLayoutParams(params);
                            adHolder.setBackgroundColor(ContextCompat.getColor(context, android.R.color.transparent));
                            adHolder.setImageDrawable(resource);
                            resource.start();
                        }

                        @Override
                        public void onLoadCleared(@Nullable @org.jetbrains.annotations.Nullable
                                                  Drawable placeholder) {}
                    });


        } else {
            Glide.with(context).asBitmap().load(imgUrl)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .into(new CustomTarget<Bitmap>() {
                        @Override
                        public void onResourceReady(@NonNull Bitmap resource,
                                                    @Nullable @org.jetbrains.annotations.Nullable
                                                    Transition<? super Bitmap> transition) {


                            int marginTop = binding.includeBottomsheet.viewHeader.getHeight();
                            params.setMargins(0, marginTop, 0, 0);
                            adHolder.setLayoutParams(params);
                            adHolder.setImageBitmap(resource);
                        }

                        @Override
                        public void onLoadCleared(@Nullable @org.jetbrains.annotations.Nullable
                                                  Drawable placeholder) {}
                    });
        }

        String msg = (days == 1) ?
                context.getResources().getString(R.string.main_bottomsheet_no_today) :
                String.format("%s" + context.getResources().getString(R.string.main_bottomsheet_no_days), days);
        binding.includeBottomsheet.chkbox.setText(msg);

        adHolder.setOnClickListener(view -> {
            if(!TextUtils.isEmpty(adObj.adLink)) {
                Intent adIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(adObj.adLink));
                context.startActivity(adIntent);
            }
        });

        binding.includeBottomsheet.chkbox.setOnCheckedChangeListener(
                (buttonView, isChecked) -> isAdChecked = isChecked
        );

        binding.includeBottomsheet.imgbtnExit.setOnClickListener(v -> {
            int bottomSheetHeight = layout.getHeight();
            ValueAnimator anim = ValueAnimator.ofInt(bottomSheetHeight, 0);
            anim.setDuration(500).start();
            anim.addUpdateListener(valueAnimator ->
                    behavior.setPeekHeight((int)valueAnimator.getAnimatedValue())
            );

            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    super.onAnimationEnd(animation);
                    callback.notifyBottomSheetChecked(isAdChecked);
                }
            });
        });
    }

    public void showFinishingAd(FragmentManager fm) {
        queryAdvertise("closing").addOnSuccessListener(querySnapshot -> {
            DocumentSnapshot snapshot = querySnapshot.getDocuments().get(0);
            AdvertiseObj adObj = snapshot.toObject(AdvertiseObj.class);
            assert adObj != null;

            int postingDays = adObj.days;
            Date postingDate = adObj.timestamp;
            boolean isExpired = isAdExpired(postingDate, postingDays);

            if(!isExpired) {
                FinishingAdDialog finishDialog = new FinishingAdDialog(context);
                finishDialog.setCancelable(false);

                Bundle bundle = new Bundle();
                bundle.putString("adImage", adObj.imgUrl);
                bundle.putString("adLink", adObj.adLink);
                finishDialog.setArguments(bundle);

                finishDialog.show(fm, finishDialog.getTag());

                fm.setFragmentResultListener("finish", finishDialog, (req, res) -> {
                    if(!req.matches("finish")) return;

                    if(res.getBoolean("isLinkClicked")) {
                        snapshot.getReference().update("ad_cnt", FieldValue.increment(1));
                    }

                    if(res.getInt("resultKey") == 0) callback.notifyFinishApp();
                });

            } else {
                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                builder.setMessage(context.getString(R.string.main_alert_closing_app));

                builder.setPositiveButton(context.getString(R.string.btn_confirm), (dialogInterface, i) ->
                                callback.notifyFinishApp()
                ).setNegativeButton(context.getString(R.string.btn_cancel), (dialogInterface, i) -> {});

                builder.show();
            }

        }).addOnFailureListener(e -> callback.notifyFinishApp());

    }

    private void downloadAdImage(String urlString) {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            boolean isExternalStorageWritable = Environment.getExternalStorageState()
                    .equals(Environment.MEDIA_MOUNTED);
            if (!isExternalStorageWritable) return;

            File[] externalStorageVolumes = ContextCompat.getExternalFilesDirs(
                    context.getApplicationContext(), null);
            File primaryExternalStorage = externalStorageVolumes[0];
            File adFile = new File(primaryExternalStorage, "bottomAd.jpg");

            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                InputStream is = conn.getInputStream();
                BufferedInputStream bis = new BufferedInputStream(is);
                Bitmap bitmap = BitmapFactory.decodeStream(bis);
                for (File file : Objects.requireNonNull(primaryExternalStorage.listFiles())) {
                    if (file.getName().contains("adEndingImages")) {
                        if (file.delete()) break;
                    }
                }

                saveAdImagesInStorage(bitmap, adFile);
                bis.close();
                is.close();

            } catch (IOException e) {
                StackTraceElement[] elements = e.getStackTrace();
                for(StackTraceElement element : elements) {
                    Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                }
            }

        });
    }

    private void saveAdImagesInStorage(Bitmap bitmap, File adFile) {
        byte[] byteAdImage = compressAdImage(bitmap);
        try(FileOutputStream fos = new FileOutputStream(adFile);
            BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            bos.write(byteAdImage);

        } catch(IOException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

    }

    private byte[] compressAdImage(Bitmap bitmap)  {
        int compressDensity = 100;
        int streamLength;
        ByteArrayOutputStream baos;
        byte[] bmpByteArray;

        do {
            baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, compressDensity, baos);
            bmpByteArray = baos.toByteArray();
            streamLength = bmpByteArray.length;
            compressDensity -= 5;

        } while (streamLength >= Constants.MAX_CLOSING_AD_SIZE);

        return bmpByteArray;
    }


    private static class NotificationObj {
        @PropertyName("title")
        public String notiTitle;
        @PropertyName("content")
        public String content;
        @PropertyName("posting_period")
        public int postingPeriod;
        @PropertyName("posting_time")
        public Date postingTime;
    }

    private static class AdvertiseObj {
        @PropertyName("ad_image")
        public String imgUrl;
        @PropertyName("ad_link")
        public String adLink;
        @PropertyName("timestamp")
        public Date timestamp;
        @PropertyName("ad_days")
        public int days;
        @PropertyName("ad_format")
        public String adFormat;
    }
}
