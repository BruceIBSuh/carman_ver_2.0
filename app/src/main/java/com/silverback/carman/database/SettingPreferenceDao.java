package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

@Dao
public abstract class SettingPreferenceDao {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingPreferenceDao.class);

    @Query("SELECT rowid FROM SettingPreferenceEntity ORDER BY rowid DESC LIMIT 1")
    public abstract int getLastRowId();


    @Query("SELECT auto_name FROM SettingPreferenceEntity")
    public abstract LiveData<List<String>> loadAutoNames();

    @Query("SELECT rowid, auto_name FROM SettingPreferenceEntity ORDER BY rowid ASC")
    public abstract LiveData<List<AutoNameId>> loadAutoNameId();

    @Query("SELECT auto_name, auto_info, fuel_type, total_mileage, avg_mileage " +
            "FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract LiveData<SettingPreference> loadAutoPreference(int autoId);

    /*
    @Query("SELECT * FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract SettingPreference getAutoPreference(int autoId);
    */

    @Query("SELECT auto_name FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract String getAutoName(int autoId);

    @Query("SELECT fuel_type FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract String getFuelType(int autoId);

    @Query("SELECT total_mileage FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract int getTotalMileage(int autoId);

    @Query("SELECT auto_info FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract LiveData<String> loadAutoInfo(int autoId);

    // Update an field separately.
    @Query("UPDATE SettingPreferenceEntity SET auto_name=:autoName WHERE rowid=:autoId")
    public abstract void updateAutoName(int autoId, String autoName);

    @Query("UPDATE SettingPreferenceEntity SET auto_info=:autoInfo WHERE rowid=:autoId")
    public abstract void updateAutoInfo(int autoId, String autoInfo);

    @Query("UPDATE SettingPreferenceEntity SET fuel_type=:fuelType WHERE rowid=:autoId")
    public abstract void updateFuelType(int autoId, String fuelType);

    @Query("UPDATE SettingPreferenceEntity SET total_mileage=:totalMileage WHERE rowid=:autoId")
    public abstract void updateTotalMileage(int autoId, int totalMileage);

    @Query("UPDATE SettingPreferenceEntity SET avg_mileage=:avgMileage WHERE rowid=:autoId")
    public abstract void updateAvgMileage(int autoId, int avgMileage);

    @Query("DELETE FROM SettingPreferenceEntity WHERE rowid=:autoId")
    public abstract void deleteAutoPreference(int autoId);

    @Insert//(onConflict=OnConflictStrategy.REPLACE)
    public abstract void insertAuto(SettingPreferenceEntity auto);

    public static class SettingPreference implements Parcelable {
        @ColumnInfo(name = "auto_name")
        public String autoName;
        @ColumnInfo(name="auto_info")
        public String autoInfo;
        @ColumnInfo(name="fuel_type")
        public String fuelType;
        @ColumnInfo(name="total_mileage")
        public int totalMileage;
        @ColumnInfo(name="avg_mileage")
        public int avgMileage;

        public SettingPreference() {}
        protected SettingPreference(Parcel in) {
            autoName = in.readString();
            autoInfo = in.readString();
            fuelType = in.readString();
            totalMileage = in.readInt();
            avgMileage = in.readInt();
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
            dest.writeString(autoName);
            dest.writeString(autoInfo);
            dest.writeString(fuelType);
            dest.writeInt(totalMileage);
            dest.writeInt(avgMileage);
        }
    }

    public static class AutoNameId {
        @ColumnInfo(name="rowid")
        public int rowid;
        @ColumnInfo(name="auto_name")
        public String autoName;
        public AutoNameId(){}
    }


}
