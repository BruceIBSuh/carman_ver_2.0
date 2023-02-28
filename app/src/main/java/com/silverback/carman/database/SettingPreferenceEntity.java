package com.silverback.carman.database;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.silverback.carman.utils.CustomPostingObject;

@Entity
public class SettingPreferenceEntity  {

   @PrimaryKey
   public int autoId;

   @ColumnInfo(name="nickname")
   public String nickname;

   @ColumnInfo(name="user_image")
   public String userImage;

   @ColumnInfo(name="auto_info")
   public String autoInfo;

   @ColumnInfo(name="fuel_type")
   public String fuelType;

   @ColumnInfo(name="total_mileage")
   public int totalMileage;

   @ColumnInfo(name="avg_mileage")
   public int avgMileage;
   /*
   @ColumnInfo(name="dist_sido")
   public String sido;

   @ColumnInfo(name="dist_sigun")
   public String sigun;

   @ColumnInfo(name="radius_gas")
   public int radiusGas;

   @ColumnInfo(name="radius_elec")
   public int radiusElec;

   @Ignore
   @ColumnInfo(name="radius_hydro")
   public int radiusHydro;

   @ColumnInfo(name="fav_gas")
   public String favGas;

   @ColumnInfo(name="fav_svc")
   public String favSvc;

   @ColumnInfo(name="geofence")
   public boolean isGeofence;

   @ColumnInfo(name="svc_check_opt")
   public String svcCheckOpt;

   @ColumnInfo(name="svc_check_item")
   public String svcCheckItem;

   @ColumnInfo(name="btn_service")
   public boolean btnService;

   @ColumnInfo(name="btn_elec")
   public boolean btnElec;

   @ColumnInfo(name="btn_hydro")
   public boolean btnHydro;
   */
   public SettingPreferenceEntity(int autoId) {
      this.autoId = autoId;
   }

}
