package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(foreignKeys = @ForeignKey(
        entity = ExpenseBaseEntity.class, parentColumns = "rowid", childColumns = "base_id"),
        indices = @Index("base_id"))

public class ServiceManagerEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "service_id")
    public long serviceId;

    @ColumnInfo(name = "base_id")
    public long baseId;

    @ColumnInfo(name = "service_center")
    public String serviceCenter;

    @ColumnInfo(name = "service_addrs")
    public String serviceAddrs;

}

