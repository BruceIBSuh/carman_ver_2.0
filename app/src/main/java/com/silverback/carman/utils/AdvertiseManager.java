package com.silverback.carman.utils;

import android.content.Context;

import androidx.fragment.app.FragmentManager;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.silverback.carman.MainActivity;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.dialogs.FinishingAdDialog;
import com.silverback.carman.dialogs.NotificationDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.File;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class AdvertiseManager {
    private static final LoggingHelper log = LoggingHelperFactory.create(AdvertiseManager.class);

    private Context context;
    private FragmentManager fm;
    private final FirebaseFirestore firestore;
    private int period;
    private Date postingDate;

    public AdvertiseManager(Context context) {
        this.context = context;
        fm = ((MainActivity)context).getSupportFragmentManager();
        firestore = FirebaseFirestore.getInstance();

    }

    public void queryAd(String category) {
        firestore.collection("admin_ads").whereEqualTo("ad_category", category)
                .orderBy("timestamp", Query.Direction.DESCENDING).limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(0);
                    AdvertiseObj obj = doc.toObject(AdvertiseObj.class);
                    assert obj != null;
                    period = obj.period;
                    postingDate = obj.timestamp;
                    log.i("Field value: %s, %s, %s", period, postingDate, isAdExpired());
                });
    }

    public void queryNoti() {
        CollectionReference colRef = firestore.collection("admin_noti");
        Query query = colRef.orderBy("posting_time", Query.Direction.DESCENDING).limit(1);
        query.get().addOnCompleteListener(task -> {
            boolean isNotificationExpired = false;
            if (task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                if (doc.exists()) {
                    NotificationObj notiObj = doc.toObject(NotificationObj.class);
                    int period = notiObj.postingPeriod;
                    String title = notiObj.notiTitle;
                    String content = notiObj.content;
                    Date postingDate = notiObj.postingTime;
                    Date now = Calendar.getInstance().getTime();
                    long lapse = now.getTime() - postingDate.getTime();
                    isNotificationExpired = period < TimeUnit.MILLISECONDS.toDays(lapse);

                    if(isNotificationExpired) {

                    }
                }
            }
        });
    }

    private boolean isAdExpired() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(postingDate);
        cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + period);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        Date lapsedTime = cal.getTime();

        return Calendar.getInstance().getTime().after(lapsedTime) ;
    }

    private boolean isOpeningAdExpired() {

        return false;
    }

    public boolean isEndingAdExpired() {

        return false;
    }

    public boolean isFlipperAdExpired() {
        return false;
    }

    public void showOpeningAd() {

    }

    public void showEndingAd() {

    }


    private class NotificationObj {
        @PropertyName("noti_title")
        public String notiTitle;

        @PropertyName("content")
        public String content;

        @PropertyName("posting_period")
        public int postingPeriod;

        @PropertyName("posting_time")
        public Date postingTime;

        @PropertyName("source")
        public String source;
    }

    private static class AdvertiseObj {
        @PropertyName("ad_category")
        public String adCategory;

        @PropertyName("ad_image")
        public String imgUrl;

        @PropertyName("ad_link")
        public String adLink;

        @PropertyName("ad_title")
        public String adTitle;

        @PropertyName("timestamp")
        public Date timestamp;

        @PropertyName("ad_days")
        public int period;

        public AdvertiseObj() {}



    }
}
