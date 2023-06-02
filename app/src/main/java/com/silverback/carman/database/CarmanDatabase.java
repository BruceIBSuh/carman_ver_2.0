package com.silverback.carman.database;

import static android.os.Environment.getExternalStorageDirectory;
import static android.os.Environment.getExternalStorageState;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.io.File;
import java.util.Objects;

@Database(entities = {
        AutoDataMakerEntity.class, // no use. AutoDataResourceRunnable and task, neither.
        AutoDataModelEntity.class, // no use
        ExpenseBaseEntity.class,
        GasManagerEntity.class,
        ServiceManagerEntity.class,
        ServicedItemEntity.class,
        FavProviderEntity.class,
        SettingPreferenceEntity.class}, version = 1, exportSchema = false)

// The DB class musb be an abstract class and due to its high cost, it should be created in a
// singleton instance.
public abstract class CarmanDatabase extends RoomDatabase {
    private static CarmanDatabase INSTANCE;
    // Abstract methods that has 0 arguments and returns the class that is annotated w/ @Dao.
    public abstract AutoDataDao autoDataModel();
    public abstract ExpenseBaseDao expenseBaseModel();
    public abstract GasManagerDao gasManagerModel();
    public abstract ServiceManagerDao serviceManagerModel();
    public abstract FavProviderDao favoriteModel();
    public abstract ServicedItemDao servicedItemModel();
    public abstract SettingPreferenceDao settingPreferenceModel();

    // Constructor as a Singleton type
    public static CarmanDatabase getDatabaseInstance(Context context) {
        if(INSTANCE == null) {
            // Checks if a volume containing external storage is available for read and write.
            boolean isStorage = Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED) ||
                    Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED_READ_ONLY);
            if(!isStorage) return null;

            File[] externalStorageVolumes = ContextCompat.getExternalFilesDirs(
                    context.getApplicationContext(), null);
            File primaryExternalStorage = externalStorageVolumes[0];
            File roomFile = new File(primaryExternalStorage, "carman_sqlite");

            INSTANCE = Room.databaseBuilder(context.getApplicationContext(), CarmanDatabase.class, roomFile.getAbsolutePath())
                    .allowMainThreadQueries()
                    .enableMultiInstanceInvalidation()
                    .fallbackToDestructiveMigration()
                    .build();
        }

        return INSTANCE;
    }

    public static void destroyInstance() {
        INSTANCE = null;
    }
}
