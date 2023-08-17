package com.silverback.carman.database;

import androidx.annotation.Keep;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Ignore;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.RoomWarnings;
import androidx.room.Transaction;

import com.silverback.carman.utils.Constants;

import java.util.List;

@Dao
public abstract class ServiceManagerDao {

    @Query("SELECT date_time, mileage, total_expense, service_center, service_addrs " +
            "FROM ServiceManagerEntity " +
            "INNER JOIN ExpenseBaseEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE ExpenseBaseEntity.autoId=:autoId ORDER BY date_time DESC " +
            "LIMIT " + Constants.NUM_RECENT_EXPENSES)

    @SuppressWarnings(RoomWarnings.CURSOR_MISMATCH)
    public abstract LiveData<List<RecentServiceData>> loadRecentServiceData(int autoId);

    @Query("SELECT /*item_name,*/ date_time, mileage FROM ServicedItemEntity " +
            "INNER JOIN ServiceManagerEntity ON ServiceManagerEntity.service_id = ServicedItemEntity.svc_id " +
            "INNER JOIN ExpenseBaseEntity ON ExpenseBaseEntity.rowid = ServiceManagerEntity.base_id " +
            "WHERE ExpenseBaseEntity.autoId=:autoId AND item_name = :itemName ORDER BY date_time DESC LIMIT 1")
    public abstract LiveData<LatestServiceData> loadServiceData(int autoId, String itemName);

    // Insert
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract long insertParent(ExpenseBaseEntity basicEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract long insertService(ServiceManagerEntity svcEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract void insertServicedItem(ServicedItemEntity itemEntity);

    @Transaction
    public long insertAll(ExpenseBaseEntity baseEntity,
                         ServiceManagerEntity svcEntity,
                         List<ServicedItemEntity> itemEntityList) {
        svcEntity.baseId = insertParent(baseEntity);
        final long serviceId = insertService(svcEntity);

        for(ServicedItemEntity itemEntity : itemEntityList) {
            itemEntity.svcId = serviceId;
            insertServicedItem(itemEntity);
        }

        return serviceId;
    }

    @Query("SELECT service_id FROM ServiceManagerEntity WHERE base_id = :rowId")
    public abstract long getServicedItemId(long rowId);

    public static class RecentServiceData {
        //@Keep
        //@ColumnInfo(name = "service_id")
        //public int svcId;
        @ColumnInfo(name = "date_time")
        public long dateTime;
        @ColumnInfo(name = "mileage")
        public int mileage;
        @ColumnInfo(name = "total_expense")
        public int totalExpense;
        @ColumnInfo(name = "service_center")
        public String svcName;
        @Keep
        @ColumnInfo(name="service_addrs")
        public String svcAddrs;
    }

    public static class LatestServiceData {
        /*
        @Keep
        @Ignore
        @ColumnInfo(name = "item_name")
        public String itemName;
        */
        @ColumnInfo(name = "date_time")
        public long dateTime;

        @ColumnInfo(name = "mileage")
        public int mileage;

        @Keep
        @Ignore
        @ColumnInfo(name = "service_center")
        public String serviceCenter;

        @Keep
        @Ignore
        @ColumnInfo(name = "item_price")
        public String itemPrice;

        @Keep
        @ColumnInfo(name = "item_memo")
        public String itemMemo;
    }

}
