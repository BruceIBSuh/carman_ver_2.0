package com.silverback.carman.database;

import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.RoomWarnings;
import androidx.room.Transaction;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

@Dao
public abstract class ServiceManagerDao {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(ServiceManagerDao.class);

    @Query("SELECT date_time, mileage, total_expense, service_center, service_addrs " +
            "FROM ServiceManagerEntity " +
            "INNER JOIN ExpenseBaseEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE ExpenseBaseEntity.autoId=:autoId ORDER BY base_id DESC " +
            "LIMIT " + Constants.NUM_RECENT_PAGES)
    @SuppressWarnings(RoomWarnings.CURSOR_MISMATCH)
    public abstract LiveData<List<RecentServiceData>> loadRecentServiceData(int autoId);

    // Query the last service history for each item with item name as keyword in ServicedItemEntity
    @Query("SELECT /*item_name,*/ date_time, mileage FROM ServicedItemEntity " +
            "INNER JOIN ServiceManagerEntity ON ServiceManagerEntity.rowid = ServicedItemEntity.svc_id " +
            "INNER JOIN ExpenseBaseEntity ON ExpenseBaseEntity.rowid = ServiceManagerEntity.base_id " +
            "WHERE item_name = :itemName ORDER BY date_time DESC LIMIT 1")
    //@SuppressWarnings(RoomWarnings.CURSOR_MISMATCH)
    public abstract LiveData<LatestServiceData> loadServiceData(String itemName);

    // Insert
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract long insertExpenseBase(ExpenseBaseEntity basicEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract void insertServiceExpense(ServiceManagerEntity svcEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract void insertServicedItem(ServicedItemEntity itemEntity);

    @Transaction
    public long insertAll(ExpenseBaseEntity baseEntity,
                         ServiceManagerEntity svcEntity,
                         List<ServicedItemEntity> itemEntityList) {
        baseEntity.rowId = insertExpenseBase(baseEntity);
        log.i("ExpenseBase rowId: %s", baseEntity.rowId);
        insertServiceExpense(svcEntity);
        for(ServicedItemEntity entity : itemEntityList) {
            insertServicedItem(entity);
            log.i("Serviced Item id: %s", entity.itemId);
        }

        return baseEntity.rowId;
        /*
        svcEntity.baseId = insertBasics(baseEntity);
        final long serviceId = insertService(svcEntity);

        for(int i = 0; i < itemEntityList.size(); i++) {
            itemEntityList.get(i).svcId = serviceId;
            insertServicedItem(itemEntityList.get(i));
        }

        return serviceId;

         */
    }

    /*
     * Subsets of Columns to return when finished to query.
     */

    // Static nested class for returning subsets of columns with the joined tables.
    public static class RecentServiceData {
        /*
        @ColumnInfo(name = "service_id")
        public int svcId;
        */
        @ColumnInfo(name = "date_time")
        public long dateTime;
        @ColumnInfo(name = "mileage")
        public int mileage;
        @ColumnInfo(name = "total_expense")
        public int totalExpense;
        @ColumnInfo(name = "service_center")
        public String svcName;
        //@ColumnInfo(name="service_addrs")
        //public String svcAddrs;
    }

    public static class LatestServiceData {
        /*
        @ColumnInfo(name = "item_name")
        public String itemName;
        */

        @ColumnInfo(name = "date_time")
        public long dateTime;

        @ColumnInfo(name = "mileage")
        public int mileage;

        /*
        @ColumnInfo(name = "service_center")
        public String serviceCenter;

        @ColumnInfo(name = "item_price")
        public String itemPrice;

        @ColumnInfo(name = "item_memo")
        public String itemMemo;
        */
    }

}
