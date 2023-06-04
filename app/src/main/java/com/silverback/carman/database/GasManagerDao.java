package com.silverback.carman.database;

import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

@Dao
public abstract class GasManagerDao {
    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(GasManagerDao.class);

    @Query("SELECT date_time, mileage, stn_name, gas_payment, gas_amount FROM GasManagerEntity  " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            //"WHERE ExpenseBaseEntity.autoId=:autoId ORDER BY base_id " +
            "WHERE ExpenseBaseEntity.autoId=:autoId ORDER BY date_time DESC " +
            "LIMIT " + Constants.NUM_RECENT_PAGES)
    public abstract LiveData<List<RecentGasData>> loadRecentGasData(int autoId);

    @Query("SELECT date_time, mileage, stn_name, gas_payment, gas_amount FROM GasManagerEntity  " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "ORDER BY base_id DESC LIMIT 1")
    public abstract LiveData<RecentGasData> loadLatestGasData();


    @Query("SELECT date_time, mileage, stn_name, wash_payment FROM GasManagerEntity " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE date_time >= :from AND date_time <= :to")
    public abstract LiveData<List<CarWashData>> loadCarWashData(long from, long to);

    @Query("SELECT wash_payment, extra_payment FROM ExpenseBaseEntity " +
            "INNER JOIN GasManagerEntity ON ExpenseBaseEntity.rowid = GasManagerEntity.base_id " +
            "WHERE autoId = :autoId AND date_time >= :from AND date_time <= :to")
    public abstract LiveData<List<MiscExpense>> queryMiscExpense(int autoId, long from, long to);

    @Query("SELECT * FROM GasManagerEntity WHERE stn_name = :stnName or stn_id = :stnId")
    public abstract GasManagerEntity findGasManagerByNameOrId(String stnName, String stnId);


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public long insertTotalExpense(ExpenseBaseEntity totalExpense) {
        return totalExpense.rowId;
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void insertGasExpense(GasManagerEntity gasExpense);

    @Transaction
    public void insertTotalAndGasExpense(ExpenseBaseEntity baseEntity, GasManagerEntity gasEntity){
        gasEntity.baseId = insertTotalExpense(baseEntity);
        insertGasExpense(gasEntity);
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insertParent(ExpenseBaseEntity baseEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insertGas(GasManagerEntity gasManagerEntity);

    @Transaction
    public long insertBoth(ExpenseBaseEntity baseEntity, GasManagerEntity gasEntity) {
        // Put the base id to the foreign value in GasManagerEntity
        gasEntity.baseId = insertParent(baseEntity);
        log.i("ExpenseBaseEntity primary key: %s", gasEntity.baseId);
        return insertGas(gasEntity);
    }

    @Delete
    abstract void deleteGasRecord(GasManagerEntity gasManger);
    @Query("DELETE FROM GasManagerEntity WHERE stn_name = :stnName OR stn_id = :stnId")
    abstract int deleteGasManager(String stnName, String stnId);

    @Query("SELECT gas_payment, wash_payment, extra_payment, extra_detail FROM GasManagerEntity " +
            "WHERE base_id = :rowId")
    public abstract LiveData<GasExpense> loadGasExpense(long rowId);

    public static class GasExpense {
        @ColumnInfo(name = "gas_payment")
        public int gasPayment;
        @ColumnInfo(name = "wash_payment")
        public int washPayment;
        @ColumnInfo(name = "extra_payment")
        public int extraPayment;
        @ColumnInfo(name = "extra_detail")
        public String extraDetail;
    }

    // Static nested class for returning subsets of columns with the joined tables.
    public static class RecentGasData {
        @ColumnInfo(name = "date_time")
        public long dateTime;
        @ColumnInfo(name = "mileage")
        public int mileage;
        @ColumnInfo(name = "stn_name")
        public String stnName;
        @ColumnInfo(name = "gas_payment")
        public int gasPayment;
        @ColumnInfo(name = "gas_amount")
        public int gasAmount;
    }

    public static class CarWashData {
        @ColumnInfo(name = "date_time")
        public long dateTime;
        @ColumnInfo(name = "mileage")
        public int mileage;
        @ColumnInfo(name = "stn_name")
        public String stnName;
        @ColumnInfo(name = "wash_payment")
        public int washPayment;
    }

    public static class MiscExpense {
        @ColumnInfo(name = "wash_payment")
        public int washPayment;
        @ColumnInfo(name = "extra_payment")
        public int extraPayment;
    }



}
