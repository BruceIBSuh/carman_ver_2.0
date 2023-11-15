package com.silverback.carman.database;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class CarmanDatabase_Impl extends CarmanDatabase {
  private volatile ExpenseBaseDao _expenseBaseDao;

  private volatile GasManagerDao _gasManagerDao;

  private volatile ServiceManagerDao _serviceManagerDao;

  private volatile FavProviderDao _favProviderDao;

  private volatile ServicedItemDao _servicedItemDao;

  private volatile SettingPreferenceDao _settingPreferenceDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `ExpenseBaseEntity` (`rowid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `autoId` INTEGER NOT NULL, `date_time` INTEGER NOT NULL, `mileage` INTEGER NOT NULL, `category` INTEGER NOT NULL, `total_expense` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `GasManagerEntity` (`gas_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `base_id` INTEGER NOT NULL, `stn_name` TEXT, `stn_addrs` TEXT, `stn_id` TEXT, `unit_price` INTEGER NOT NULL, `gas_payment` INTEGER NOT NULL, `gas_amount` INTEGER NOT NULL, `wash_payment` INTEGER NOT NULL, `extra_payment` INTEGER NOT NULL, `extra_detail` TEXT, FOREIGN KEY(`base_id`) REFERENCES `ExpenseBaseEntity`(`rowid`) ON UPDATE NO ACTION ON DELETE NO ACTION )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_GasManagerEntity_base_id` ON `GasManagerEntity` (`base_id`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ServiceManagerEntity` (`service_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `base_id` INTEGER NOT NULL, `service_center` TEXT, `service_addrs` TEXT, FOREIGN KEY(`base_id`) REFERENCES `ExpenseBaseEntity`(`rowid`) ON UPDATE NO ACTION ON DELETE NO ACTION )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ServiceManagerEntity_base_id` ON `ServiceManagerEntity` (`base_id`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ServicedItemEntity` (`item_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `svc_id` INTEGER NOT NULL, `item_name` TEXT, `item_price` INTEGER NOT NULL, `item_memo` TEXT, FOREIGN KEY(`svc_id`) REFERENCES `ServiceManagerEntity`(`service_id`) ON UPDATE NO ACTION ON DELETE NO ACTION )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ServicedItemEntity_svc_id` ON `ServicedItemEntity` (`svc_id`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `FavProviderEntity` (`_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `UNI_ID` TEXT, `category` INTEGER NOT NULL, `placeholder` INTEGER NOT NULL, `OS_NM` TEXT, `POLL_DIV_CD` TEXT, `VAN_ADR` TEXT, `NEW_ADR` TEXT, `geo_latitude` REAL NOT NULL, `geo_longitude` REAL NOT NULL, `CAR_WASH_YN` TEXT, `CVS_YN` TEXT, `MAINT_YN` TEXT, `OIL_PRICES` TEXT, `PREV_PRICES` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `SettingPreferenceEntity` (`rowid` INTEGER NOT NULL, `auto_name` TEXT, `auto_info` TEXT, `fuel_type` TEXT, `total_mileage` INTEGER NOT NULL, `avg_mileage` INTEGER NOT NULL, PRIMARY KEY(`rowid`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'a485bcd352122a13c681ddbd3aee4bb0')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `ExpenseBaseEntity`");
        db.execSQL("DROP TABLE IF EXISTS `GasManagerEntity`");
        db.execSQL("DROP TABLE IF EXISTS `ServiceManagerEntity`");
        db.execSQL("DROP TABLE IF EXISTS `ServicedItemEntity`");
        db.execSQL("DROP TABLE IF EXISTS `FavProviderEntity`");
        db.execSQL("DROP TABLE IF EXISTS `SettingPreferenceEntity`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsExpenseBaseEntity = new HashMap<String, TableInfo.Column>(6);
        _columnsExpenseBaseEntity.put("rowid", new TableInfo.Column("rowid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseBaseEntity.put("autoId", new TableInfo.Column("autoId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseBaseEntity.put("date_time", new TableInfo.Column("date_time", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseBaseEntity.put("mileage", new TableInfo.Column("mileage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseBaseEntity.put("category", new TableInfo.Column("category", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenseBaseEntity.put("total_expense", new TableInfo.Column("total_expense", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysExpenseBaseEntity = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesExpenseBaseEntity = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoExpenseBaseEntity = new TableInfo("ExpenseBaseEntity", _columnsExpenseBaseEntity, _foreignKeysExpenseBaseEntity, _indicesExpenseBaseEntity);
        final TableInfo _existingExpenseBaseEntity = TableInfo.read(db, "ExpenseBaseEntity");
        if (!_infoExpenseBaseEntity.equals(_existingExpenseBaseEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "ExpenseBaseEntity(com.silverback.carman.database.ExpenseBaseEntity).\n"
                  + " Expected:\n" + _infoExpenseBaseEntity + "\n"
                  + " Found:\n" + _existingExpenseBaseEntity);
        }
        final HashMap<String, TableInfo.Column> _columnsGasManagerEntity = new HashMap<String, TableInfo.Column>(11);
        _columnsGasManagerEntity.put("gas_id", new TableInfo.Column("gas_id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("base_id", new TableInfo.Column("base_id", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("stn_name", new TableInfo.Column("stn_name", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("stn_addrs", new TableInfo.Column("stn_addrs", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("stn_id", new TableInfo.Column("stn_id", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("unit_price", new TableInfo.Column("unit_price", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("gas_payment", new TableInfo.Column("gas_payment", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("gas_amount", new TableInfo.Column("gas_amount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("wash_payment", new TableInfo.Column("wash_payment", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("extra_payment", new TableInfo.Column("extra_payment", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsGasManagerEntity.put("extra_detail", new TableInfo.Column("extra_detail", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysGasManagerEntity = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysGasManagerEntity.add(new TableInfo.ForeignKey("ExpenseBaseEntity", "NO ACTION", "NO ACTION", Arrays.asList("base_id"), Arrays.asList("rowid")));
        final HashSet<TableInfo.Index> _indicesGasManagerEntity = new HashSet<TableInfo.Index>(1);
        _indicesGasManagerEntity.add(new TableInfo.Index("index_GasManagerEntity_base_id", false, Arrays.asList("base_id"), Arrays.asList("ASC")));
        final TableInfo _infoGasManagerEntity = new TableInfo("GasManagerEntity", _columnsGasManagerEntity, _foreignKeysGasManagerEntity, _indicesGasManagerEntity);
        final TableInfo _existingGasManagerEntity = TableInfo.read(db, "GasManagerEntity");
        if (!_infoGasManagerEntity.equals(_existingGasManagerEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "GasManagerEntity(com.silverback.carman.database.GasManagerEntity).\n"
                  + " Expected:\n" + _infoGasManagerEntity + "\n"
                  + " Found:\n" + _existingGasManagerEntity);
        }
        final HashMap<String, TableInfo.Column> _columnsServiceManagerEntity = new HashMap<String, TableInfo.Column>(4);
        _columnsServiceManagerEntity.put("service_id", new TableInfo.Column("service_id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServiceManagerEntity.put("base_id", new TableInfo.Column("base_id", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServiceManagerEntity.put("service_center", new TableInfo.Column("service_center", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServiceManagerEntity.put("service_addrs", new TableInfo.Column("service_addrs", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysServiceManagerEntity = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysServiceManagerEntity.add(new TableInfo.ForeignKey("ExpenseBaseEntity", "NO ACTION", "NO ACTION", Arrays.asList("base_id"), Arrays.asList("rowid")));
        final HashSet<TableInfo.Index> _indicesServiceManagerEntity = new HashSet<TableInfo.Index>(1);
        _indicesServiceManagerEntity.add(new TableInfo.Index("index_ServiceManagerEntity_base_id", false, Arrays.asList("base_id"), Arrays.asList("ASC")));
        final TableInfo _infoServiceManagerEntity = new TableInfo("ServiceManagerEntity", _columnsServiceManagerEntity, _foreignKeysServiceManagerEntity, _indicesServiceManagerEntity);
        final TableInfo _existingServiceManagerEntity = TableInfo.read(db, "ServiceManagerEntity");
        if (!_infoServiceManagerEntity.equals(_existingServiceManagerEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "ServiceManagerEntity(com.silverback.carman.database.ServiceManagerEntity).\n"
                  + " Expected:\n" + _infoServiceManagerEntity + "\n"
                  + " Found:\n" + _existingServiceManagerEntity);
        }
        final HashMap<String, TableInfo.Column> _columnsServicedItemEntity = new HashMap<String, TableInfo.Column>(5);
        _columnsServicedItemEntity.put("item_id", new TableInfo.Column("item_id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServicedItemEntity.put("svc_id", new TableInfo.Column("svc_id", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServicedItemEntity.put("item_name", new TableInfo.Column("item_name", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServicedItemEntity.put("item_price", new TableInfo.Column("item_price", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsServicedItemEntity.put("item_memo", new TableInfo.Column("item_memo", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysServicedItemEntity = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysServicedItemEntity.add(new TableInfo.ForeignKey("ServiceManagerEntity", "NO ACTION", "NO ACTION", Arrays.asList("svc_id"), Arrays.asList("service_id")));
        final HashSet<TableInfo.Index> _indicesServicedItemEntity = new HashSet<TableInfo.Index>(1);
        _indicesServicedItemEntity.add(new TableInfo.Index("index_ServicedItemEntity_svc_id", false, Arrays.asList("svc_id"), Arrays.asList("ASC")));
        final TableInfo _infoServicedItemEntity = new TableInfo("ServicedItemEntity", _columnsServicedItemEntity, _foreignKeysServicedItemEntity, _indicesServicedItemEntity);
        final TableInfo _existingServicedItemEntity = TableInfo.read(db, "ServicedItemEntity");
        if (!_infoServicedItemEntity.equals(_existingServicedItemEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "ServicedItemEntity(com.silverback.carman.database.ServicedItemEntity).\n"
                  + " Expected:\n" + _infoServicedItemEntity + "\n"
                  + " Found:\n" + _existingServicedItemEntity);
        }
        final HashMap<String, TableInfo.Column> _columnsFavProviderEntity = new HashMap<String, TableInfo.Column>(15);
        _columnsFavProviderEntity.put("_id", new TableInfo.Column("_id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("UNI_ID", new TableInfo.Column("UNI_ID", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("category", new TableInfo.Column("category", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("placeholder", new TableInfo.Column("placeholder", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("OS_NM", new TableInfo.Column("OS_NM", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("POLL_DIV_CD", new TableInfo.Column("POLL_DIV_CD", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("VAN_ADR", new TableInfo.Column("VAN_ADR", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("NEW_ADR", new TableInfo.Column("NEW_ADR", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("geo_latitude", new TableInfo.Column("geo_latitude", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("geo_longitude", new TableInfo.Column("geo_longitude", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("CAR_WASH_YN", new TableInfo.Column("CAR_WASH_YN", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("CVS_YN", new TableInfo.Column("CVS_YN", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("MAINT_YN", new TableInfo.Column("MAINT_YN", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("OIL_PRICES", new TableInfo.Column("OIL_PRICES", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFavProviderEntity.put("PREV_PRICES", new TableInfo.Column("PREV_PRICES", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFavProviderEntity = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesFavProviderEntity = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoFavProviderEntity = new TableInfo("FavProviderEntity", _columnsFavProviderEntity, _foreignKeysFavProviderEntity, _indicesFavProviderEntity);
        final TableInfo _existingFavProviderEntity = TableInfo.read(db, "FavProviderEntity");
        if (!_infoFavProviderEntity.equals(_existingFavProviderEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "FavProviderEntity(com.silverback.carman.database.FavProviderEntity).\n"
                  + " Expected:\n" + _infoFavProviderEntity + "\n"
                  + " Found:\n" + _existingFavProviderEntity);
        }
        final HashMap<String, TableInfo.Column> _columnsSettingPreferenceEntity = new HashMap<String, TableInfo.Column>(6);
        _columnsSettingPreferenceEntity.put("rowid", new TableInfo.Column("rowid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSettingPreferenceEntity.put("auto_name", new TableInfo.Column("auto_name", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSettingPreferenceEntity.put("auto_info", new TableInfo.Column("auto_info", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSettingPreferenceEntity.put("fuel_type", new TableInfo.Column("fuel_type", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSettingPreferenceEntity.put("total_mileage", new TableInfo.Column("total_mileage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSettingPreferenceEntity.put("avg_mileage", new TableInfo.Column("avg_mileage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSettingPreferenceEntity = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSettingPreferenceEntity = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoSettingPreferenceEntity = new TableInfo("SettingPreferenceEntity", _columnsSettingPreferenceEntity, _foreignKeysSettingPreferenceEntity, _indicesSettingPreferenceEntity);
        final TableInfo _existingSettingPreferenceEntity = TableInfo.read(db, "SettingPreferenceEntity");
        if (!_infoSettingPreferenceEntity.equals(_existingSettingPreferenceEntity)) {
          return new RoomOpenHelper.ValidationResult(false, "SettingPreferenceEntity(com.silverback.carman.database.SettingPreferenceEntity).\n"
                  + " Expected:\n" + _infoSettingPreferenceEntity + "\n"
                  + " Found:\n" + _existingSettingPreferenceEntity);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "a485bcd352122a13c681ddbd3aee4bb0", "a3ed981ab2567133684d5eccbfc128ff");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "ExpenseBaseEntity","GasManagerEntity","ServiceManagerEntity","ServicedItemEntity","FavProviderEntity","SettingPreferenceEntity");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `GasManagerEntity`");
      _db.execSQL("DELETE FROM `ServicedItemEntity`");
      _db.execSQL("DELETE FROM `ServiceManagerEntity`");
      _db.execSQL("DELETE FROM `ExpenseBaseEntity`");
      _db.execSQL("DELETE FROM `FavProviderEntity`");
      _db.execSQL("DELETE FROM `SettingPreferenceEntity`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(ExpenseBaseDao.class, ExpenseBaseDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(GasManagerDao.class, GasManagerDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ServiceManagerDao.class, ServiceManagerDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(FavProviderDao.class, FavProviderDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ServicedItemDao.class, ServicedItemDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SettingPreferenceDao.class, SettingPreferenceDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public ExpenseBaseDao expenseBaseModel() {
    if (_expenseBaseDao != null) {
      return _expenseBaseDao;
    } else {
      synchronized(this) {
        if(_expenseBaseDao == null) {
          _expenseBaseDao = new ExpenseBaseDao_Impl(this);
        }
        return _expenseBaseDao;
      }
    }
  }

  @Override
  public GasManagerDao gasManagerModel() {
    if (_gasManagerDao != null) {
      return _gasManagerDao;
    } else {
      synchronized(this) {
        if(_gasManagerDao == null) {
          _gasManagerDao = new GasManagerDao_Impl(this);
        }
        return _gasManagerDao;
      }
    }
  }

  @Override
  public ServiceManagerDao serviceManagerModel() {
    if (_serviceManagerDao != null) {
      return _serviceManagerDao;
    } else {
      synchronized(this) {
        if(_serviceManagerDao == null) {
          _serviceManagerDao = new ServiceManagerDao_Impl(this);
        }
        return _serviceManagerDao;
      }
    }
  }

  @Override
  public FavProviderDao favoriteModel() {
    if (_favProviderDao != null) {
      return _favProviderDao;
    } else {
      synchronized(this) {
        if(_favProviderDao == null) {
          _favProviderDao = new FavProviderDao_Impl(this);
        }
        return _favProviderDao;
      }
    }
  }

  @Override
  public ServicedItemDao servicedItemModel() {
    if (_servicedItemDao != null) {
      return _servicedItemDao;
    } else {
      synchronized(this) {
        if(_servicedItemDao == null) {
          _servicedItemDao = new ServicedItemDao_Impl(this);
        }
        return _servicedItemDao;
      }
    }
  }

  @Override
  public SettingPreferenceDao settingPreferenceModel() {
    if (_settingPreferenceDao != null) {
      return _settingPreferenceDao;
    } else {
      synchronized(this) {
        if(_settingPreferenceDao == null) {
          _settingPreferenceDao = new SettingPreferenceDao_Impl(this);
        }
        return _settingPreferenceDao;
      }
    }
  }
}
