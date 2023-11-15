package com.silverback.carman.database;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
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
public final class SettingPreferenceDao_Impl extends SettingPreferenceDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SettingPreferenceEntity> __insertionAdapterOfSettingPreferenceEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateAutoName;

  private final SharedSQLiteStatement __preparedStmtOfUpdateAutoInfo;

  private final SharedSQLiteStatement __preparedStmtOfUpdateFuelType;

  private final SharedSQLiteStatement __preparedStmtOfUpdateTotalMileage;

  private final SharedSQLiteStatement __preparedStmtOfUpdateAvgMileage;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAutoPreference;

  public SettingPreferenceDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSettingPreferenceEntity = new EntityInsertionAdapter<SettingPreferenceEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `SettingPreferenceEntity` (`rowid`,`auto_name`,`auto_info`,`fuel_type`,`total_mileage`,`avg_mileage`) VALUES (?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final SettingPreferenceEntity entity) {
        statement.bindLong(1, entity.autoId);
        if (entity.autoName == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.autoName);
        }
        if (entity.autoInfo == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.autoInfo);
        }
        if (entity.fuelType == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.fuelType);
        }
        statement.bindLong(5, entity.totalMileage);
        statement.bindLong(6, entity.avgMileage);
      }
    };
    this.__preparedStmtOfUpdateAutoName = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE SettingPreferenceEntity SET auto_name=? WHERE rowid=?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateAutoInfo = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE SettingPreferenceEntity SET auto_info=? WHERE rowid=?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateFuelType = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE SettingPreferenceEntity SET fuel_type=? WHERE rowid=?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateTotalMileage = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE SettingPreferenceEntity SET total_mileage=? WHERE rowid=?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateAvgMileage = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE SettingPreferenceEntity SET avg_mileage=? WHERE rowid=?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAutoPreference = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM SettingPreferenceEntity WHERE rowid=?";
        return _query;
      }
    };
  }

  @Override
  public void insertAuto(final SettingPreferenceEntity auto) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfSettingPreferenceEntity.insert(auto);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void updateAutoName(final int autoId, final String autoName) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateAutoName.acquire();
    int _argIndex = 1;
    if (autoName == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, autoName);
    }
    _argIndex = 2;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateAutoName.release(_stmt);
    }
  }

  @Override
  public void updateAutoInfo(final int autoId, final String autoInfo) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateAutoInfo.acquire();
    int _argIndex = 1;
    if (autoInfo == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, autoInfo);
    }
    _argIndex = 2;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateAutoInfo.release(_stmt);
    }
  }

  @Override
  public void updateFuelType(final int autoId, final String fuelType) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateFuelType.acquire();
    int _argIndex = 1;
    if (fuelType == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, fuelType);
    }
    _argIndex = 2;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateFuelType.release(_stmt);
    }
  }

  @Override
  public void updateTotalMileage(final int autoId, final int totalMileage) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateTotalMileage.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, totalMileage);
    _argIndex = 2;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateTotalMileage.release(_stmt);
    }
  }

  @Override
  public void updateAvgMileage(final int autoId, final int avgMileage) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateAvgMileage.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, avgMileage);
    _argIndex = 2;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateAvgMileage.release(_stmt);
    }
  }

  @Override
  public void deleteAutoPreference(final int autoId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAutoPreference.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, autoId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteAutoPreference.release(_stmt);
    }
  }

  @Override
  public int getLastRowId() {
    final String _sql = "SELECT rowid FROM SettingPreferenceEntity ORDER BY rowid DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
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
  public LiveData<List<SettingPreferenceDao.AutoNameId>> loadAutoNameId() {
    final String _sql = "SELECT rowid, auto_name FROM SettingPreferenceEntity ORDER BY rowid ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return __db.getInvalidationTracker().createLiveData(new String[] {"SettingPreferenceEntity"}, false, new Callable<List<SettingPreferenceDao.AutoNameId>>() {
      @Override
      @Nullable
      public List<SettingPreferenceDao.AutoNameId> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfRowid = 0;
          final int _cursorIndexOfAutoName = 1;
          final List<SettingPreferenceDao.AutoNameId> _result = new ArrayList<SettingPreferenceDao.AutoNameId>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SettingPreferenceDao.AutoNameId _item;
            _item = new SettingPreferenceDao.AutoNameId();
            _item.rowid = _cursor.getInt(_cursorIndexOfRowid);
            if (_cursor.isNull(_cursorIndexOfAutoName)) {
              _item.autoName = null;
            } else {
              _item.autoName = _cursor.getString(_cursorIndexOfAutoName);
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
  public LiveData<SettingPreferenceDao.SettingPreference> loadAutoPreference(final int autoId) {
    final String _sql = "SELECT auto_name, auto_info, fuel_type, total_mileage, avg_mileage FROM SettingPreferenceEntity WHERE rowid=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    return __db.getInvalidationTracker().createLiveData(new String[] {"SettingPreferenceEntity"}, false, new Callable<SettingPreferenceDao.SettingPreference>() {
      @Override
      @Nullable
      public SettingPreferenceDao.SettingPreference call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfAutoName = 0;
          final int _cursorIndexOfAutoInfo = 1;
          final int _cursorIndexOfFuelType = 2;
          final int _cursorIndexOfTotalMileage = 3;
          final int _cursorIndexOfAvgMileage = 4;
          final SettingPreferenceDao.SettingPreference _result;
          if (_cursor.moveToFirst()) {
            _result = new SettingPreferenceDao.SettingPreference();
            if (_cursor.isNull(_cursorIndexOfAutoName)) {
              _result.autoName = null;
            } else {
              _result.autoName = _cursor.getString(_cursorIndexOfAutoName);
            }
            if (_cursor.isNull(_cursorIndexOfAutoInfo)) {
              _result.autoInfo = null;
            } else {
              _result.autoInfo = _cursor.getString(_cursorIndexOfAutoInfo);
            }
            if (_cursor.isNull(_cursorIndexOfFuelType)) {
              _result.fuelType = null;
            } else {
              _result.fuelType = _cursor.getString(_cursorIndexOfFuelType);
            }
            _result.totalMileage = _cursor.getInt(_cursorIndexOfTotalMileage);
            _result.avgMileage = _cursor.getInt(_cursorIndexOfAvgMileage);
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
  public String getAutoName(final int autoId) {
    final String _sql = "SELECT auto_name FROM SettingPreferenceEntity WHERE rowid=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    __db.assertNotSuspendingTransaction();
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
      _statement.release();
    }
  }

  @Override
  public String getFuelType(final int autoId) {
    final String _sql = "SELECT fuel_type FROM SettingPreferenceEntity WHERE rowid=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    __db.assertNotSuspendingTransaction();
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
      _statement.release();
    }
  }

  @Override
  public int getTotalMileage(final int autoId) {
    final String _sql = "SELECT total_mileage FROM SettingPreferenceEntity WHERE rowid=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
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
  public LiveData<String> loadAutoInfo(final int autoId) {
    final String _sql = "SELECT auto_info FROM SettingPreferenceEntity WHERE rowid=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    return __db.getInvalidationTracker().createLiveData(new String[] {"SettingPreferenceEntity"}, false, new Callable<String>() {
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
