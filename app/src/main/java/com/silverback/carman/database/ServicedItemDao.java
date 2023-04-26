package com.silverback.carman.database;

import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.google.firebase.firestore.PropertyName;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

@Dao
public abstract class ServicedItemDao {

    private static final LoggingHelper log = LoggingHelperFactory.create(ServicedItemDao.class);

    @Query("SELECT item_id FROM ServicedItemEntity WHERE item_name=:name")
    public abstract int queryServicedItemByName(String name);

    @Query("SELECT item_name, item_price, item_memo FROM ServicedItemEntity WHERE svc_id=:id")
    public abstract List<ServicedItem> queryServicedItemById(long id);

    @Query("UPDATE ServicedItemEntity SET item_price = :itemPrice, item_memo = :itemMemo " +
            "WHERE svc_id = :id AND item_name = :itemName")
    public abstract void uppdateServicedItem(long id, String itemName, int itemPrice, String itemMemo);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void insertServicedItems(List<ServicedItemEntity> items);

    @Query("DELETE FROM ServicedItemEntity WHERE svc_id = :svcId AND item_name = :name")
    public abstract void deleteServicedItem(long svcId, String name);


    public static class ServicedItem {
        @ColumnInfo(name = "item_name")
        public String itemName;

        @ColumnInfo(name="item_price")
        public int itemPrice;

        @ColumnInfo(name="item_memo")
        public String itemMemo;

        public ServicedItem() {}
    }

}
