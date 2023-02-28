package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Ignore;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

@Dao
public abstract class SettingPreferenceDao {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingPreferenceDao.class);

    @Query("SELECT nickname FROM SettingPreferenceEntity")
    public abstract List<String> getUserNames();

    @Query("SELECT nickname FROM SettingPreferenceEntity WHERE autoId = :autoId")
    public abstract LiveData<String> getCurrentName(int autoId);

    @Query("SELECT * FROM SettingPreferenceEntity WHERE autoId = :autoId")
    public abstract SettingPreference getPreference(int autoId);

    @Query("SELECT * FROM SettingPreferenceEntity WHERE autoId =:autoId")
    public abstract LiveData<SettingPreference> loadPreference(int autoId);

    @Query("SELECT * FROM SettingPreferenceEntity WHERE autoId = :autoId LIMIT 1")
    public abstract LiveData<SettingPreference> onPreferenceChanged(int autoId);


    @Insert(onConflict=OnConflictStrategy.REPLACE)
    public abstract void insertPreference(SettingPreferenceEntity user);

    @Insert
    public abstract void insertUserPrefs(List<SettingPreferenceEntity> userList);

    @Update
    public abstract void updatePreference(SettingPreferenceEntity user);

    @Delete
    public abstract void deleteUser(SettingPreferenceEntity user);



    public static class SettingPreference implements Parcelable {
        @ColumnInfo(name = "nickname")
        public String nickname;
        @ColumnInfo(name="user_image")
        public String userImage;
        @ColumnInfo(name="auto_info")
        public String autoInfo;
        @ColumnInfo(name="fuel_type")
        public String fuelType;
        @ColumnInfo(name="total_mileage")
        public int totalMileage;
        @ColumnInfo(name="avg_mileage")
        public int avgMileage;
        /*
        @ColumnInfo(name="dist_sido")
        public String distSido;
        @ColumnInfo(name="dist_sigun")
        public String distSigun;
        @ColumnInfo(name="radius_gas")
        public int radiusGas;
        @ColumnInfo(name="radius_elec")
        public int radiusElec;
        @Ignore
        @ColumnInfo(name="radius_hydro")
        public int radiusHydro;
        @ColumnInfo(name="fav_gas")
        public String favGas;
        @ColumnInfo(name="fav_svc")
        public String favSvc;
        @ColumnInfo(name="geofence")
        public boolean isGeofence;
        @ColumnInfo(name="svc_check_opt")
        public String svcCheckOpt;
        @ColumnInfo(name="svc_check_item")
        public String svcCheckItem;
        @ColumnInfo(name="btn_service")
        public boolean btnServiceOn;
        @ColumnInfo(name="btn_elec")
        public boolean btnElecOn;
        @ColumnInfo(name="btn_hydro")
        public boolean btnHydroOn;
        */
        public SettingPreference() {}
        protected SettingPreference(Parcel in) {
            nickname = in.readString();
            userImage = in.readString();
            autoInfo = in.readString();//JSON String
            fuelType = in.readString();
            totalMileage = in.readInt();
            avgMileage = in.readInt();
            /*
            distSido = in.readString();
            distSigun = in.readString();
            radiusGas = in.readInt();
            radiusElec = in.readInt();
            radiusHydro = in.readInt();
            favGas = in.readString();
            favSvc = in.readString();
            isGeofence = in.readByte() != 0;
            svcCheckOpt = in.readString();
            svcCheckItem = in.readString();
            btnServiceOn = in.readByte() != 0;
            btnElecOn = in.readByte() != 0;
            btnHydroOn = in.readByte() != 0;

             */

        }

        public static final Creator<SettingPreference> CREATOR = new Creator<SettingPreference>() {
            @Override
            public SettingPreference createFromParcel(Parcel in) {
                return new SettingPreference(in);
            }

            @Override
            public SettingPreference[] newArray(int size) {
                return new SettingPreference[size];
            }
        };

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(@NonNull Parcel dest, int flags) {
            dest.writeString(nickname);
            dest.writeString(userImage);
            dest.writeString(autoInfo);
            dest.writeString(fuelType);
            dest.writeInt(totalMileage);
            dest.writeInt(avgMileage);
            /*
            dest.writeString(distSido);
            dest.writeString(distSigun);
            dest.writeInt(radiusGas);
            dest.writeInt(radiusElec);
            dest.writeInt(radiusHydro);
            dest.writeString(favGas);
            dest.writeString(favSvc);
            dest.writeByte((byte)(isGeofence?1:0));
            dest.writeString(svcCheckOpt);
            dest.writeString(svcCheckItem);
            dest.writeByte((byte)(btnServiceOn?1:0));
            dest.writeByte((byte)(btnElecOn?1:0));
            dest.writeByte((byte)(btnHydroOn?1:0));

             */
        }
    }

}
