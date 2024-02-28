package com.silverback.carman.database;

import android.content.Context;
import android.os.Environment;

import androidx.core.content.ContextCompat;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.io.File;

@Database(entities = {
        ExpenseBaseEntity.class,
        GasManagerEntity.class,
        ServiceManagerEntity.class,
        ServicedItemEntity.class,
        FavProviderEntity.class,
        SettingPreferenceEntity.class},
        version = 1,
        exportSchema = false)

public abstract class CarmanDatabase extends RoomDatabase {
    private static CarmanDatabase INSTANCE;

    public abstract ExpenseBaseDao expenseBaseModel();
    public abstract GasManagerDao gasManagerModel();
    public abstract ServiceManagerDao serviceManagerModel();
    public abstract FavProviderDao favoriteModel();
    public abstract ServicedItemDao servicedItemModel();
    public abstract SettingPreferenceDao settingPreferenceModel();

    public static CarmanDatabase getDatabaseInstance(Context context) {
        if(INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(context.getApplicationContext(), CarmanDatabase.class, "room_carman")
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
        }

        return INSTANCE;
    }

    public static void destroyInstance() {
        INSTANCE = null;
    }
}
