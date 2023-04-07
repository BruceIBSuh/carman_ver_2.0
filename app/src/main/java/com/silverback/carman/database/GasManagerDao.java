package com.silverback.carman.database;

import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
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
            "WHERE ExpenseBaseEntity.autoId=:autoId ORDER BY base_id " +
            "DESC LIMIT " + Constants.NUM_RECENT_PAGES)
    public abstract LiveData<List<RecentGasData>> loadRecentGasData(int autoId);

    @Query("SELECT date_time, mileage, stn_name, gas_payment, gas_amount FROM GasManagerEntity  " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "ORDER BY base_id DESC LIMIT 1")
    public abstract LiveData<RecentGasData> loadLatestGasData();


    @Query("SELECT date_time, mileage, stn_name, wash_payment FROM GasManagerEntity " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE date_time >= :from AND date_time <= :to")
    public abstract LiveData<List<CarWashData>> loadCarWashData(long from, long to);

    @Query("SELECT wash_payment, extra_payment FROM GasManagerEntity " +
            "INNER JOIN ExpenseBaseEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE date_time >= :from AND date_time <= :to")
    public abstract LiveData<List<MiscExpense>> queryMiscExpense(long from, long to);


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insertGasExpense(GasManagerEntity gasExpense);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insertParent(ExpenseBaseEntity baseEntity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insert(GasManagerEntity gasManagerEntity);

    @Transaction
    public long insertBoth(ExpenseBaseEntity baseEntity, GasManagerEntity gasEntity) {
        baseEntity.rowId = insertParent(baseEntity);
        return insertGasExpense(gasEntity);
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
