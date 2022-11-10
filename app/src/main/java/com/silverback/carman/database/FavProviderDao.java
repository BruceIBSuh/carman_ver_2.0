package com.silverback.carman.database;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.TypeConverter;
import androidx.room.Update;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.silverback.carman.threads.StationFavRunnable;

import java.lang.reflect.Type;
import java.util.List;

@Dao
public interface FavProviderDao {
    // Query all the favorite providers in the entity.
    @Query("SELECT * FROM FavProviderEntity")
    List<FavProviderEntity> loadAllFavProviders();

    @Query("SELECT COUNT(_id) FROM FavProviderEntity WHERE category = :category")
    int countFavoriteNumber(int category);

    @Query("SELECT OS_NM, category, UNI_ID, OIL_PRICES, PREV_PRICES FROM FavProviderEntity " +
            "WHERE category = :category AND placeholder = 0")
    LiveData<FirstSetFavorite> getFirstFav(int category);

    @Query("SELECT * FROM FavProviderEntity WHERE category = :category ORDER BY placeholder ASC")
    LiveData<List<FavProviderEntity>> queryFavProviders(int category);

    //@Query("SELECT OS_NM, UNI_ID, category FROM FavProviderEntity WHERE placeholder = 0")
    @Query("SELECT OS_NM, category, UNI_ID, OIL_PRICES, PREV_PRICES FROM FavProviderEntity WHERE placeholder = 0")
    LiveData<List<FirstSetFavorite>> queryFirstFav();

    @Query("SELECT * FROM FavProviderEntity WHERE OS_NM = :stnName OR UNI_ID = :stnId")
    FavProviderEntity findFavoriteProvider(String stnName, String stnId);

    @Query("SELECT OS_NM FROM FavProviderEntity " +
            "WHERE OS_NM = :stnName AND UNI_ID = :stnId AND category = :category")
    LiveData<String> findFavStation(String stnName, String stnId, int category);

    @Query("SELECT * FROM FavProviderEntity WHERE UNI_ID = :stnId")
    FavProviderEntity queryGeofenceProvider(String stnId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertProvider(FavProviderEntity favorite);

    @Update
    void updateFavoriteProvider(FavProviderEntity entity);

    @Update
    void updatePlaceHolder(List<FavProviderEntity> list);

    @Update
    void updateFirstFav(FavProviderEntity entity);

    @Delete
    void deleteProvider(FavProviderEntity provider);
    /*
    @Query("SELECT * FROM FavProviderEntity")
    List<FavProviderEntity> loadAllFavoriteProvider();
    // The total number of the favorite stations and service centers
    @Query("SELECT COUNT(_id) FROM FavProviderEntity WHERE category = :category")
    int countFavoriteNumber(int category);

    @Query("SELECT favorite_id FROM FavProviderEntity WHERE category = :category AND placeholder = 0")
    LiveData<String> getFirstFavorite(int category);

    // Query the favorite list with GAS or SERVICE being sorted.
    @Query("SELECT * FROM FavProviderEntity WHERE category = :category ORDER BY placeholder ASC")
    LiveData<List<FavProviderEntity>> queryFavoriteProviders(int category);

    // Query the favorite provider set in the first placeholder of SettingFavListFragment and
    // SettingFavSvcFragment respectively.
    @Query("SELECT favorite_name, favorite_id, category FROM FavProviderEntity WHERE placeholder = 0")
    LiveData<List<FirstSetFavorite>> queryFirstSetFavorite();

    @Query("SELECT * FROM FavProviderEntity WHERE favorite_name = :stnName OR favorite_id = :stnId")
    FavProviderEntity findFavoriteProvider(String stnName, String stnId);

    @Query("SELECT favorite_name FROM FavProviderEntity " +
            "WHERE favorite_name = :stnName AND favorite_id = :stnId AND category = :category")
    LiveData<String> findFavoriteGasName(String stnName, String stnId, int category);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertFavoriteProvider(FavProviderEntity favorite);

    @Update
    void updatePlaceHolder(List<FavProviderEntity> list);

    @Delete
    void deleteProvider(FavProviderEntity provider);
    */

    // class of the oil subset which indicates what is the first set station and service in
    // SettingPreferenceFragment
    class FirstSetFavorite {
        @ColumnInfo(name = "OS_NM")
        public String favoriteName;
        @ColumnInfo(name = "category")
        public int category;
        @ColumnInfo(name = "UNI_ID")
        public String providerId;
        @ColumnInfo(name = "OIL_PRICES")
        public String oilPrices;
        @ColumnInfo(name = "PREV_PRICES")
        public String prevPrices;

        @TypeConverter
        public String convListToJson(@NonNull List<StationFavRunnable.OilPrice> oilPriceList) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<StationFavRunnable.OilPrice>>(){}.getType();
            return gson.toJson(oilPriceList, type);
        }

        @TypeConverter
        public List<StationFavRunnable.OilPrice> convJsonToList(String oilPrices) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<StationFavRunnable.OilPrice>>(){}.getType();
            return gson.fromJson(oilPrices, type);
        }
    }
}
