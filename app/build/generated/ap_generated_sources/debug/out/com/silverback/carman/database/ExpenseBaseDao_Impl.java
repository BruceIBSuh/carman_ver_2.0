package com.silverback.carman.database;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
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
public final class ExpenseBaseDao_Impl extends ExpenseBaseDao {
  private final RoomDatabase __db;

  private final SharedSQLiteStatement __preparedStmtOfDeleteExpenseBase;

  private final SharedSQLiteStatement __preparedStmtOfDeleteGasExpense;

  private final SharedSQLiteStatement __preparedStmtOfDeleteSvcExpense;

  private final SharedSQLiteStatement __preparedStmtOfDeleteSvcItems;

  private final SharedSQLiteStatement __preparedStmtOfUpdateExpenseBase;

  private final SharedSQLiteStatement __preparedStmtOfUpdateGas;

  private final SharedSQLiteStatement __preparedStmtOfUpdateService;

  public ExpenseBaseDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__preparedStmtOfDeleteExpenseBase = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ExpenseBaseEntity WHERE rowid = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteGasExpense = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM GasManagerEntity WHERE base_id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteSvcExpense = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ServiceManagerEntity WHERE base_id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteSvcItems = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ServicedItemEntity WHERE svc_id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateExpenseBase = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ExpenseBaseEntity SET total_expense = ?, date_time = ?, mileage = ? WHERE rowid = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateGas = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE GasManagerEntity SET stn_name = ?, gas_payment = ?, wash_payment = ?, extra_payment = ?, extra_detail = ? WHERE base_id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateService = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ServiceManagerEntity SET service_center = ? WHERE base_id = ?";
        return _query;
      }
    };
  }

  @Override
  public void deleteExpenseStmts(final int category, final long baseId) {
    __db.beginTransaction();
    try {
      ExpenseBaseDao_Impl.super.deleteExpenseStmts(category, baseId);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  void deleteExpenseBase(final long baseId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteExpenseBase.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteExpenseBase.release(_stmt);
    }
  }

  @Override
  void deleteGasExpense(final long baseId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteGasExpense.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteGasExpense.release(_stmt);
    }
  }

  @Override
  void deleteSvcExpense(final long baseId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteSvcExpense.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteSvcExpense.release(_stmt);
    }
  }

  @Override
  public void deleteSvcItems(final long serviceId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteSvcItems.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, serviceId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteSvcItems.release(_stmt);
    }
  }

  @Override
  public void updateExpenseBase(final long baseId, final int totalExpense, final long dateTime,
      final int mileage) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateExpenseBase.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, totalExpense);
    _argIndex = 2;
    _stmt.bindLong(_argIndex, dateTime);
    _argIndex = 3;
    _stmt.bindLong(_argIndex, mileage);
    _argIndex = 4;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateExpenseBase.release(_stmt);
    }
  }

  @Override
  public void updateGas(final long baseId, final String stnName, final int gas, final int wash,
      final int extra, final String memo) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateGas.acquire();
    int _argIndex = 1;
    if (stnName == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, stnName);
    }
    _argIndex = 2;
    _stmt.bindLong(_argIndex, gas);
    _argIndex = 3;
    _stmt.bindLong(_argIndex, wash);
    _argIndex = 4;
    _stmt.bindLong(_argIndex, extra);
    _argIndex = 5;
    if (memo == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, memo);
    }
    _argIndex = 6;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateGas.release(_stmt);
    }
  }

  @Override
  public void updateService(final long baseId, final String serviceCenter) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateService.acquire();
    int _argIndex = 1;
    if (serviceCenter == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, serviceCenter);
    }
    _argIndex = 2;
    _stmt.bindLong(_argIndex, baseId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUpdateService.release(_stmt);
    }
  }

  @Override
  public LiveData<List<ExpenseBaseDao.ExpenseByMonth>> loadMonthlyExpense(final int autoId,
      final int category1, final int category2, final long start, final long end) {
    final String _sql = "SELECT date_time, total_expense FROM ExpenseBaseEntity WHERE autoId = ? AND (category = ? OR category = ?) AND date_time BETWEEN ? AND ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 5);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, category1);
    _argIndex = 3;
    _statement.bindLong(_argIndex, category2);
    _argIndex = 4;
    _statement.bindLong(_argIndex, start);
    _argIndex = 5;
    _statement.bindLong(_argIndex, end);
    return __db.getInvalidationTracker().createLiveData(new String[] {"ExpenseBaseEntity"}, false, new Callable<List<ExpenseBaseDao.ExpenseByMonth>>() {
      @Override
      @Nullable
      public List<ExpenseBaseDao.ExpenseByMonth> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDateTime = 0;
          final int _cursorIndexOfTotalExpense = 1;
          final List<ExpenseBaseDao.ExpenseByMonth> _result = new ArrayList<ExpenseBaseDao.ExpenseByMonth>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ExpenseBaseDao.ExpenseByMonth _item;
            _item = new ExpenseBaseDao.ExpenseByMonth();
            _item.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _item.totalExpense = _cursor.getInt(_cursorIndexOfTotalExpense);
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
  public LiveData<List<ExpenseBaseDao.ExpenseStatement>> loadExpenseByCategory(final int autoId,
      final int category1, final int category2) {
    final String _sql = "SELECT rowid, category, date_time, mileage, total_expense, stn_name, service_center FROM ExpenseBaseEntity LEFT JOIN GasManagerEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid LEFT JOIN ServiceManagerEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid WHERE autoId = ? AND (category = ? OR category = ?) ORDER BY date_time DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, category1);
    _argIndex = 3;
    _statement.bindLong(_argIndex, category2);
    return __db.getInvalidationTracker().createLiveData(new String[] {"ExpenseBaseEntity",
        "GasManagerEntity",
        "ServiceManagerEntity"}, false, new Callable<List<ExpenseBaseDao.ExpenseStatement>>() {
      @Override
      @Nullable
      public List<ExpenseBaseDao.ExpenseStatement> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfRowId = 0;
          final int _cursorIndexOfCategory = 1;
          final int _cursorIndexOfDateTime = 2;
          final int _cursorIndexOfMileage = 3;
          final int _cursorIndexOfTotalExpense = 4;
          final int _cursorIndexOfStnName = 5;
          final int _cursorIndexOfServiceCenter = 6;
          final List<ExpenseBaseDao.ExpenseStatement> _result = new ArrayList<ExpenseBaseDao.ExpenseStatement>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ExpenseBaseDao.ExpenseStatement _item;
            _item = new ExpenseBaseDao.ExpenseStatement();
            _item.rowId = _cursor.getLong(_cursorIndexOfRowId);
            _item.category = _cursor.getInt(_cursorIndexOfCategory);
            _item.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _item.mileage = _cursor.getInt(_cursorIndexOfMileage);
            _item.totalExpense = _cursor.getInt(_cursorIndexOfTotalExpense);
            if (_cursor.isNull(_cursorIndexOfStnName)) {
              _item.stnName = null;
            } else {
              _item.stnName = _cursor.getString(_cursorIndexOfStnName);
            }
            if (_cursor.isNull(_cursorIndexOfServiceCenter)) {
              _item.serviceCenter = null;
            } else {
              _item.serviceCenter = _cursor.getString(_cursorIndexOfServiceCenter);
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
  public LiveData<List<ExpenseBaseDao.ExpenseByMonth>> loadTotalExpenseByMonth(final int autoId,
      final long start, final long end) {
    final String _sql = "SELECT date_time, total_expense FROM ExpenseBaseEntity WHERE autoId=? AND date_time BETWEEN ? AND ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, start);
    _argIndex = 3;
    _statement.bindLong(_argIndex, end);
    return __db.getInvalidationTracker().createLiveData(new String[] {"ExpenseBaseEntity"}, false, new Callable<List<ExpenseBaseDao.ExpenseByMonth>>() {
      @Override
      @Nullable
      public List<ExpenseBaseDao.ExpenseByMonth> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDateTime = 0;
          final int _cursorIndexOfTotalExpense = 1;
          final List<ExpenseBaseDao.ExpenseByMonth> _result = new ArrayList<ExpenseBaseDao.ExpenseByMonth>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ExpenseBaseDao.ExpenseByMonth _item;
            _item = new ExpenseBaseDao.ExpenseByMonth();
            _item.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _item.totalExpense = _cursor.getInt(_cursorIndexOfTotalExpense);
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
  public LiveData<List<ExpenseBaseDao.ExpenseConfig>> queryExpenseConfig(final int autoId,
      final long start, final long end) {
    final String _sql = "SELECT category, total_expense FROM ExpenseBaseEntity WHERE autoId = ? AND date_time BETWEEN ? AND ? ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, start);
    _argIndex = 3;
    _statement.bindLong(_argIndex, end);
    return __db.getInvalidationTracker().createLiveData(new String[] {"ExpenseBaseEntity"}, false, new Callable<List<ExpenseBaseDao.ExpenseConfig>>() {
      @Override
      @Nullable
      public List<ExpenseBaseDao.ExpenseConfig> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfCategory = 0;
          final int _cursorIndexOfTotalExpense = 1;
          final List<ExpenseBaseDao.ExpenseConfig> _result = new ArrayList<ExpenseBaseDao.ExpenseConfig>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ExpenseBaseDao.ExpenseConfig _item;
            _item = new ExpenseBaseDao.ExpenseConfig();
            _item.category = _cursor.getInt(_cursorIndexOfCategory);
            _item.totalExpense = _cursor.getInt(_cursorIndexOfTotalExpense);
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
  public long getServicedItemId(final long baseId) {
    final String _sql = "SELECT service_id FROM ServiceManagerEntity WHERE base_id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, baseId);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final long _result;
      if (_cursor.moveToFirst()) {
        _result = _cursor.getLong(0);
      } else {
        _result = 0L;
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
