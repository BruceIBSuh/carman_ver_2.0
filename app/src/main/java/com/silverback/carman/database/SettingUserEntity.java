package com.silverback.carman.database;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity
public class SettingUserEntity {
   @NonNull
   @PrimaryKey
   public String auto_id;

   @ColumnInfo(name="user_nickname")
   public String userName;

   @ColumnInfo(name="user_image")
   public String userImage;

   @ColumnInfo(name="auto_info")
   public String autoInfo;

   @ColumnInfo(name="fuel_type")
   public String fuelType;

   @ColumnInfo(name="auto_odometer")
   public String odometer;

   @ColumnInfo(name="annual_mileage")
   public String annualMileage;

   @ColumnInfo(name="district_sido")
   public String sido;

   @ColumnInfo(name="district_sigun")
   public String sigun;

   @ColumnInfo(name="search_radius_gas")
   public String searchRadiusGas;

   @Ignore
   @ColumnInfo(name="search_radius_elec")
   public String searchRadiusElec;

   @Ignore
   @ColumnInfo(name="search_radius_hydro")
   public String searchRadiusHydro;

   @ColumnInfo(name="fav_gas_station")
   public String favoriteGasStation;

   @ColumnInfo(name="fav_svc_center")
   public String favoriteSvcCenter;

   @ColumnInfo(name="geofence")
   public boolean isGeofence;

   @ColumnInfo(name="check_opt")
   public String checkOption;

   @ColumnInfo(name="check_list")
   public String checkList;

   @ColumnInfo(name="btn_service")
   public boolean btnService;

   @ColumnInfo(name="btn_elec")
   public boolean btnElec;

   @ColumnInfo(name="btn_hydro")
   public boolean btnHydro;

   public SettingUserEntity(){}
   public SettingUserEntity(@NonNull String id) {
      auto_id = id;
   }
}
