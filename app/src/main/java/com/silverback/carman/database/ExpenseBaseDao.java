package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class ExpenseBaseDao {
    @Query("SELECT date_time, total_expense FROM ExpenseBaseEntity " +
            "WHERE autoId = :autoId AND (category = :category1 OR category = :category2) " +
            "AND date_time BETWEEN :start AND :end")
    public abstract LiveData<List<ExpenseByMonth>> loadMonthlyExpense(
            int autoId, int category1, int category2, long start, long end);

    @Query("SELECT rowid, category, date_time, mileage, total_expense, stn_name, service_center FROM ExpenseBaseEntity " +
            "LEFT JOIN GasManagerEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "LEFT JOIN ServiceManagerEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE autoId = :autoId AND (category = :category1 OR category = :category2) " +
            "ORDER BY date_time DESC")
    public abstract LiveData<List<ExpenseStatement>> loadExpenseByCategory(int autoId, int category1, int category2);

    @Query("SELECT date_time, total_expense FROM ExpenseBaseEntity WHERE autoId=:autoId " +
            "AND date_time BETWEEN :start AND :end")
    public abstract LiveData<List<ExpenseByMonth>> loadTotalExpenseByMonth(int autoId, long start, long end);

    @Query("SELECT category, total_expense FROM ExpenseBaseEntity WHERE autoId = :autoId " +
            "AND date_time BETWEEN :start AND :end ")
    public abstract LiveData<List<ExpenseConfig>> queryExpenseConfig(int autoId, long start, long end);

    @Query("SELECT service_id FROM ServiceManagerEntity WHERE base_id = :baseId")
    public abstract long getServicedItemId(long baseId);

    @Query("DELETE FROM ExpenseBaseEntity WHERE rowid = :baseId")
    abstract void deleteExpenseBase(long baseId);

    @Query("DELETE FROM GasManagerEntity WHERE base_id = :baseId")
    abstract void deleteGasExpense(long baseId);

    @Query("DELETE FROM ServiceManagerEntity WHERE base_id = :baseId")
    abstract void deleteSvcExpense(long baseId);

    @Query("DELETE FROM ServicedItemEntity WHERE svc_id = :serviceId")
    public abstract void deleteSvcItems(long serviceId);

    @Transaction
    public void deleteExpenseStmts(int category, long baseId) {
        if(category == 0) deleteGasExpense(baseId);
        else if(category == 1) {
            long serviceId = getServicedItemId(baseId);
            deleteSvcItems(serviceId);
            deleteSvcExpense(baseId);
        }

        deleteExpenseBase(baseId);
    }


    @Query("UPDATE ExpenseBaseEntity SET total_expense = :totalExpense, date_time = :dateTime, " +
            "mileage = :mileage WHERE rowid = :baseId")
    abstract public void updateExpenseBase(long baseId, int totalExpense, long dateTime, int mileage);

    @Query("UPDATE GasManagerEntity SET stn_name = :stnName, gas_payment = :gas, " +
            "wash_payment = :wash, " + "extra_payment = :extra, extra_detail = :memo WHERE base_id = :baseId")
    abstract public void updateGas(long baseId, String stnName, int gas, int wash, int extra, String memo);

    @Query("UPDATE ServiceManagerEntity SET service_center = :serviceCenter WHERE base_id = :baseId")
    abstract public void updateService(long baseId, String serviceCenter);

    public static class ExpenseStatement implements Parcelable {
        @ColumnInfo(name = "rowid")
        public long rowId;

        @ColumnInfo(name = "category")
        public int category;

        @ColumnInfo(name = "date_time")
        public long dateTime;

        @ColumnInfo(name = "mileage")
        public int mileage;

        @ColumnInfo(name="total_expense")
        public int totalExpense;

        @ColumnInfo(name="stn_name")
        public String stnName;

        @ColumnInfo(name="service_center")
        public String serviceCenter;

        public ExpenseStatement(){}

        public ExpenseStatement(Parcel in) {
            rowId = in.readLong();
            category = in.readInt();
            dateTime = in.readLong();
            mileage = in.readInt();
            totalExpense = in.readInt();
            stnName = in.readString();
            serviceCenter = in.readString();
        }

        public static final Creator<ExpenseStatement> CREATOR = new Creator<ExpenseStatement>() {
            @Override
            public ExpenseStatement createFromParcel(Parcel in) {
                return new ExpenseStatement(in);
            }

            @Override
            public ExpenseStatement[] newArray(int size) {
                return new ExpenseStatement[size];
            }
        };

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(@NonNull Parcel out, int i) {
            out.writeLong(rowId);
            out.writeInt(category);
            out.writeLong(dateTime);
            out.writeInt(mileage);
            out.writeInt(totalExpense);
            out.writeString(stnName);
            out.writeString(serviceCenter);
        }
    }

    public static class ExpenseByMonth {
        @ColumnInfo(name = "date_time")
        public long dateTime;

        @ColumnInfo(name = "total_expense")
        public int totalExpense;
    }

    public static class ExpenseConfig {
        @ColumnInfo(name = "category")
        public int category;
        @ColumnInfo(name = "total_expense")
        public int totalExpense;
    }



}
