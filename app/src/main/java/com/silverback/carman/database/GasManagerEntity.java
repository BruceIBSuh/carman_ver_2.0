package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Fts4;
import androidx.room.Index;
import androidx.room.PrimaryKey;

//@Fts4 //-> indices not allowed in FTS Entity
@Entity(foreignKeys = @ForeignKey(
        entity = ExpenseBaseEntity.class, parentColumns = "rowid", childColumns = "base_id"),
        indices = @Index("base_id"))

public class GasManagerEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "gas_id")
    public long gasId;

    @ColumnInfo(name = "base_id")
    public long baseId;

    @ColumnInfo(name = "stn_name")
    public String stnName;

    @ColumnInfo(name = "stn_addrs")
    public String stnAddrs;

    @ColumnInfo(name = "stn_id")
    public String stnId;

    @ColumnInfo(name = "unit_price")
    public int unitPrice;

    @ColumnInfo(name = "gas_payment")
    public int gasPayment;

    @ColumnInfo(name = "gas_amount")
    public int gasAmount;

    @ColumnInfo(name = "wash_payment")
    public int washPayment;

    @ColumnInfo(name = "extra_payment")
    public int extraPayment;

    @ColumnInfo(name = "extra_detail")
    public String extraDetail;
}

