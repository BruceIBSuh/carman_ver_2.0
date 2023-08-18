package com.silverback.carman.utils;

public class Constants {

    public static final int REQUEST_MAIN_SETTING_GENERAL = 1000;
    public static final int REQUEST_BOARD_SETTING_AUTOCLUB = 2000;
    public static final int REQUEST_BOARD_SETTING_USERNAME = 2001;
    public static final int REQUEST_EXPENSE_SETTING_USERNAME = 2002;
    public static final int REQUEST_MAIN_EXPENSE_TOTAL = 3001;
    public static final int REQUEST_MAIN_BOARD_GENERAL = 3002;
    public static final int REQUEST_MAIN_SETTING_RADIUS = 3003;

    public static final int GAS = 0;
    public static final int SVC = 1;
    public static final int BOARD = 2;

    public static final int MAX_REGIT_AUTO = 5;
    public static final int NUM_FEED_EXPENSE = 2;
    public static final int NUM_RECENT_EXPENSES = 5;

    public static final int MAX_FAVORITE = 10;
    public static final int GEOFENCE_RADIUS = 200;
    public static final int GEOFENCE_LOITERING_TIME = 60000;
    public static final int GEOFENCE_RESPONSE_TIME = 60000;

    public static final int LOCATION_UPDATE_INTERVAL = 1000;
    public static final float UPDATE_STATION_DISTANCE = 50;
    public static final int SNOOZE_DURATION = 5;

    public static final int ICON_SIZE_TOOLBAR_USERPIC = 45;
    public static final int ICON_SIZE_PREFERENCE = 40;
    public static final int IMAGESPAN_THUMBNAIL_SIZE = 36;
    public static final int MAX_ICON_SIZE = (1024 * 1024) / 2;
    public static final int MAX_IMAGE_SIZE = 1024 * 100;
    public static final int MAX_CLOSING_AD_SIZE = 1024 * 100;

    public static final int DIV_HEIGHT_MAIN = 8;
    public static final int DIV_HEIGHT_EXPENSE = 3;
    public static final int DIV_HEIGHT_POST = 3;
    public static final int DIV_HEIGHT_MAP = 8;
    public static final int DIV_MAIN_STN_HEIGT = 8;

    public static final int MAP_GAS_SCALE = 14;
    public static final int MAP_EV_SCALE = 15;
    public static final int MAP_HYDRO_SCALE = 10;
    public static final int MAP_COMMENT_PAGINATION = 10;

    public static final int MAIN_NOTI_POST_NUM = 3;
    public static final int MAIN_RECENT_POST_NUM = 3;

    public static final int AD_POSITION = 10;
    public static final int BOARD_RECENT = 0;
    public static final int BOARD_NOTIFICATION = 1;
    public static final int MAX_IMAGE_NUMS = 5;

    public static final int MAX_COMMENT_LENGTH = 200;
    public static final int MAX_MEMO_LENGTH = 50;
    public static final int SETTING_SINCE_YEAR = 20;
    public static final long OPINET_UPDATE_INTERVAL = 1000 * 60 * 60;

    public static final String OPINET_UPDATE_TIME = "com.silverback.carman.OPINET_UPDATE";

    public static final String AVG_PRICE = "com.silverback.carman.AVG_PRICE";
    public static final String SIDO_PRICE = "com.silverback.carman.SIDO_PRICE";
    public static final String SIGUN_PRICE = "com.silverback.carman.SIGUN_PRICE";
    public static final String FILE_DISTRICT_CODE = "com.silverback.carman.DIST_CODE";
    public static final String FILE_IMAGES = "com.silverback.carman.fileprovider";
    public static final String imgPath = "android.resource://com.silverback.carman/drawable/";

    public static final String DISTRICT = "carman_pref_district";
    public static final String SERVICE_ITEMS = "carman_service_checklist";
    public static final String USER_NAME = "carman_pref_username";
    public static final String USER_IMAGE = "carman_pref_user_image";
    public static final String AUTO_DATA = "carman_pref_autodata";
    public static final String AUTO_NAME = "carman_pref_autoname";
    public static final String AUTOCLUB_LOCK = "carman_pref_autoclub_lock";
    public static final String AUTOFILTER = "carman_autofilter_checked_";
    public static final String AVERAGE = "carman_pref_avg_mileage";
    public static final String FAVORITE = "carman_pref_favorite_provider";
    public static final String FAVORITE_GAS = "carman_pref_favorite_gas";
    public static final String FAVORITE_SVC = "carman_pref_favorite_svc";
    public static final String FUEL = "carman_pref_ls_fuel";
    public static final String SEARCH_RADIUS = "carman_pref_search_radius";
    public static final String ORDER = "carman_pref_ls_station_order";
    public static final String SERVICE_PERIOD = "carman_pref_svc_period";
    public static final String SERVICE_CHKLIST = "carman_pref_svc_chklist";

    public static final String CHANNEL_ID = "com.silverback.carman";
    public static final String NOTI_ID = "com.silverback.carman.notiId";
    public static final String GEOFENCE_NOTI = "com.silverback.carman.geofencetranstionservice.geofencing";
    public static final String NOTI_SNOOZE = "com.silverback.carman.geofencetransitionservice.snooze";

    public static final String GEO_CATEGORY = "com.silverback.carman.geofence.category";
    public static final String GEO_NAME = "com.silverback.carman.geofence.name";
    public static final String GEO_ID = "com.silverback.carman.geofence.id";
    public static final String GEO_TIME = "com.silverback.carman.geofence.time";
    public static final String GEO_ADDRS = "com.silverback.carman.geofence.addrs";
    public static final String GEO_OILPRICE = "com.silverback.carman.geofence.oilprice";

}
