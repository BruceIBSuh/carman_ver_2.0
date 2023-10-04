package com.silverback.carman.database;

import android.database.Cursor;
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

@SuppressWarnings({"unchecked", "deprecation"})
public final class ServiceManagerDao_Impl extends ServiceManagerDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ExpenseBaseEntity> __insertionAdapterOfExpenseBaseEntity;

  private final EntityInsertionAdapter<ServiceManagerEntity> __insertionAdapterOfServiceManagerEntity;

  private final EntityInsertionAdapter<ServicedItemEntity> __insertionAdapterOfServicedItemEntity;

  public ServiceManagerDao_Impl(RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfExpenseBaseEntity = new EntityInsertionAdapter<ExpenseBaseEntity>(__db) {
      @Override
      public String createQuery() {
        return "INSERT OR REPLACE INTO `ExpenseBaseEntity` (`rowid`,`autoId`,`date_time`,`mileage`,`category`,`total_expense`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      public void bind(SupportSQLiteStatement stmt, ExpenseBaseEntity value) {
        stmt.bindLong(1, value.rowId);
        stmt.bindLong(2, value.autoId);
        stmt.bindLong(3, value.dateTime);
        stmt.bindLong(4, value.mileage);
        stmt.bindLong(5, value.category);
        stmt.bindLong(6, value.totalExpense);
      }
    };
    this.__insertionAdapterOfServiceManagerEntity = new EntityInsertionAdapter<ServiceManagerEntity>(__db) {
      @Override
      public String createQuery() {
        return "INSERT OR REPLACE INTO `ServiceManagerEntity` (`service_id`,`base_id`,`service_center`,`service_addrs`) VALUES (nullif(?, 0),?,?,?)";
      }

      @Override
      public void bind(SupportSQLiteStatement stmt, ServiceManagerEntity value) {
        stmt.bindLong(1, value.serviceId);
        stmt.bindLong(2, value.baseId);
        if (value.serviceCenter == null) {
          stmt.bindNull(3);
        } else {
          stmt.bindString(3, value.serviceCenter);
        }
        if (value.serviceAddrs == null) {
          stmt.bindNull(4);
        } else {
          stmt.bindString(4, value.serviceAddrs);
        }
      }
    };
    this.__insertionAdapterOfServicedItemEntity = new EntityInsertionAdapter<ServicedItemEntity>(__db) {
      @Override
      public String createQuery() {
        return "INSERT OR REPLACE INTO `ServicedItemEntity` (`item_id`,`svc_id`,`item_name`,`item_price`,`item_memo`) VALUES (nullif(?, 0),?,?,?,?)";
      }

      @Override
      public void bind(SupportSQLiteStatement stmt, ServicedItemEntity value) {
        stmt.bindLong(1, value.itemId);
        stmt.bindLong(2, value.svcId);
        if (value.itemName == null) {
          stmt.bindNull(3);
        } else {
          stmt.bindString(3, value.itemName);
        }
        stmt.bindLong(4, value.itemPrice);
        if (value.itemMemo == null) {
          stmt.bindNull(5);
        } else {
          stmt.bindString(5, value.itemMemo);
        }
      }
    };
  }

  @Override
  long insertParent(final ExpenseBaseEntity basicEntity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      long _result = __insertionAdapterOfExpenseBaseEntity.insertAndReturnId(basicEntity);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  long insertService(final ServiceManagerEntity svcEntity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      long _result = __insertionAdapterOfServiceManagerEntity.insertAndReturnId(svcEntity);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  void insertServicedItem(final ServicedItemEntity itemEntity) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfServicedItemEntity.insert(itemEntity);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public long insertAll(final ExpenseBaseEntity baseEntity, final ServiceManagerEntity svcEntity,
      final List<ServicedItemEntity> itemEntityList) {
    __db.beginTransaction();
    try {
      long _result = ServiceManagerDao_Impl.super.insertAll(baseEntity, svcEntity, itemEntityList);
      __db.setTransactionSuccessful();
      return _result;
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public LiveData<List<ServiceManagerDao.RecentServiceData>> loadRecentServiceData(
      final int autoId) {
    final String _sql = "SELECT date_time, mileage, total_expense, service_center, service_addrs FROM ServiceManagerEntity INNER JOIN ExpenseBaseEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid WHERE ExpenseBaseEntity.autoId=? ORDER BY date_time DESC LIMIT 5";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    return __db.getInvalidationTracker().createLiveData(new String[]{"ServiceManagerEntity","ExpenseBaseEntity"}, false, new Callable<List<ServiceManagerDao.RecentServiceData>>() {
      @Override
      public List<ServiceManagerDao.RecentServiceData> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDateTime = 0;
          final int _cursorIndexOfMileage = 1;
          final int _cursorIndexOfTotalExpense = 2;
          final int _cursorIndexOfSvcName = 3;
          final int _cursorIndexOfSvcAddrs = 4;
          final List<ServiceManagerDao.RecentServiceData> _result = new ArrayList<ServiceManagerDao.RecentServiceData>(_cursor.getCount());
          while(_cursor.moveToNext()) {
            final ServiceManagerDao.RecentServiceData _item;
            _item = new ServiceManagerDao.RecentServiceData();
            _item.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _item.mileage = _cursor.getInt(_cursorIndexOfMileage);
            _item.totalExpense = _cursor.getInt(_cursorIndexOfTotalExpense);
            if (_cursor.isNull(_cursorIndexOfSvcName)) {
              _item.svcName = null;
            } else {
              _item.svcName = _cursor.getString(_cursorIndexOfSvcName);
            }
            if (_cursor.isNull(_cursorIndexOfSvcAddrs)) {
              _item.svcAddrs = null;
            } else {
              _item.svcAddrs = _cursor.getString(_cursorIndexOfSvcAddrs);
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
  public LiveData<ServiceManagerDao.LatestServiceData> loadServiceData(final int autoId,
      final String itemName) {
    final String _sql = "SELECT date_time, mileage FROM ServicedItemEntity INNER JOIN ServiceManagerEntity ON ServiceManagerEntity.service_id = ServicedItemEntity.svc_id INNER JOIN ExpenseBaseEntity ON ExpenseBaseEntity.rowid = ServiceManagerEntity.base_id WHERE ExpenseBaseEntity.autoId=? AND item_name = ? ORDER BY date_time DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, autoId);
    _argIndex = 2;
    if (itemName == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, itemName);
    }
    return __db.getInvalidationTracker().createLiveData(new String[]{"ServicedItemEntity","ServiceManagerEntity","ExpenseBaseEntity"}, false, new Callable<ServiceManagerDao.LatestServiceData>() {
      @Override
      public ServiceManagerDao.LatestServiceData call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDateTime = 0;
          final int _cursorIndexOfMileage = 1;
          final ServiceManagerDao.LatestServiceData _result;
          if(_cursor.moveToFirst()) {
            _result = new ServiceManagerDao.LatestServiceData();
            _result.dateTime = _cursor.getLong(_cursorIndexOfDateTime);
            _result.mileage = _cursor.getInt(_cursorIndexOfMileage);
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
  public long getServicedItemId(final long rowId) {
    final String _sql = "SELECT service_id FROM ServiceManagerEntity WHERE base_id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, rowId);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final long _result;
      if(_cursor.moveToFirst()) {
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

  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
