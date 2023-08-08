package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class SettingPreferenceEntity  {
   @PrimaryKey
   @ColumnInfo(name="rowid")
   public int autoId;

   @ColumnInfo(name="auto_name")
   public String autoName;

   @ColumnInfo(name="auto_info")
   public String autoInfo;

   @ColumnInfo(name="fuel_type")
   public String fuelType;

   @ColumnInfo(name="total_mileage")
   public int totalMileage;

   @ColumnInfo(name="avg_mileage")
   public int avgMileage;
}
