package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Fts4;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.silverback.carman.utils.CustomPostingObject;

//@Fts4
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

   public SettingPreferenceEntity(int autoId) {
      this.autoId = autoId;
   }

}
