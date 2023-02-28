package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Delete;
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

    @Query("SELECT nickname, user_image FROM SettingPreferenceEntity WHERE autoId =:autoId")
    public abstract LiveData<SettingPreference> loadPreference(String autoId);


    @Insert(onConflict=OnConflictStrategy.REPLACE)
    public abstract void insertPreference(SettingPreferenceEntity user);

    @Insert
    public abstract void insertUserPrefs(SettingPreferenceEntity... users);

    @Update
    public abstract void updatePreference(SettingPreferenceEntity user);

    @Delete
    public abstract void deleteUser(SettingPreferenceEntity user);


    public static class SettingPreference implements Parcelable{
        @ColumnInfo(name = "nickname")
        public String nickname;

        @ColumnInfo(name="user_image")
        public String userImage;

        public SettingPreference() {}
        protected SettingPreference(Parcel in) {
            nickname = in.readString();
            userImage = in.readString();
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
        }
    }

}
