package com.silverback.carman;

import static com.silverback.carman.utils.Constants.SVC;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.silverback.carman.adapters.ExpensePagerAdapter;
import com.silverback.carman.adapters.ExpenseRecentAdapter;
import com.silverback.carman.databinding.ActivityExpenseBinding;
import com.silverback.carman.dialogs.ExpenseStmtsDialog;
import com.silverback.carman.dialogs.NumberPadDialog;
import com.silverback.carman.fragments.ExpenseGasFragment;
import com.silverback.carman.fragments.ExpenseGraphFragment;
import com.silverback.carman.fragments.ExpenseServiceFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.LocationTask;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.dialogs.DateSetDialog;

import java.util.Objects;

/*
 * This activity is largely composed of two viewpagers. The viewpager which is synced w/ the tab
 * is resided in the bottom, containing ExpenseGasFragment, ExpenseServiceFragment, and
 * ExpenseStmtsFragment. The other one is put in the top to hold ExpensePagerFragment which, as a
 * single fragment with multiple pages, shows the recent 5 expense statements of the first
 * 2 tab-synced fragments and a single page of ExpenseGraphFragment of the last tab-synced one, which
 * may extend to multi pages at a later time.
 *
 * Considerable components and resources to load at the same time may cause the top viewpager animation
 * to be slow such that it is preferable to load sequentially. ExpenseTabPagerTask is intiated first to
 * intantiate ExpTabPagerAdapter which creates the fragments to hold. On completing the task, the
 * tab-snyced viewpager is set up with the adapter and synced with the tab. Then, create the top
 * viewpager and the adapter to have the recent expenses and start animating the tab and the viewpager
 * at the top.
 *
 * At the same time, LocationTask is initiated to have the current location, with which GeneralFragment
 * starts StationGasTask to fetch the current station via StationViewModel when the task completes.
 *
 * On the other hand, separate process should be made if the activity gets started by tabbing the
 * geofence notification. In particular, be careful of the notification that contains the intent of
 * calling ExpenseServiceFragment. Must add tabPager.setCurrentItem() when and only when the expense
 * viewpager is prepared. Otherwise, it makes an error b/c the expense view in ExpenseServiceFragment
 * may be null.
 */

public class ExpenseActivity extends BaseActivity {//implements AppBarLayout.OnOffsetChangedListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseActivity.class);

    // height: the top viewpager height of eaach bottm viewpager page.
    public enum Category {
        GAS(130), SVC(110), STAT(190);
        final int height;
        Category(int height) {this.height = height;}
        int getHeight() {return height;}
    }

    //public enum ExpenseEnum { TotalExpense, GasExpense, SvcExpense }

    private enum AppbarState { Collapsed, Expanded, Idle }

    //private static final int STATE_COLLAPSED = 0;
    //private static final int STATE_EXPANDED = 1;
    //private static final int STATE_IDLE = 2;

    private ActivityExpenseBinding binding;
    private ExpensePagerAdapter pagerAdapter;
    private ExpenseGraphFragment expenseGraphFragment;
    private NumberPadDialog numPad;
    private AlertDialog alertDialog;

    private ViewPager2 recentExpensePager;
    private MenuItem menuSave;
    private LocationTask locationTask;
    private StationGasTask stationGasTask;
    //private LocationViewModel locationModel;

    // Fields
    private int appbarOffset;
    private int geofenceCategory;
    private int currentPage;
    private String userId;
    //private int autoId;

    //private String userName;
    private String title, autoName, pageTitle;
    private int totalMileage;
    private String fuelType;
    private boolean isGeofencing;
    private boolean isCollapsed;
    private int prevHeight = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExpenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbarExpense);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);

        title = getString(R.string.exp_toolbar_title);
        pageTitle = getString(R.string.exp_title_gas);
        log.i("autoId in ExpenseActivity: %s", autoId);

        /*
        if(getIntent() != null) {
            //autoId = getIntent().getIntExtra("autoId", 0);
            autoName = getIntent().getStringExtra("autoName");
            totalMileage = getIntent().getIntExtra("totalMileage", -1);
        }
         */
        // autoId defined in BaseActivity.
        autoName = mRoom.settingPreferenceModel().getAutoName(autoId);
        totalMileage = mRoom.settingPreferenceModel().getTotalMileage(autoId);
        /*
        mRoom.settingPreferenceModel().loadPreference(autoId).observe(this, pref -> {
            autoName = pref.autoName;
            totalMileage = pref.totalMileage;
        });
        */
        //pagerAdapter = new ExpensePagerAdapter(getSupportFragmentManager(), getLifecycle());
        //recentAdapter = new ExpenseRecentAdapter(getSupportFragmentManager(), getLifecycle());
        createTabLayout();
        createExpenseViewPager();

        //binding.appbar.addOnOffsetChangedListener(this);
        binding.appbar.addOnOffsetChangedListener(new AppBarStateChangeListener() {
            @Override
            public void onStateChanged(AppBarLayout appBarLayout, AppbarState state) {
                setToolbarTitleIcon(state);
            }
        });

        //expenseGraphFragment = new ExpenseGraphFragment();
        numPad = new NumberPadDialog();
        //numPad = NumberPadDialog.getInstance();
        //locationModel = new ViewModelProvider(this).get(LocationViewModel.class);

        // Check if the activity gets started by clicking the notification.
        String action = getIntent().getAction();
        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            isGeofencing = getIntent().getBooleanExtra(Constants.GEOFENCE_NOTI, false);
            geofenceCategory = getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);
        } //else locationTask = ThreadManager.fetchLocationTask(this, locationModel);
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.pagerTabFragment.unregisterOnPageChangeCallback(addPageChangeCallback());
        if(alertDialog != null) alertDialog.dismiss();
        if(locationTask != null) locationTask = null;
        if(stationGasTask != null) stationGasTask = null;
    }

    @Override
    public void onStop(){
        super.onStop();
        binding = null;
        if(numPad != null) numPad = null;
    }


    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.options_expense, menu);
        menuSave = menu.findItem(R.menu.options_expense);
        return true;
        //return super.onCreateOptionsMenu(menu); // default: false
    }
    // Modify the options menu based on events that occur during the activity lifecycle.
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menuSave = menu.findItem(R.id.save_expense);
        menuSave.setVisible(currentPage != Category.STAT.ordinal());
        return true;
    }
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if(item.getItemId() == android.R.id.home) {
            if(isGeofencing) {
                Intent mainIntent = new Intent(this, IntroActivity.class);
                mainIntent.putExtra("isGeofencing", true);
                startActivity(mainIntent);
                return true;

            } else {
                if(currentPage == Category.STAT.ordinal()) {
                    log.i("current page: stat");
                    return false;
                } else {
                    log.i("current page is not stat");
                    finish();
                    return true;
                }
            }


            /*
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setCancelable(false).setMessage("Do you want to save your data?")
                    .setPositiveButton(R.string.btn_confirm, (dialog, which) -> saveExpenseData())
                    .setNegativeButton(R.string.btn_cancel, (dialog, which) -> finish());
            alertDialog = builder.create();
            alertDialog.show();
             */

        } else if(item.getItemId() == R.id.save_expense) {
            saveExpenseData();
            return false;

        } else return super.onOptionsItemSelected(item);
    }

    // Implement AppBarLayout.OnOffsetChangeListener
    /*
    @Override
    public void onOffsetChanged(AppBarLayout appBarLayout, int scroll) {
        log.i("scroll: %s", scroll);
        binding.appbar.post(() -> {
            if(isCollapsed && Math.abs(scroll) == 0) {
                binding.toolbarExpense.setTitle(title);
                binding.toolbarExpense.setSubtitle(autoName);
                //Objects.requireNonNull(getSupportActionBar()).setTitle(getString(R.string.exp_toolbar_title));
                isCollapsed = false;
            } else if(Math.abs(scroll) == binding.appbar.getTotalScrollRange()) {
                //Objects.requireNonNull(getSupportActionBar()).setTitle(pageTitle);
                binding.toolbarExpense.setTitle(pageTitle);
                isCollapsed = true;
            }
        });

        // Fade the topFrame accroding to the scrolling of the AppBarLayout
        //setBackgroundOpacity(appBar.getTotalScrollRange(), scroll); //fade the app
        if(binding.appbar.getTotalScrollRange() != 0) {
            float bgAlpha = (float)((100 + (scroll * 100 / binding.appbar.getTotalScrollRange())) * 0.01);
            binding.topFrame.setAlpha(bgAlpha);
        }
    }
     */

    private abstract class AppBarStateChangeListener implements AppBarLayout.OnOffsetChangedListener {
        abstract void onStateChanged(AppBarLayout appBarLayout, AppbarState state);
        AppbarState mCurrentState = AppbarState.Idle;

        @Override
        public final void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
            binding.appbar.post(() -> {
                if (verticalOffset == 0) {
                    if(mCurrentState != AppbarState.Expanded) onStateChanged(appBarLayout, AppbarState.Expanded);
                    mCurrentState = AppbarState.Expanded;

                } else if (Math.abs(verticalOffset) >= appBarLayout.getTotalScrollRange()) {
                    if (mCurrentState != AppbarState.Collapsed) onStateChanged(appBarLayout, AppbarState.Collapsed);
                    mCurrentState = AppbarState.Collapsed;

                } else {
                    if(mCurrentState != AppbarState.Idle) onStateChanged(appBarLayout, AppbarState.Idle);
                    mCurrentState = AppbarState.Idle;
                }
            });
        }
    }

    private void setToolbarTitleIcon(AppbarState state) {
        switch(state) {
            case Expanded:
                binding.toolbarExpense.setTitle(title);
                binding.toolbarExpense.setSubtitle(autoName);
                break;
            case Collapsed:
                binding.toolbarExpense.setTitle(pageTitle);
                break;
        }

    }


    // ViewPager2 contains OnPageChangeCallback as an abstract class. OnPageChangeCallback of
    // ViewPager was interface which is required to implement onPageSelected, onPageScrollStateChanged,
    // and onPageScrolled.
    private ViewPager2.OnPageChangeCallback addPageChangeCallback() {
        return new ViewPager2.OnPageChangeCallback() {
            /*
            int state;// 0 -> idle, 1 -> dragging 2 -> settling
            @Override
            public void onPageScrollStateChanged(int state) {
                super.onPageScrollStateChanged(state);
                this.state = state;
            }
             */
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                currentPage = position;
                if(binding.topframeExpense.getChildCount() > 0){
                    binding.topframeExpense.removeAllViews();
                }

                invalidateOptionsMenu();
                binding.appbar.setExpanded(true, true);
                binding.topframePage.setVisibility(View.VISIBLE);

                Category category = Category.values()[position];
                switch (category) {
                    case GAS:
                        log.i("page change callback");
                        pageTitle = getString(R.string.exp_title_gas);
                        // set the top viewpager page to the first each time the bottom viewpager
                        // changes
                        recentExpensePager.setCurrentItem(0);
                        //pagerAdapter.notifyItemChanged(GAS);

                        binding.topframeExpense.addView(recentExpensePager);
                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();
                        break;

                    case SVC:
                        pageTitle = getString(R.string.exp_title_service);

                        recentExpensePager.setCurrentItem(0);
                        binding.topframeExpense.addView(recentExpensePager);
                        //pagerAdapter.notifyItemChanged(SVC);

                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();
                        break;

                    case STAT:
                        // requestLayout() improperly called by android.widget.FrameLayout
                        // {cf1ae53 V.E...... ......ID 0,0-1080,0 #7f09032e app:id/topframe_expense}
                        // during layout: running second layout pass
                        pageTitle = getString(R.string.exp_title_stat);
                        menuSave.setVisible(false);
                        binding.topframePage.setVisibility(View.GONE);

                        //expenseGraphFragment = new ExpenseGraphFragment();
                        Bundle args = new Bundle();
                        args.putInt("autoId", autoId);
                        getSupportFragmentManager().beginTransaction()
                                .replace(R.id.topframe_expense, ExpenseGraphFragment.class, args)
                                .commit();

                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();
                        break;
                }
            }
        };
    }

    private void createTabLayout() {
        pagerAdapter = new ExpensePagerAdapter(getSupportFragmentManager(), getLifecycle());
        binding.pagerTabFragment.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
        //binding.pagerTabFragment.setOffscreenPageLimit(1);
        pagerAdapter.setAutoParams(autoId, totalMileage);
        binding.pagerTabFragment.setAdapter(pagerAdapter);
        binding.pagerTabFragment.registerOnPageChangeCallback(addPageChangeCallback());

        String[] titles = getResources().getStringArray(R.array.tab_carman_title);
        Drawable[] icons = {
                AppCompatResources.getDrawable(this, R.drawable.ic_gas),
                AppCompatResources.getDrawable(this, R.drawable.ic_service),
                AppCompatResources.getDrawable(this, R.drawable.ic_stats)
        };

        // A mediator to link TabLayout w/ ViewPager2. TabLayoutMediator listens to ViewPager2
        // OnPageChangeCallback, TabLayout OnTabSelectedListener and RecyclerView AdapterDataObserver.
        new TabLayoutMediator(binding.tabExpense, binding.pagerTabFragment, true, true, (tab, pos) -> {
            tab.setText(titles[pos]);
            tab.setIcon(icons[pos]);
        }).attach();

        animSlideTabLayout();
    }

    // Add the viewpager in the top framelayout.
    private void createExpenseViewPager() {
        recentExpensePager = new ViewPager2(this);
        ExpenseRecentAdapter recentAdapter = new ExpenseRecentAdapter(
                getSupportFragmentManager(), getLifecycle()
        );
        recentAdapter.setAutoId(autoId);
        recentExpensePager.setAdapter(recentAdapter);
        new TabLayoutMediator(binding.topframePage, recentExpensePager, true, true,
                (tab, pos) -> {}).attach();
    }

    // Animate TabLayout and the tap-syned viewpager sequentially. As the animation completes,
    // the top viewpager is set up with ExpRecntPagerAdapter and add the viewpager to the frame and
    // start LocationTask.
    private void animSlideTabLayout() {
        float tbHeight = getActionbarHeight();
        AnimatorSet animSet = new AnimatorSet();
        ObjectAnimator animTab = ObjectAnimator.ofFloat(binding.tabExpense, "translationY", tbHeight);
        ObjectAnimator animFrame = ObjectAnimator.ofFloat(binding.topFrame, "translationY", tbHeight);
        animTab.setDuration(1000);
        animFrame.setDuration(1000);
        animSet.play(animTab).before(animFrame);

        // In case the app gets inititated by Geofence notification, ServiceFragMent must be set to
        // the current page only after the topframe viewpager has added. Otherwise, an error occurs
        // for the reason of no child view in the viewpager.
        animSet.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator animator) {
                super.onAnimationEnd(animator);
                if(isGeofencing && geofenceCategory == SVC) {
                    binding.pagerTabFragment.setCurrentItem(geofenceCategory);
                }
                // Check if the location permission is granted first then fetch the current location.
                /*
                final String perm = Manifest.permission.ACCESS_FINE_LOCATION;
                int permGranted = ContextCompat.checkSelfPermission(ExpenseActivity.this, perm);
                if(permGranted == PackageManager.PERMISSION_GRANTED) {
                    locationTask = ThreadManager.fetchLocationTask(ExpenseActivity.this, locationModel);
                }
                */

                // Fetch the current loaction and visiting gas station based on it only after this
                // animation ends to lessen the main thread load.
                //fetchCurrentStation(ExpenseActivity.this);
            }
        });
        animSet.start();
    }

    // Scale down or up the height of the viewpager container based on the content length in the
    // viewpager
    private void animSlideTopFrame(int oldY, int newY) {
        // Convert the dp unit to pixels
        ViewGroup.LayoutParams params = binding.topframeExpense.getLayoutParams();
        int prevHeight = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                oldY, getResources().getDisplayMetrics());
        int newHeight = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                newY, getResources().getDisplayMetrics());

        // Animate to slide the top frame down to the measured height.
        ValueAnimator anim = ValueAnimator.ofInt(prevHeight, newHeight);
        anim.setDuration(1000);
        anim.start();

        anim.addUpdateListener(valueAnimator -> {
            params.height = (int)valueAnimator.getAnimatedValue();
            binding.topframeExpense.setLayoutParams(params);

        });
    }

    // DefaultParams: fuelCode, radius to locate, sorting radius
    public final String[] getNearStationParams() {
        String[] defaultParams = new String[3];
        defaultParams[0] = mSettings.getString(Constants.FUEL, "B027");
        defaultParams[1] = mSettings.getString(Constants.SEARCHING_RADIUS, "2500");
        defaultParams[2] = mSettings.getString(Constants.ORDER, "2");

        return defaultParams;
    }

    // Once a current location is fetched, get the current gas station based on it. This method
    // will be referenced in ExpenseServiceFragment in the ViewCreate lifecycle.
    /*
    private void fetchCurrentStation(LifecycleOwner lifeCycleOwner) {
        locationModel.getLocation().observe(lifeCycleOwner, location -> {
            if(location == null) return;
            if (mPrevLocation == null || location.distanceTo(mPrevLocation) > Constants.UPDATE_DISTANCE) {
                mPrevLocation = location;
                String[] defaults = getNearStationParams();
                defaults[1] = Constants.MIN_RADIUS;
                StationViewModel stnListModel = new ViewModelProvider(this).get(StationViewModel.class);
                stationGasTask = ThreadManager.startGasStationTask(stnListModel, location, defaults);
            }
        });
    }

     */

    // Implement change time button onClickListener
    public void setCustomTime(View view) {
        DialogFragment datePickerFragment = new DateSetDialog();
        datePickerFragment.show(getSupportFragmentManager(), "datePicker");
    }

    // Pop up the number pad which is invoked in ExpenseGasFragment and ExpenseServiceFragment
    // in common and defined in each xml layou files as onClick.
    /*
    public void showNumPad(View view) {
        // return true if the fragment is currently added to its activity, preventing the click event
        // from repeating.
        if(numPad.isAdded()) return;

        Bundle args = new Bundle();
        String value = ((TextView)view).getText().toString();
        args.putInt("viewId", view.getId());
        args.putString("initValue", value);
        numPad.setArguments(args);
        numPad.show(getSupportFragmentManager(), "numberPad");
    }

     */

    public void showNumberPad(Object obj, FragmentManager fm, View view, String title, String type) {
        //numPad = NumberPadDialog.getInstance();
        numPad = new NumberPadDialog();
        if (numPad.isAdded()) return;

        Bundle args = new Bundle();
        String value =((TextView)view).getText().toString();
        args.putInt("viewId", view.getId());
        args.putString("initValue", value);
        args.putString("title", title);
        args.putString("type", type);

        numPad.setArguments(args);

        fm.setFragmentResultListener("reqNumPad", this, (req, res) -> {
            int number = res.getInt("number");
            ((TextView)view).setText(df.format(number));
            if(type.equals("distance")) return;

            if(obj instanceof ExpenseGasFragment) {
                ((ExpenseGasFragment)obj).calculateGasAmount();

            } else if(obj instanceof ExpenseServiceFragment) {
                ((ExpenseServiceFragment)obj).setTotalServicePayment(number);

            } else if(obj instanceof ExpenseStmtsDialog) {
                log.i("view id: %s", view.getId());
                ((ExpenseStmtsDialog)obj).setGasTotalPayment(view, number);

            } else if(obj instanceof ExpenseStmtsDialog.ServicedItemListAdapter) {
                ((ExpenseStmtsDialog.ServicedItemListAdapter)obj).setServicedItemPayment(title, number);
            }

        });

        numPad.show(fm, numPad.getTag());
    }



    // Save the expense data in the Room based on which framgnet the activity contains. The data
    // should be uploaded to Firestore at the same time only if the user is logged in. The method
    // to save data is defined in each fragment.
    private void saveExpenseData() {
        int totalExpense = 0;

        Fragment fragment = pagerAdapter.getCurrentFragment(currentPage);
        if(fragment instanceof ExpenseGasFragment) {
            totalExpense = ((ExpenseGasFragment)fragment).saveGasData(userId, autoId);
        } else if(fragment instanceof ExpenseServiceFragment) {
            totalExpense = ((ExpenseServiceFragment)fragment).saveServiceData(autoId);
        }

        if(totalExpense > 0) {
            if(isGeofencing) {
                Intent restartIntent = new Intent(this, IntroActivity.class);
                restartIntent.putExtra("isGeofencing", true);
                startActivity(restartIntent);
            } else {
                Intent resultIntent = new Intent();
                resultIntent.putExtra("expense", totalExpense);
                setResult(Constants.REQUEST_MAIN_EXPENSE_TOTAL, resultIntent);
            }

            finish();
        }
    }
}
