package com.silverback.carman.database;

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

@Dao
public abstract class SettingUserDao {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingUserDao.class);

    @Query("SELECT * FROM SettingUserEntity WHERE auto_id =:autoId")
    public abstract LiveData<UserProfile> loadUserProfile(String autoId);

    @Insert(onConflict=OnConflictStrategy.REPLACE)
    public abstract void insertUser(SettingUserEntity user);

    @Update
    public abstract void updateUser(SettingUserEntity user);

    @Delete
    public abstract void deleteUser(SettingUserEntity user);



    public static class UserProfile {
        @ColumnInfo(name = "user_id")
        public String userId;

        @ColumnInfo(name = "user_nickname")
        public String userName;

        @ColumnInfo(name="user_image")
        public String userImage;
    }

}
