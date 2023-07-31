package com.silverback.carman.utils;

public class Constants {

    // Request Codes
    public static final int REQUEST_MAIN_SETTING_GENERAL = 1000;
    public static final int REQUEST_BOARD_SETTING_AUTOCLUB = 2000;
    public static final int REQUEST_BOARD_SETTING_USERNAME = 2001;
    public static final int REQUEST_EXPENSE_SETTING_USERNAME = 2002;
    public static final int REQUEST_MAIN_EXPENSE_TOTAL = 3001;
    public static final int REQUEST_MAIN_BOARD_GENERAL = 3002;
    public static final int REQUEST_MAIN_SETTING_RADIUS = 3003;
    public static final int REQUEST_BOARD_CAMERA = 2002;
    public static final int REQUEST_BOARD_GALLERY = 2003;
    public static final int REQUEST_NETWORK_SETTING = 3000;
    public static final int REQUEST_PERMISSION_FINE_LOCATION = 100;

    // Category
    public static final int GAS = 0;
    public static final int SVC = 1;
    public static final int STAT = 2;
    public static final int BOARD = 3;
    public static final int WASH = 10;
    public static final int MISC = 11;
    public static final int GALLERY = 1;
    public static final int CAMERA = 2;

    public static final long OPINET_UPDATE_INTERVAL = 1000 * 60 * 60;

    public static final int NUM_FEED_EXPENSE = 2;
    public static final int MAX_REGIT_AUTO = 5;

    // Geofences
    //public static final String MIN_RADIUS = "200"; //current station locating radius
    public static final int MAX_FAVORITE = 10;
    public static final int GEOFENCE_RADIUS = 300; //Geofence zoning radius
    public static final int GEOFENCE_LOITERING_TIME = 1500; //setLoiteringTime()for GEOFENCE_TRANSITION_DWELL
    public static final int GEOFENCE_RESPONSE_TIME = 1500;

    // Location Request Settings
    public static final int INTERVAL = 1000 * 30; //Location update interval set by the app
    public static final int FASTEST_INTERVAL = 1000 * 30; //Fastest location update interval set by any app.
    public static final int MAX_WAIT = 1000 * 30; //Max latency to receive location info.
    public static final float UPDATE_GAS_DISTANCE = 50; //Distance difference to update near stations

    // ExpensePagerFragment max pages of ExpRecentPagerAdapter
    public static final int NUM_RECENT_PAGES = 5;

    // Notification Snooze
    public static final int SNOOZE_DURATION = 5;//Time Unit defined as Minutes in SoozeBroadcastReceiver.

    // Image and Icon Size
    public static final int ICON_SIZE_TOOLBAR_USERPIC = 45;
    public static final int ICON_SIZE_PREFERENCE = 40;
    public static final int ICON_SIZE_POSTING_LIST = 35;
    public static final int IMAGESPAN_THUMBNAIL_SIZE = 36;
    public static final int MAX_ICON_SIZE = (1024 * 1024) / 2;
    public static final int MAX_IMAGE_SIZE = 1024 * 100;
    public static final int MAX_ENDINGAD_SIZE = 1024 * 100;

    // RecyclerView.ItemDecorator: divider
    public static final int DIV_HEIGHT_MAIN = 8;
    public static final int DIV_HEIGHT_EXPENSE = 3;
    public static final int DIV_HEIGHT_POST = 3;
    public static final int DIV_HEIGHT_MAP = 8;
    public static final int DIV_MAIN_STN_HEIGT = 8;

    // Naver Map scale in StationMapActivity
    public static final int MAP_GAS_SCALE = 14;
    public static final int MAP_EV_SCALE = 15;
    public static final int MAP_HYDRO_SCALE = 10;
    public static final int MAP_COMMENT_NUM = 10;

    // MainActivity
    public static final int MAIN_NOTI_POST_NUM = 3;
    public static final int MAIN_RECENT_POST_NUM = 3;

    // Board
    //public static final int PAGINATION = 10;
    public static final int BOARD_HEAD = 3;
    public static final int AD_POSITION = 5;
    public static final int BOARD_RECENT = 0;
    //public static final int BOARD_POPULAR = 1;
    public static final int BOARD_AUTOCLUB = 2;
    public static final int BOARD_NOTIFICATION = 3;
    public static final int MAX_IMAGE_NUMS = 5;

    public static final int MAX_COMMENT_LENGTH = 200;
    public static final int MAX_MEMO_LENGTH = 50;

    // Setting
    public static final int SETTING_SINCE_YEAR = 20;


    // File names
    public static final String AVG_PRICE = "com.silverback.carman.AVG_PRICE";
    public static final String SIDO_PRICE = "com.silverback.carman.SIDO_PRICE";
    public static final String SIGUN_PRICE = "com.silverback.carman.SIGUN_PRICE";
    public static final String FILE_CACHED_FAV_PRICE = "com.silverback.carman.FAV_PARICE";
    public static final String FILE_CACHED_NEAR_STATIONS = "com.silverback.carman.STN_LIST";

    public static final String FILE_FAVORITE_PRICE = "com.silverback.carman.FAV_PRICE";
    public static final String FILE_DISTRICT_CODE = "com.silverback.carman.DIST_CODE";
    public static final String OPINET_UPDATE = "com.silverback.carman.UPDATE";
    public static final String FILE_IMAGES = "com.silverback.carman.fileprovider";
    public static final String FILE_AUTO_DATA = "com.silverback.carman.autodata";


    // SharedPreferences key name, which is the key name of each preference.xml
    public static final String DISTRICT = "carman_pref_district";
    public static final String SERVICE_ITEMS = "carman_service_checklist";

    public static final String USER_NAME = "carman_pref_username";
    public static final String USER_IMAGE = "carman_pref_user_image";
    //public static final String AUTO_DATA = "carman_pref_autodata";
    //public static final String AUTO_MAKER = "carman_pref_automaker";
    //public static final String AUTO_MODEL = "carman_pref_automodel";
    //public static final String AUTO_TYPE = "carman_pref_autotype";
    public static final String AUTO_YEAR = "carman_pref_autoyear";
    public static final String ENGINE_TYPE = "carman_pref_enginetype";
    public static final String AUTOCLUB_LOCK = "carman_pref_autoclub_lock";
    public static final String AUTOFILTER = "carman_autofilter_checked_";

    public static final String NUMBER = "carman_pref_cb_number";
    public static final String MODEL = "carman_pref_et_model";
    //public static final String ODOMETER = "carman_pref_odometer";
    public static final String AVERAGE = "carman_pref_avg_mileage";
    //public static final String PAYMENT = "carman_pref_payment";
    public static final String FAVORITE = "carman_pref_favorite_provider";
    public static final String FAVORITE_GAS = "carman_pref_favorite_gas";
    public static final String FAVORITE_SVC = "carman_pref_favorite_svc";
    public static final String FUEL = "carman_pref_ls_fuel";

    public static final String SEARCHING_RADIUS = "carman_pref_searching_radius";
    public static final String ORDER = "carman_pref_ls_station_order";
    public static final String SERVICE_PERIOD = "carman_pref_svc_period";
    public static final String SERVICE_CHKLIST = "carman_pref_svc_chklist";

    public static final String LOCATION_UPDATE = "carman_pref_location_update";
    public static final String NOTIFICATION_GEOFENCE = "carman_pref_geofence_notification";

    public static final String THEME = "carman_pref_ls_theme";
    public static final String GUIDE = "carman_pref_intro_guide";
    public static final String CoverImageWidth = "com.silverback.carman.coverimage.width";
    public static final String CoverImageHeight = "com.silverback.carman.coverimage.height";
    public static final String CODE = "carman_pref_district_code";


    public static final String GEOFENCE_LIST = "geofence_list_for_reboot";

    // Geofence Notification
    public static final String CHANNEL_ID = "com.silverback.carman";
    public static final String NOTI_TAG = "com.silverback.carman.notification";
    public static final String NOTI_ID = "com.silverback.carman.notiId";
    public static final String GEOFENCE_NOTI = "com.silverback.carman.geofencetranstionservice.geofencing";
    public static final String NOTI_SNOOZE = "com.silverback.carman.geofencetransitionservice.snooze";
    public static final String NOTI_DISMISS = "com.silverback.carman.geofencetransitionservice.dismiss";

    // Geofence Keys
    public static final String GEO_CATEGORY = "com.silverback.carman.geofence.category";
    public static final String GEO_INTENT = "com.silverback.carman.geofence.pendingintent";
    public static final String GEO_NAME = "com.silverback.carman.geofence.name";
    public static final String GEO_ID = "com.silverback.carman.geofence.id";
    public static final String GEO_TIME = "com.silverback.carman.geofence.time";
    public static final String GEO_ADDRS = "com.silverback.carman.geofence.addrs";
    public static final String GEO_LOCATION = "com.silverback.carman.geofence.location";
    public static final String GEO_OILPRICE = "com.silverback.carman.geofence.oilprice";

    // PendingIntent id;
    public static final String NetworkID = "com.silverback.carman.network";

    // FetchAddrsIntentService resultCode
    public static final String GEOCODER_ADDRS_DATA_KEY = "com.silverback.carman.geocoder_addrs";
    public static final int GEOCODER_ADDRS_FAIL = -1;
    public static final int GEOCODER_ADDRS_LOCATION_SUCCESS = 1;
    public static final int GEOCODER_ADDRS_NAME_SUCCESS = 2;

    // Drawable path
    public static final String imgPath = "android.resource://com.silverback.carman/drawable/";


}
