package com.silverback.carman.database;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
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
public final class GasManagerDao_Impl extends GasManagerDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<GasManagerEntity> __insertionAdapterOfGasManagerEntity;

  private final EntityInsertionAdapter<ExpenseBaseEntity> __insertionAdapterOfExpenseBaseEntity;

  public GasManagerDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfGasManagerEntity = new EntityInsertionAdapter<GasManagerEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `GasManagerEntity` (`gas_id`,`base_id`,`stn_name`,`stn_addrs`,`stn_id`,`unit_price`,`gas_payment`,`gas_amount`,`wash_payment`,`extra_payment`,`extra_detail`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final GasManagerEntity entity) {
        statement.bindLong(1, entity.gasId);
        statement.bindLong(2, entity.baseId);
        if (entity.stnName == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.stnName);
        }
        if (entity.stnAddrs == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.stnAddrs);
        }
        if (entity.stnId == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.stnId);
        }
        statement.bindLong(6, entity.unitPrice);
        statement.bindLong(7, entity.gasPayment);
        statement.bindLong(8, entity.gasAmount);
        statement.bindLong(9, entity.washPayment);
        statement.bindLong(10, entity.extraPayment);
        if (entity.extraDetail == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.extraDetail);
        }
      }
    };
    this.__insertionAdapterOfExpenseBaseEntity = new EntityInsertionAdapter<ExpenseBaseEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `ExpenseBaseEntity` (`rowid`,`autoId`,`date_time`,`mileage`,`category`,`total_expense`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final ExpenseBaseEntity entity) {
        statement.bindLong(1, entity.rowId);
        statement.bindLong(2, entity.autoId);
        statement.bindLong(3, entity.dateTime);
        statement.bindLong(4, entity.mileage);
        statement.bindLong(5, entity.category);
        statement.bindLong(6, entity.totalExpense);
      }
    };
  }

  @Override
  public void insertGasExpense(final GasManagerEntity gasExpense) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfGasManagerEntity.insert(gasExpense);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public long insertParent(final ExpenseBaseEntity baseEntity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      final long _result = __insertionAdapterOfExpenseBaseEntity.insertAndReturnId(baseEntity);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public long insertGas(final GasManagerEntity gasManagerEntity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      final long _result = __insertionAdapterOfGasManagerEntity.insertAndReturnId(gasManagerEntity);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void insertTotalAndGasExpense(final ExpenseBaseEntity baseEntity,
      final GasManagerEntity gasEntity) {
    __db.beginTransaction();
    try {
      GasManagerDao_Impl.super.insertTotalAndGasExpense(baseEntity, gasEntity);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public long insertBoth(final ExpenseBaseEntity baseEntity, final GasManagerEntity gasEntity) {
    __db.beginTransaction();
    try {
      final long _result;
      _result = GasManagerDao_Impl.super.insertBoth(baseEntity, gasEntity);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public LiveData<List<GasManagerDao.RecentGasData>> loadRecentGasData(final int autoId) {
    final String _sql = "SELECT date_time, mileage, stn_name, gas_payment, gas_amount FROM GasManagerEntity  INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid WHERE ExpenseBaseEntity.autoId=? ORDER BY date_time DESC LIMIT 5";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    return __db.getInvalidationTracker().createLiveData(new String[] {"GasManagerEntity",
        "ExpenseBaseEntity"}, false, new Callable<List<GasManagerDao.RecentGasData>>() {
      @Override
      @Nullable
      public List<GasManagerDao.RecentGasData> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDateTime = 0;
          final int _cursorIndexOfMileage = 1;
          final int _cursorIndexOfStnName = 2;
          final int _cursorIndexOfGasPayment = 3;
          final int _cursorIndexOfGasAmount = 4;
          final List<GasManagerDao.RecentGasData> _result = new ArrayList<GasManagerDao.RecentGasData>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final GasManagerDao.RecentGasData _item;
            _item = new GasManagerDao.RecentGasData();
            _item.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _item.mileage = _cursor.getInt(_cursorIndexOfMileage);
            if (_cursor.isNull(_cursorIndexOfStnName)) {
              _item.stnName = null;
            } else {
              _item.stnName = _cursor.getString(_cursorIndexOfStnName);
            }
            _item.gasPayment = _cursor.getInt(_cursorIndexOfGasPayment);
            _item.gasAmount = _cursor.getInt(_cursorIndexOfGasAmount);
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
  public LiveData<List<GasManagerDao.MiscExpense>> queryMiscExpense(final int autoId,
      final long from, final long to) {
    final String _sql = "SELECT wash_payment, extra_payment FROM ExpenseBaseEntity INNER JOIN GasManagerEntity ON ExpenseBaseEntity.rowid = GasManagerEntity.base_id WHERE autoId = ? AND date_time >= ? AND date_time <= ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, from);
    _argIndex = 3;
    _statement.bindLong(_argIndex, to);
    return __db.getInvalidationTracker().createLiveData(new String[] {"ExpenseBaseEntity",
        "GasManagerEntity"}, false, new Callable<List<GasManagerDao.MiscExpense>>() {
      @Override
      @Nullable
      public List<GasManagerDao.MiscExpense> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfWashPayment = 0;
          final int _cursorIndexOfExtraPayment = 1;
          final List<GasManagerDao.MiscExpense> _result = new ArrayList<GasManagerDao.MiscExpense>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final GasManagerDao.MiscExpense _item;
            _item = new GasManagerDao.MiscExpense();
            _item.washPayment = _cursor.getInt(_cursorIndexOfWashPayment);
            _item.extraPayment = _cursor.getInt(_cursorIndexOfExtraPayment);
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
  public LiveData<GasManagerDao.GasExpense> loadGasExpense(final long rowId) {
    final String _sql = "SELECT gas_payment, wash_payment, extra_payment, extra_detail FROM GasManagerEntity WHERE base_id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, rowId);
    return __db.getInvalidationTracker().createLiveData(new String[] {"GasManagerEntity"}, false, new Callable<GasManagerDao.GasExpense>() {
      @Override
      @Nullable
      public GasManagerDao.GasExpense call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfGasPayment = 0;
          final int _cursorIndexOfWashPayment = 1;
          final int _cursorIndexOfExtraPayment = 2;
          final int _cursorIndexOfExtraDetail = 3;
          final GasManagerDao.GasExpense _result;
          if (_cursor.moveToFirst()) {
            _result = new GasManagerDao.GasExpense();
            _result.gasPayment = _cursor.getInt(_cursorIndexOfGasPayment);
            _result.washPayment = _cursor.getInt(_cursorIndexOfWashPayment);
            _result.extraPayment = _cursor.getInt(_cursorIndexOfExtraPayment);
            if (_cursor.isNull(_cursorIndexOfExtraDetail)) {
              _result.extraDetail = null;
            } else {
              _result.extraDetail = _cursor.getString(_cursorIndexOfExtraDetail);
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
