package com.silverback.carman.database;

import static com.silverback.carman.graph.RecentExpenseView.log;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

@Dao
public abstract class ExpenseBaseDao {
    private static LoggingHelper log = LoggingHelperFactory.create(ExpenseBaseDao.class);
    // Retrieve monthly total expense used in gas and service as well, which is used in ExpenseGraphFragment.
    @Query("SELECT date_time, total_expense FROM ExpenseBaseEntity " +
            "WHERE (category = :category1 OR category = :category2) " +
            "AND date_time BETWEEN :start AND :end")
    public abstract LiveData<List<ExpenseByMonth>> loadMonthlyExpense(int category1, int category2, long start, long end);

    // Retrieve the expense by category, which is used in ExpenseStmtsFragment. To fetch the gas expense,
    // the service category is to be -1 to exclude the service expense. The service expense can be
    // likewise fetched.
    @Query("SELECT * FROM ExpenseBaseEntity " +
            "LEFT JOIN GasManagerEntity ON GasManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "LEFT JOIN ServiceManagerEntity ON ServiceManagerEntity.base_id = ExpenseBaseEntity.rowid " +
            "WHERE autoId=:autoId AND category = :category1 OR category = :category2 ORDER BY date_time DESC")
    public abstract LiveData<List<ExpenseStatement>> loadExpenseByCategory(int autoId, int category1, int category2);

    @Query("SELECT date_time, total_expense FROM ExpenseBaseEntity WHERE autoId=:autoId " +
            "AND date_time BETWEEN :start AND :end")
    public abstract LiveData<List<ExpenseByMonth>> loadTotalExpenseByMonth(int autoId, long start, long end);

    // Get the total expense of gas used in this month.
    @Query("SELECT category, total_expense FROM ExpenseBaseEntity WHERE autoId = :autoId " +
            "AND date_time BETWEEN :start AND :end ")
    public abstract LiveData<List<ExpenseConfig>> queryExpenseConfig(int autoId, long start, long end);

    @Query("SELECT gas_id FROM GasManagerEntity WHERE base_id = :baseId")
    abstract long getGasManagerId(long baseId);

    @Query("SELECT service_id FROM ServiceManagerEntity WHERE base_id = :baseId")
    abstract long getServiceManagerId(long baseId);

    @Query("SELECT item_id FROM ServicedItemEntity WHERE svc_id = :serviceId")
    abstract long getServicedItemId(long serviceId);

    @Query("DELETE FROM GasManagerEntity WHERE base_id = :baseId")
    abstract void deleteGasExpense(long baseId);

    @Query("DELETE FROM ServiceManagerEntity WHERE base_id = :baseId")
    abstract void deleteSvcExpense(long baseId);

    @Query("DELETE FROM ServicedItemEntity WHERE svc_id = :serviceId")
    abstract void deleteSvcItems(long serviceId);

    @Query("DELETE FROM ExpenseBaseEntity WHERE rowid = :rowId")
    abstract void deleteExpenseBase(long rowId);

    @Transaction
    public void deleteExpense(int category, long rowId) {
        if(category == 0) {
            long gasId = getGasManagerId(rowId);
            deleteGasExpense(gasId);
        } else if(category == 1) {
            long serviceId = getServiceManagerId(rowId);
            long itemId = getServicedItemId(serviceId);
            deleteSvcItems(itemId);
            deleteSvcExpense(serviceId);
        }

        deleteExpenseBase(rowId);
    }

    // Subset of columns to return from loadMonthlyExpense, which is used in ExpenseGraphFragment.
    public static class ExpenseByMonth {
        @ColumnInfo(name = "date_time")
        public long dateTime;

        @ColumnInfo(name = "total_expense")
        public int totalExpense;
    }

    // Subset of columns to return from loaddExpenseByCategory, which is used in ExpenseStmtsFragment
    public static class ExpenseStatement implements Parcelable {
        @ColumnInfo(name = "rowid")
        public long gasId;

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

        @ColumnInfo(name="gas_payment")
        public int gasPayment;

        @ColumnInfo(name="wash_payment")
        public int washPayment;

        @ColumnInfo(name="extra_payment")
        public int extraPayment;

        @ColumnInfo(name="extra_detail")
        public String extraDetail;

        public ExpenseStatement(){}

        public ExpenseStatement(Parcel in) {
            gasId = in.readLong();
            category = in.readInt();
            dateTime = in.readLong();
            mileage = in.readInt();
            totalExpense = in.readInt();
            stnName = in.readString();
            serviceCenter = in.readString();
            gasPayment = in.readInt();
            washPayment = in.readInt();
            extraPayment = in.readInt();
            extraDetail = in.readString();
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
            out.writeLong(gasId);
            out.writeInt(category);
            out.writeLong(dateTime);
            out.writeInt(mileage);
            out.writeInt(totalExpense);
            out.writeString(stnName);
            out.writeString(serviceCenter);
            out.writeInt(gasPayment);
            out.writeInt(washPayment);
            out.writeInt(extraPayment);
            out.writeString(extraDetail);
        }
    }

    public static class ExpenseConfig {
        @ColumnInfo(name = "category")
        public int category;
        @ColumnInfo(name = "total_expense")
        public int totalExpense;
    }

}
