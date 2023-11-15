package com.silverback.carman.database;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class ServicedItemDao_Impl extends ServicedItemDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ServicedItemEntity> __insertionAdapterOfServicedItemEntity;

  private final SharedSQLiteStatement __preparedStmtOfUppdateServicedItem;

  private final SharedSQLiteStatement __preparedStmtOfDeleteServicedItem;

  public ServicedItemDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfServicedItemEntity = new EntityInsertionAdapter<ServicedItemEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `ServicedItemEntity` (`item_id`,`svc_id`,`item_name`,`item_price`,`item_memo`) VALUES (nullif(?, 0),?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          final ServicedItemEntity entity) {
        statement.bindLong(1, entity.itemId);
        statement.bindLong(2, entity.svcId);
        if (entity.itemName == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.itemName);
        }
        statement.bindLong(4, entity.itemPrice);
        if (entity.itemMemo == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.itemMemo);
        }
      }
    };
    this.__preparedStmtOfUppdateServicedItem = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE ServicedItemEntity SET item_price = ?, item_memo = ? WHERE svc_id = ? AND item_name = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteServicedItem = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM ServicedItemEntity WHERE svc_id = ? AND item_name = ?";
        return _query;
      }
    };
  }

  @Override
  public void insertServicedItems(final List<ServicedItemEntity> items) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfServicedItemEntity.insert(items);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void uppdateServicedItem(final long id, final String itemName, final int itemPrice,
      final String itemMemo) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfUppdateServicedItem.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, itemPrice);
    _argIndex = 2;
    if (itemMemo == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, itemMemo);
    }
    _argIndex = 3;
    _stmt.bindLong(_argIndex, id);
    _argIndex = 4;
    if (itemName == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, itemName);
    }
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfUppdateServicedItem.release(_stmt);
    }
  }

  @Override
  public void deleteServicedItem(final long svcId, final String name) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteServicedItem.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, svcId);
    _argIndex = 2;
    if (name == null) {
      _stmt.bindNull(_argIndex);
    } else {
      _stmt.bindString(_argIndex, name);
    }
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteServicedItem.release(_stmt);
    }
  }

  @Override
  public int queryServicedItemByName(final String name) {
    final String _sql = "SELECT item_id FROM ServicedItemEntity WHERE item_name=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (name == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, name);
    }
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
  public List<ServicedItemDao.ServicedItem> queryServicedItemById(final long id) {
    final String _sql = "SELECT item_name, item_price, item_memo FROM ServicedItemEntity WHERE svc_id=?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfItemName = 0;
      final int _cursorIndexOfItemPrice = 1;
      final int _cursorIndexOfItemMemo = 2;
      final List<ServicedItemDao.ServicedItem> _result = new ArrayList<ServicedItemDao.ServicedItem>(_cursor.getCount());
      while (_cursor.moveToNext()) {
        final ServicedItemDao.ServicedItem _item;
        _item = new ServicedItemDao.ServicedItem();
        if (_cursor.isNull(_cursorIndexOfItemName)) {
          _item.itemName = null;
        } else {
          _item.itemName = _cursor.getString(_cursorIndexOfItemName);
        }
        _item.itemPrice = _cursor.getInt(_cursorIndexOfItemPrice);
        if (_cursor.isNull(_cursorIndexOfItemMemo)) {
          _item.itemMemo = null;
        } else {
          _item.itemMemo = _cursor.getString(_cursorIndexOfItemMemo);
        }
        _result.add(_item);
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
