package com.silverback.carman.threads;

import static com.silverback.carman.threads.StationHydroTask.HYDRO_STATE_FAIL;
import static com.silverback.carman.threads.StationHydroTask.HYDRO_STATE_SUCCEED;

import android.location.Location;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class StationHydroRunnable implements Runnable {

    private final FirebaseFirestore mDB;
    private final List<HydroStationObj> hydroList;
    private final HydroStationCallback callback;

    public interface HydroStationCallback {
        Location getHydroLocation();
        void setHydroStationThread(Thread thread);
        void setFirebaseHydroList(List<HydroStationObj> hydroList);
        void notifyException(String msg);
        void handleTaskState(int state);
    }

    public StationHydroRunnable(HydroStationCallback callback) {
        this.callback = callback;
        mDB = FirebaseFirestore.getInstance();
        hydroList = new ArrayList<>();
    }



    @Override
    public void run() {
        callback.setHydroStationThread(Thread.currentThread());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);

        final Location location = callback.getHydroLocation();
        mDB.collection("hydro_station").get().addOnSuccessListener(snapshots -> {
            if(snapshots != null && snapshots.size() > 0) {
                float[] results = new float[3];
                for(DocumentSnapshot document : snapshots) {
                    Object objLat = document.get("lat");
                    Object objLng = document.get("lng");

                    if(objLat != null && objLng != null) {
                        Location.distanceBetween(
                                location.getLatitude(), location.getLongitude(),
                                (double)objLat, (double)objLng, results
                        );
                    }

                    int distance = (int) results[0];
                    if (distance < 30000) {
                        HydroStationObj obj = document.toObject(HydroStationObj.class);
                        if(obj != null) obj.setDistance(distance);
                        hydroList.add(obj);
                    }
                }

                hydroList.sort(Comparator.comparingInt(HydroStationObj::getDistance));

                callback.setFirebaseHydroList(hydroList);
                callback.handleTaskState(HYDRO_STATE_SUCCEED);
            }

        }).addOnFailureListener(e -> {
            callback.notifyException(e.getMessage());
            callback.handleTaskState(HYDRO_STATE_FAIL);
            e.printStackTrace();
        });
    }

    public static class HydroStationObj implements Parcelable {
        @Keep
        public HydroStationObj() {}
        @PropertyName("name")
        public String name;
        @PropertyName("addrs")
        public String addrs;
        @PropertyName("phone")
        public String phone;
        @PropertyName("price")
        public String price;
        @PropertyName("bizhour")
        public String bizhour;
        @PropertyName("charger")
        public int charger;
        @PropertyName("lat")
        public double lat;
        @PropertyName("lng")
        public double lng;

        private int distance;
        public void setDistance(int distance) {
            this.distance = distance;
        }
        public int getDistance() {
            return distance;
        }

        public HydroStationObj(Parcel in){
            name = in.readString();
            addrs = in.readString();
            phone = in.readString();
            price = in.readString();
            bizhour = in.readString();
            charger = in.readInt();
            lat = in.readDouble();
            lng = in.readDouble();
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(@NonNull Parcel out, int flags) {
            out.writeString(name);
            out.writeString(addrs);
            out.writeString(phone);
            out.writeString(price);
            out.writeString(bizhour);
            out.writeInt(charger);
            out.writeDouble(lat);
            out.writeDouble(lng);
        }

        public static final Parcelable.Creator<HydroStationObj> CREATOR = new Parcelable.Creator<>() {
            @Override
            public HydroStationObj createFromParcel(Parcel in) {
                return new HydroStationObj(in);
            }

            @Override
            public HydroStationObj[] newArray(int size) {
                return new HydroStationObj[size];
            }
        };
    }

}
