package com.silverback.carman.database;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class FavProviderDao_Impl implements FavProviderDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<FavProviderEntity> __insertionAdapterOfFavProviderEntity;

  private final EntityDeletionOrUpdateAdapter<FavProviderEntity> __deletionAdapterOfFavProviderEntity;

  private final EntityDeletionOrUpdateAdapter<FavProviderEntity> __updateAdapterOfFavProviderEntity;

  public FavProviderDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfFavProviderEntity = new EntityInsertionAdapter<FavProviderEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `FavProviderEntity` (`_id`,`UNI_ID`,`category`,`placeholder`,`OS_NM`,`POLL_DIV_CD`,`VAN_ADR`,`NEW_ADR`,`geo_latitude`,`geo_longitude`,`CAR_WASH_YN`,`CVS_YN`,`MAINT_YN`,`OIL_PRICES`,`PREV_PRICES`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final FavProviderEntity entity) {
        statement.bindLong(1, entity._id);
        if (entity.stationId == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.stationId);
        }
        statement.bindLong(3, entity.category);
        statement.bindLong(4, entity.placeHolder);
        if (entity.stationName == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.stationName);
        }
        if (entity.company == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.company);
        }
        if (entity.addrsOld == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.addrsOld);
        }
        if (entity.addrsNew == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.addrsNew);
        }
        statement.bindDouble(9, entity.latitude);
        statement.bindDouble(10, entity.longitude);
        if (entity.carWashYN == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.carWashYN);
        }
        if (entity.cvsYN == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.cvsYN);
        }
        if (entity.maintYN == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.maintYN);
        }
        if (entity.oilPrices == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.oilPrices);
        }
        if (entity.prevPrices == null) {
          statement.bindNull(15);
        } else {
          statement.bindString(15, entity.prevPrices);
        }
      }
    };
    this.__deletionAdapterOfFavProviderEntity = new EntityDeletionOrUpdateAdapter<FavProviderEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `FavProviderEntity` WHERE `_id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final FavProviderEntity entity) {
        statement.bindLong(1, entity._id);
      }
    };
    this.__updateAdapterOfFavProviderEntity = new EntityDeletionOrUpdateAdapter<FavProviderEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `FavProviderEntity` SET `_id` = ?,`UNI_ID` = ?,`category` = ?,`placeholder` = ?,`OS_NM` = ?,`POLL_DIV_CD` = ?,`VAN_ADR` = ?,`NEW_ADR` = ?,`geo_latitude` = ?,`geo_longitude` = ?,`CAR_WASH_YN` = ?,`CVS_YN` = ?,`MAINT_YN` = ?,`OIL_PRICES` = ?,`PREV_PRICES` = ? WHERE `_id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final FavProviderEntity entity) {
        statement.bindLong(1, entity._id);
        if (entity.stationId == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.stationId);
        }
        statement.bindLong(3, entity.category);
        statement.bindLong(4, entity.placeHolder);
        if (entity.stationName == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.stationName);
        }
        if (entity.company == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.company);
        }
        if (entity.addrsOld == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.addrsOld);
        }
        if (entity.addrsNew == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.addrsNew);
        }
        statement.bindDouble(9, entity.latitude);
        statement.bindDouble(10, entity.longitude);
        if (entity.carWashYN == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.carWashYN);
        }
        if (entity.cvsYN == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.cvsYN);
        }
        if (entity.maintYN == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.maintYN);
        }
        if (entity.oilPrices == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.oilPrices);
        }
        if (entity.prevPrices == null) {
          statement.bindNull(15);
        } else {
          statement.bindString(15, entity.prevPrices);
        }
        statement.bindLong(16, entity._id);
      }
    };
  }

  @Override
  public void insertProvider(final FavProviderEntity favorite) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfFavProviderEntity.insert(favorite);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void deleteProvider(final FavProviderEntity provider) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __deletionAdapterOfFavProviderEntity.handle(provider);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void updateFavoriteProvider(final FavProviderEntity entity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __updateAdapterOfFavProviderEntity.handle(entity);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void updatePlaceHolder(final List<FavProviderEntity> list) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __updateAdapterOfFavProviderEntity.handleMultiple(list);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void updateFirstFav(final FavProviderEntity entity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __updateAdapterOfFavProviderEntity.handle(entity);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public List<FavProviderEntity> loadAllFavProviders() {
    final String _sql = "SELECT * FROM FavProviderEntity";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "_id");
      final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "UNI_ID");
      final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
      final int _cursorIndexOfPlaceHolder = CursorUtil.getColumnIndexOrThrow(_cursor, "placeholder");
      final int _cursorIndexOfStationName = CursorUtil.getColumnIndexOrThrow(_cursor, "OS_NM");
      final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "POLL_DIV_CD");
      final int _cursorIndexOfAddrsOld = CursorUtil.getColumnIndexOrThrow(_cursor, "VAN_ADR");
      final int _cursorIndexOfAddrsNew = CursorUtil.getColumnIndexOrThrow(_cursor, "NEW_ADR");
      final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_latitude");
      final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_longitude");
      final int _cursorIndexOfCarWashYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CAR_WASH_YN");
      final int _cursorIndexOfCvsYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CVS_YN");
      final int _cursorIndexOfMaintYN = CursorUtil.getColumnIndexOrThrow(_cursor, "MAINT_YN");
      final int _cursorIndexOfOilPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "OIL_PRICES");
      final int _cursorIndexOfPrevPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "PREV_PRICES");
      final List<FavProviderEntity> _result = new ArrayList<FavProviderEntity>(_cursor.getCount());
      while (_cursor.moveToNext()) {
        final FavProviderEntity _item;
        _item = new FavProviderEntity();
        _item._id = _cursor.getInt(_cursorIndexOfId);
        if (_cursor.isNull(_cursorIndexOfStationId)) {
          _item.stationId = null;
        } else {
          _item.stationId = _cursor.getString(_cursorIndexOfStationId);
        }
        _item.category = _cursor.getInt(_cursorIndexOfCategory);
        _item.placeHolder = _cursor.getInt(_cursorIndexOfPlaceHolder);
        if (_cursor.isNull(_cursorIndexOfStationName)) {
          _item.stationName = null;
        } else {
          _item.stationName = _cursor.getString(_cursorIndexOfStationName);
        }
        if (_cursor.isNull(_cursorIndexOfCompany)) {
          _item.company = null;
        } else {
          _item.company = _cursor.getString(_cursorIndexOfCompany);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsOld)) {
          _item.addrsOld = null;
        } else {
          _item.addrsOld = _cursor.getString(_cursorIndexOfAddrsOld);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsNew)) {
          _item.addrsNew = null;
        } else {
          _item.addrsNew = _cursor.getString(_cursorIndexOfAddrsNew);
        }
        _item.latitude = _cursor.getDouble(_cursorIndexOfLatitude);
        _item.longitude = _cursor.getDouble(_cursorIndexOfLongitude);
        if (_cursor.isNull(_cursorIndexOfCarWashYN)) {
          _item.carWashYN = null;
        } else {
          _item.carWashYN = _cursor.getString(_cursorIndexOfCarWashYN);
        }
        if (_cursor.isNull(_cursorIndexOfCvsYN)) {
          _item.cvsYN = null;
        } else {
          _item.cvsYN = _cursor.getString(_cursorIndexOfCvsYN);
        }
        if (_cursor.isNull(_cursorIndexOfMaintYN)) {
          _item.maintYN = null;
        } else {
          _item.maintYN = _cursor.getString(_cursorIndexOfMaintYN);
        }
        if (_cursor.isNull(_cursorIndexOfOilPrices)) {
          _item.oilPrices = null;
        } else {
          _item.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
        }
        if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
          _item.prevPrices = null;
        } else {
          _item.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
        }
        _result.add(_item);
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public int countFavoriteNumber(final int category) {
    final String _sql = "SELECT COUNT(_id) FROM FavProviderEntity WHERE category = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, category);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _result;
      if (_cursor.moveToFirst()) {
        _result = _cursor.getInt(0);
      } else {
        _result = 0;
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public LiveData<FavProviderDao.FirstSetFavorite> getFirstFav(final int category) {
    final String _sql = "SELECT OS_NM, category, UNI_ID, OIL_PRICES, PREV_PRICES FROM FavProviderEntity WHERE category = ? AND placeholder = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, category);
    return __db.getInvalidationTracker().createLiveData(new String[] {"FavProviderEntity"}, false, new Callable<FavProviderDao.FirstSetFavorite>() {
      @Override
      @Nullable
      public FavProviderDao.FirstSetFavorite call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfFavoriteName = 0;
          final int _cursorIndexOfCategory = 1;
          final int _cursorIndexOfProviderId = 2;
          final int _cursorIndexOfOilPrices = 3;
          final int _cursorIndexOfPrevPrices = 4;
          final FavProviderDao.FirstSetFavorite _result;
          if (_cursor.moveToFirst()) {
            _result = new FavProviderDao.FirstSetFavorite();
            if (_cursor.isNull(_cursorIndexOfFavoriteName)) {
              _result.favoriteName = null;
            } else {
              _result.favoriteName = _cursor.getString(_cursorIndexOfFavoriteName);
            }
            _result.category = _cursor.getInt(_cursorIndexOfCategory);
            if (_cursor.isNull(_cursorIndexOfProviderId)) {
              _result.providerId = null;
            } else {
              _result.providerId = _cursor.getString(_cursorIndexOfProviderId);
            }
            if (_cursor.isNull(_cursorIndexOfOilPrices)) {
              _result.oilPrices = null;
            } else {
              _result.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
            }
            if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
              _result.prevPrices = null;
            } else {
              _result.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
            }
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public LiveData<List<FavProviderEntity>> queryFavProviders(final int category) {
    final String _sql = "SELECT * FROM FavProviderEntity WHERE category = ? ORDER BY placeholder ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, category);
    return __db.getInvalidationTracker().createLiveData(new String[] {"FavProviderEntity"}, false, new Callable<List<FavProviderEntity>>() {
      @Override
      @Nullable
      public List<FavProviderEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "_id");
          final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "UNI_ID");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPlaceHolder = CursorUtil.getColumnIndexOrThrow(_cursor, "placeholder");
          final int _cursorIndexOfStationName = CursorUtil.getColumnIndexOrThrow(_cursor, "OS_NM");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "POLL_DIV_CD");
          final int _cursorIndexOfAddrsOld = CursorUtil.getColumnIndexOrThrow(_cursor, "VAN_ADR");
          final int _cursorIndexOfAddrsNew = CursorUtil.getColumnIndexOrThrow(_cursor, "NEW_ADR");
          final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_latitude");
          final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_longitude");
          final int _cursorIndexOfCarWashYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CAR_WASH_YN");
          final int _cursorIndexOfCvsYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CVS_YN");
          final int _cursorIndexOfMaintYN = CursorUtil.getColumnIndexOrThrow(_cursor, "MAINT_YN");
          final int _cursorIndexOfOilPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "OIL_PRICES");
          final int _cursorIndexOfPrevPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "PREV_PRICES");
          final List<FavProviderEntity> _result = new ArrayList<FavProviderEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FavProviderEntity _item;
            _item = new FavProviderEntity();
            _item._id = _cursor.getInt(_cursorIndexOfId);
            if (_cursor.isNull(_cursorIndexOfStationId)) {
              _item.stationId = null;
            } else {
              _item.stationId = _cursor.getString(_cursorIndexOfStationId);
            }
            _item.category = _cursor.getInt(_cursorIndexOfCategory);
            _item.placeHolder = _cursor.getInt(_cursorIndexOfPlaceHolder);
            if (_cursor.isNull(_cursorIndexOfStationName)) {
              _item.stationName = null;
            } else {
              _item.stationName = _cursor.getString(_cursorIndexOfStationName);
            }
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _item.company = null;
            } else {
              _item.company = _cursor.getString(_cursorIndexOfCompany);
            }
            if (_cursor.isNull(_cursorIndexOfAddrsOld)) {
              _item.addrsOld = null;
            } else {
              _item.addrsOld = _cursor.getString(_cursorIndexOfAddrsOld);
            }
            if (_cursor.isNull(_cursorIndexOfAddrsNew)) {
              _item.addrsNew = null;
            } else {
              _item.addrsNew = _cursor.getString(_cursorIndexOfAddrsNew);
            }
            _item.latitude = _cursor.getDouble(_cursorIndexOfLatitude);
            _item.longitude = _cursor.getDouble(_cursorIndexOfLongitude);
            if (_cursor.isNull(_cursorIndexOfCarWashYN)) {
              _item.carWashYN = null;
            } else {
              _item.carWashYN = _cursor.getString(_cursorIndexOfCarWashYN);
            }
            if (_cursor.isNull(_cursorIndexOfCvsYN)) {
              _item.cvsYN = null;
            } else {
              _item.cvsYN = _cursor.getString(_cursorIndexOfCvsYN);
            }
            if (_cursor.isNull(_cursorIndexOfMaintYN)) {
              _item.maintYN = null;
            } else {
              _item.maintYN = _cursor.getString(_cursorIndexOfMaintYN);
            }
            if (_cursor.isNull(_cursorIndexOfOilPrices)) {
              _item.oilPrices = null;
            } else {
              _item.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
            }
            if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
              _item.prevPrices = null;
            } else {
              _item.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
            }
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public LiveData<List<FavProviderDao.FirstSetFavorite>> queryFirstFav() {
    final String _sql = "SELECT OS_NM, category, UNI_ID, OIL_PRICES, PREV_PRICES FROM FavProviderEntity WHERE placeholder = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return __db.getInvalidationTracker().createLiveData(new String[] {"FavProviderEntity"}, false, new Callable<List<FavProviderDao.FirstSetFavorite>>() {
      @Override
      @Nullable
      public List<FavProviderDao.FirstSetFavorite> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfFavoriteName = 0;
          final int _cursorIndexOfCategory = 1;
          final int _cursorIndexOfProviderId = 2;
          final int _cursorIndexOfOilPrices = 3;
          final int _cursorIndexOfPrevPrices = 4;
          final List<FavProviderDao.FirstSetFavorite> _result = new ArrayList<FavProviderDao.FirstSetFavorite>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FavProviderDao.FirstSetFavorite _item;
            _item = new FavProviderDao.FirstSetFavorite();
            if (_cursor.isNull(_cursorIndexOfFavoriteName)) {
              _item.favoriteName = null;
            } else {
              _item.favoriteName = _cursor.getString(_cursorIndexOfFavoriteName);
            }
            _item.category = _cursor.getInt(_cursorIndexOfCategory);
            if (_cursor.isNull(_cursorIndexOfProviderId)) {
              _item.providerId = null;
            } else {
              _item.providerId = _cursor.getString(_cursorIndexOfProviderId);
            }
            if (_cursor.isNull(_cursorIndexOfOilPrices)) {
              _item.oilPrices = null;
            } else {
              _item.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
            }
            if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
              _item.prevPrices = null;
            } else {
              _item.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
            }
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public FavProviderEntity findFavoriteProvider(final String stnName, final String stnId) {
    final String _sql = "SELECT * FROM FavProviderEntity WHERE OS_NM = ? OR UNI_ID = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    if (stnName == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, stnName);
    }
    _argIndex = 2;
    if (stnId == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, stnId);
    }
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "_id");
      final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "UNI_ID");
      final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
      final int _cursorIndexOfPlaceHolder = CursorUtil.getColumnIndexOrThrow(_cursor, "placeholder");
      final int _cursorIndexOfStationName = CursorUtil.getColumnIndexOrThrow(_cursor, "OS_NM");
      final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "POLL_DIV_CD");
      final int _cursorIndexOfAddrsOld = CursorUtil.getColumnIndexOrThrow(_cursor, "VAN_ADR");
      final int _cursorIndexOfAddrsNew = CursorUtil.getColumnIndexOrThrow(_cursor, "NEW_ADR");
      final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_latitude");
      final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_longitude");
      final int _cursorIndexOfCarWashYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CAR_WASH_YN");
      final int _cursorIndexOfCvsYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CVS_YN");
      final int _cursorIndexOfMaintYN = CursorUtil.getColumnIndexOrThrow(_cursor, "MAINT_YN");
      final int _cursorIndexOfOilPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "OIL_PRICES");
      final int _cursorIndexOfPrevPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "PREV_PRICES");
      final FavProviderEntity _result;
      if (_cursor.moveToFirst()) {
        _result = new FavProviderEntity();
        _result._id = _cursor.getInt(_cursorIndexOfId);
        if (_cursor.isNull(_cursorIndexOfStationId)) {
          _result.stationId = null;
        } else {
          _result.stationId = _cursor.getString(_cursorIndexOfStationId);
        }
        _result.category = _cursor.getInt(_cursorIndexOfCategory);
        _result.placeHolder = _cursor.getInt(_cursorIndexOfPlaceHolder);
        if (_cursor.isNull(_cursorIndexOfStationName)) {
          _result.stationName = null;
        } else {
          _result.stationName = _cursor.getString(_cursorIndexOfStationName);
        }
        if (_cursor.isNull(_cursorIndexOfCompany)) {
          _result.company = null;
        } else {
          _result.company = _cursor.getString(_cursorIndexOfCompany);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsOld)) {
          _result.addrsOld = null;
        } else {
          _result.addrsOld = _cursor.getString(_cursorIndexOfAddrsOld);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsNew)) {
          _result.addrsNew = null;
        } else {
          _result.addrsNew = _cursor.getString(_cursorIndexOfAddrsNew);
        }
        _result.latitude = _cursor.getDouble(_cursorIndexOfLatitude);
        _result.longitude = _cursor.getDouble(_cursorIndexOfLongitude);
        if (_cursor.isNull(_cursorIndexOfCarWashYN)) {
          _result.carWashYN = null;
        } else {
          _result.carWashYN = _cursor.getString(_cursorIndexOfCarWashYN);
        }
        if (_cursor.isNull(_cursorIndexOfCvsYN)) {
          _result.cvsYN = null;
        } else {
          _result.cvsYN = _cursor.getString(_cursorIndexOfCvsYN);
        }
        if (_cursor.isNull(_cursorIndexOfMaintYN)) {
          _result.maintYN = null;
        } else {
          _result.maintYN = _cursor.getString(_cursorIndexOfMaintYN);
        }
        if (_cursor.isNull(_cursorIndexOfOilPrices)) {
          _result.oilPrices = null;
        } else {
          _result.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
        }
        if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
          _result.prevPrices = null;
        } else {
          _result.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
        }
      } else {
        _result = null;
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public LiveData<String> findFavStation(final String stnName, final String stnId,
      final int category) {
    final String _sql = "SELECT OS_NM FROM FavProviderEntity WHERE OS_NM = ? AND UNI_ID = ? AND category = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    if (stnName == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, stnName);
    }
    _argIndex = 2;
    if (stnId == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, stnId);
    }
    _argIndex = 3;
    _statement.bindLong(_argIndex, category);
    return __db.getInvalidationTracker().createLiveData(new String[] {"FavProviderEntity"}, false, new Callable<String>() {
      @Override
      @Nullable
      public String call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final String _result;
          if (_cursor.moveToFirst()) {
            if (_cursor.isNull(0)) {
              _result = null;
            } else {
              _result = _cursor.getString(0);
            }
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public FavProviderEntity queryGeofenceProvider(final String stnId) {
    final String _sql = "SELECT * FROM FavProviderEntity WHERE UNI_ID = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (stnId == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, stnId);
    }
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "_id");
      final int _cursorIndexOfStationId = CursorUtil.getColumnIndexOrThrow(_cursor, "UNI_ID");
      final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
      final int _cursorIndexOfPlaceHolder = CursorUtil.getColumnIndexOrThrow(_cursor, "placeholder");
      final int _cursorIndexOfStationName = CursorUtil.getColumnIndexOrThrow(_cursor, "OS_NM");
      final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "POLL_DIV_CD");
      final int _cursorIndexOfAddrsOld = CursorUtil.getColumnIndexOrThrow(_cursor, "VAN_ADR");
      final int _cursorIndexOfAddrsNew = CursorUtil.getColumnIndexOrThrow(_cursor, "NEW_ADR");
      final int _cursorIndexOfLatitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_latitude");
      final int _cursorIndexOfLongitude = CursorUtil.getColumnIndexOrThrow(_cursor, "geo_longitude");
      final int _cursorIndexOfCarWashYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CAR_WASH_YN");
      final int _cursorIndexOfCvsYN = CursorUtil.getColumnIndexOrThrow(_cursor, "CVS_YN");
      final int _cursorIndexOfMaintYN = CursorUtil.getColumnIndexOrThrow(_cursor, "MAINT_YN");
      final int _cursorIndexOfOilPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "OIL_PRICES");
      final int _cursorIndexOfPrevPrices = CursorUtil.getColumnIndexOrThrow(_cursor, "PREV_PRICES");
      final FavProviderEntity _result;
      if (_cursor.moveToFirst()) {
        _result = new FavProviderEntity();
        _result._id = _cursor.getInt(_cursorIndexOfId);
        if (_cursor.isNull(_cursorIndexOfStationId)) {
          _result.stationId = null;
        } else {
          _result.stationId = _cursor.getString(_cursorIndexOfStationId);
        }
        _result.category = _cursor.getInt(_cursorIndexOfCategory);
        _result.placeHolder = _cursor.getInt(_cursorIndexOfPlaceHolder);
        if (_cursor.isNull(_cursorIndexOfStationName)) {
          _result.stationName = null;
        } else {
          _result.stationName = _cursor.getString(_cursorIndexOfStationName);
        }
        if (_cursor.isNull(_cursorIndexOfCompany)) {
          _result.company = null;
        } else {
          _result.company = _cursor.getString(_cursorIndexOfCompany);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsOld)) {
          _result.addrsOld = null;
        } else {
          _result.addrsOld = _cursor.getString(_cursorIndexOfAddrsOld);
        }
        if (_cursor.isNull(_cursorIndexOfAddrsNew)) {
          _result.addrsNew = null;
        } else {
          _result.addrsNew = _cursor.getString(_cursorIndexOfAddrsNew);
        }
        _result.latitude = _cursor.getDouble(_cursorIndexOfLatitude);
        _result.longitude = _cursor.getDouble(_cursorIndexOfLongitude);
        if (_cursor.isNull(_cursorIndexOfCarWashYN)) {
          _result.carWashYN = null;
        } else {
          _result.carWashYN = _cursor.getString(_cursorIndexOfCarWashYN);
        }
        if (_cursor.isNull(_cursorIndexOfCvsYN)) {
          _result.cvsYN = null;
        } else {
          _result.cvsYN = _cursor.getString(_cursorIndexOfCvsYN);
        }
        if (_cursor.isNull(_cursorIndexOfMaintYN)) {
          _result.maintYN = null;
        } else {
          _result.maintYN = _cursor.getString(_cursorIndexOfMaintYN);
        }
        if (_cursor.isNull(_cursorIndexOfOilPrices)) {
          _result.oilPrices = null;
        } else {
          _result.oilPrices = _cursor.getString(_cursorIndexOfOilPrices);
        }
        if (_cursor.isNull(_cursorIndexOfPrevPrices)) {
          _result.prevPrices = null;
        } else {
          _result.prevPrices = _cursor.getString(_cursorIndexOfPrevPrices);
        }
      } else {
        _result = null;
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
