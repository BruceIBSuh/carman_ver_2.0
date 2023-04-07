package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Fts4;
import androidx.room.Index;
import androidx.room.PrimaryKey;

// Use the class name as the db table name by default. Otherwise, use @Entity(tableName = "xxxxx")
// Likewise, field names are used as column names by default and use @ColumnInfo(name = "xxxx")
// to change names.

// parentColumns: column name in the parent entity
// childColumn: column name in this entity.

//@Fts4 // -> indices not allowed in FTS Entity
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

