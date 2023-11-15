package com.silverback.carman.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class FavProviderEntity {
    @PrimaryKey(autoGenerate = true)
    public int _id;
    @ColumnInfo(name = "UNI_ID")
    public String stationId;
    @ColumnInfo(name = "category")
    public int category;
    @ColumnInfo(name = "placeholder")
    public int placeHolder;
    @ColumnInfo(name = "OS_NM")
    public String stationName;
    @ColumnInfo(name = "POLL_DIV_CD")
    public String company;
    @ColumnInfo(name = "VAN_ADR")
    public String addrsOld;
    @ColumnInfo(name = "NEW_ADR")
    public String addrsNew;
    @ColumnInfo(name = "geo_latitude")
    public double latitude;
    @ColumnInfo(name = "geo_longitude")
    public double longitude;
    @ColumnInfo(name = "CAR_WASH_YN")
    public String carWashYN;
    @ColumnInfo(name = "CVS_YN")
    public String cvsYN;
    @ColumnInfo(name = "MAINT_YN")
    public String maintYN;
    @ColumnInfo(name="OIL_PRICES")
    public String oilPrices;
    @ColumnInfo(name="PREV_PRICES")
    public String prevPrices;
}
