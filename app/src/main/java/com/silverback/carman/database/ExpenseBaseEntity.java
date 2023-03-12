package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Fts4;
import androidx.room.PrimaryKey;

//@Fts4
@Entity
public class ExpenseBaseEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "rowid")
    public long baseId;

    @ColumnInfo(name="autoId")
    public int autoId;

    @ColumnInfo(name = "date_time")
    public long dateTime;

    @ColumnInfo(name = "mileage")
    public int mileage;

    @ColumnInfo(name ="category")
    public int category;

    @ColumnInfo(name = "total_expense")
    public int totalExpense;
}
