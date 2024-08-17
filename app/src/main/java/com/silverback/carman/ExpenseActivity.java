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
import android.view.ViewTreeObserver;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.silverback.carman.adapters.ExpensePagerAdapter;
import com.silverback.carman.adapters.ExpenseRecentAdapter;
import com.silverback.carman.databinding.ActivityExpenseBinding;
import com.silverback.carman.dialogs.DateSetDialog;
import com.silverback.carman.dialogs.ExpenseStmtsDialog;
import com.silverback.carman.dialogs.MemoPadDialog;
import com.silverback.carman.dialogs.NumberPadDialog;
import com.silverback.carman.fragments.ExpenseGasFragment;
import com.silverback.carman.fragments.ExpenseGraphFragment;
import com.silverback.carman.fragments.ExpenseServiceFragment;
import com.silverback.carman.threads.StationGasTask;
import com.silverback.carman.utils.Constants;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Objects;

public class ExpenseActivity extends BaseActivity {

    private static final String ExpenseAdUnit_gas = "ca-app-pub-4869618282845186/7389440126";
    private static final String ExpenseAdUnit_svc = "ca-app-pub-4869618282845186/4069798751";
    private static final String ExpenseAdUnit_stmt = "ca-app-pub-4869618282845186/9462173346";


    public enum Category {
        GAS(140), SVC(120), STAT(200);
        final int height;
        Category(int height) {this.height = height;}
        int getHeight() { return height; }
    }

    private enum AppbarState { Collapsed, Expanded, Idle }

    private ActivityExpenseBinding binding;
    private ExpensePagerAdapter pagerAdapter;
    private NumberPadDialog numPad;
    private MemoPadDialog memoPad;

    private ViewPager2 recentExpensePager;
    private MenuItem menuSave;
    private StationGasTask stationGasTask;

    private int geofenceCategory;
    private int currentPage;

    private String title, autoName, pageTitle;
    private int totalMileage;
    private boolean isGeofencing;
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

        autoName = mRoom.settingPreferenceModel().getAutoName(autoId);
        totalMileage = mRoom.settingPreferenceModel().getTotalMileage(autoId);

        String action = getIntent().getAction();
        if(action != null && action.equals(Constants.GEOFENCE_NOTI)) {
            isGeofencing = getIntent().getBooleanExtra(Constants.GEOFENCE_NOTI, false);
            geofenceCategory = getIntent().getIntExtra(Constants.GEO_CATEGORY, -1);
        }

        createTabLayout();
        createExpenseViewPager();

        binding.appbar.addOnOffsetChangedListener(new AppBarStateChangeListener() {
            @Override
            public void onStateChanged(AppBarLayout appBarLayout, AppbarState state) {
                setToolbarTitleIcon(state);
            }
        });

        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        int adHeight = binding.frameAdExpense.getHeight();
                        if(adHeight > 0) {
                            setViewPagerMargin(binding.pagerTabFragment, adHeight);
                            binding.getRoot().getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        }
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.pagerTabFragment.unregisterOnPageChangeCallback(addPageChangeCallback());

        if(stationGasTask != null) stationGasTask = null;
        if(numPad != null) numPad = null;
        if(memoPad != null) memoPad = null;
    }

    @Override
    public void onStop(){
        super.onStop();
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.options_expense, menu);
        menuSave = menu.findItem(R.menu.options_expense);
        return true;
    }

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
                Intent introIntent = new Intent(this, IntroActivity.class);
                introIntent.putExtra("restart", true);
                startActivity(introIntent);
                return true;
            } else {
                if(currentPage == Category.STAT.ordinal()) return false;
                else {
                    finish();
                    return true;
                }
            }
        } else if(item.getItemId() == R.id.save_expense) {
            saveExpenseData();
            return false;
        } else return super.onOptionsItemSelected(item);
    }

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
        switch (state) {
            case Expanded -> {
                binding.toolbarExpense.setTitle(title);
                binding.toolbarExpense.setSubtitle(autoName);
            }
            case Collapsed -> binding.toolbarExpense.setTitle(pageTitle);
        }

    }

    private ViewPager2.OnPageChangeCallback addPageChangeCallback() {
        return new ViewPager2.OnPageChangeCallback() {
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
                    case GAS -> {
                        pageTitle = getString(R.string.exp_title_gas);
                        recentExpensePager.setCurrentItem(0);
                        binding.topframeExpense.addView(recentExpensePager);
                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();

                        setViewPagerAd(ExpenseAdUnit_gas);
                    }

                    case SVC -> {
                        pageTitle = getString(R.string.exp_title_service);
                        recentExpensePager.setCurrentItem(0);
                        binding.topframeExpense.addView(recentExpensePager);
                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();

                        setViewPagerAd(ExpenseAdUnit_svc);
                    }

                    case STAT -> {
                        pageTitle = getString(R.string.exp_title_stat);
                        menuSave.setVisible(false);
                        binding.topframePage.setVisibility(View.GONE);
                        Bundle args = new Bundle();
                        args.putInt("autoId", autoId);
                        getSupportFragmentManager().beginTransaction()
                                .replace(R.id.topframe_expense, ExpenseGraphFragment.class, args)
                                .commit();
                        animSlideTopFrame(prevHeight, category.getHeight());
                        prevHeight = category.getHeight();

                        setViewPagerAd(ExpenseAdUnit_stmt);
                    }
                }
            }
        };
    }

    private void setViewPagerAd(String adUnit) {
        AdView adView = new AdView(this);
        adView.setAdUnitId(adUnit);
        AdSize adSize = new AdSize(AdSize.FULL_WIDTH, 50);
        adView.setAdSize(adSize);
        binding.frameAdExpense.removeAllViews();
        binding.frameAdExpense.addView(adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    private void setViewPagerMargin(ViewPager2 vp, int margin) {
        CoordinatorLayout.LayoutParams params = (CoordinatorLayout.LayoutParams)vp.getLayoutParams();
        params.bottomMargin = margin;
        vp.setLayoutParams(params);
    }

    private void createTabLayout() {
        pagerAdapter = new ExpensePagerAdapter(getSupportFragmentManager(), getLifecycle());
        binding.pagerTabFragment.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
        pagerAdapter.setAutoParams(autoId, totalMileage);
        binding.pagerTabFragment.setAdapter(pagerAdapter);
        binding.pagerTabFragment.registerOnPageChangeCallback(addPageChangeCallback());

        String[] titles = getResources().getStringArray(R.array.tab_carman_title);
        Drawable[] icons = {
                AppCompatResources.getDrawable(this, R.drawable.ic_gas),
                AppCompatResources.getDrawable(this, R.drawable.ic_service),
                AppCompatResources.getDrawable(this, R.drawable.ic_stats)
        };

        new TabLayoutMediator(binding.tabExpense, binding.pagerTabFragment, true, true, (tab, pos) -> {
            tab.setText(titles[pos]);
            tab.setIcon(icons[pos]);
        }).attach();

        animSlideTabLayout();
    }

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

    private void animSlideTabLayout() {
        float tabHeight = getActionbarHeight();
        AnimatorSet animSet = new AnimatorSet();
        ObjectAnimator animTab = ObjectAnimator.ofFloat(binding.tabExpense, "translationY", tabHeight);
        ObjectAnimator animFrame = ObjectAnimator.ofFloat(binding.topFrame, "translationY", tabHeight);
        animTab.setDuration(1000);
        animFrame.setDuration(1000);
        animSet.play(animTab).before(animFrame);

        animSet.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator animator) {
                super.onAnimationEnd(animator);
                if(isGeofencing && geofenceCategory == SVC) {
                    binding.pagerTabFragment.setCurrentItem(geofenceCategory);
                }
            }
        });

        animSet.start();
    }


    private void animSlideTopFrame(int oldY, int newY) {
        float fontScale = getResources().getConfiguration().fontScale;

        ViewGroup.LayoutParams params = binding.topframeExpense.getLayoutParams();
        int prevHeight = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                oldY, getResources().getDisplayMetrics());
        int newHeight = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                newY, getResources().getDisplayMetrics());
        int offset = (currentPage != Category.STAT.ordinal())?(int)(newHeight * fontScale):newHeight;

        ValueAnimator anim = ValueAnimator.ofInt(prevHeight, offset);
        anim.setDuration(1000);
        anim.start();

        anim.addUpdateListener(valueAnimator -> {
            params.height = (int)valueAnimator.getAnimatedValue();
            binding.topframeExpense.setLayoutParams(params);

        });
    }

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
                setResult(Constants.REQ_MAIN_EXPENSE_TOTAL, resultIntent);
            }

            finish();
        }
    }

    public final String[] getNearStationParams() {
        String[] defaultParams = new String[3];
        defaultParams[0] = mSettings.getString(Constants.FUEL, "B027");
        defaultParams[1] = mSettings.getString(Constants.GAS_SEARCH_RADIUS, "2500");
        defaultParams[2] = mSettings.getString(Constants.ORDER, "2");

        return defaultParams;
    }

    public void setCustomTime(View view) {
        DialogFragment datePickerFragment = new DateSetDialog();
        datePickerFragment.show(getSupportFragmentManager(), "datePicker");
    }

    public void showNumberPad(Object obj, FragmentManager fm, View view, String title, String type) {
        numPad = new NumberPadDialog();
        if (numPad.isAdded()) return;

        if(df == null) {
            df = (DecimalFormat) NumberFormat.getInstance();
            df.applyPattern("#,###");
        }

        Bundle args = new Bundle();
        String value =((TextView)view).getText().toString();
        args.putInt("viewId", view.getId());
        args.putString("initValue", value);
        args.putString("title", title);
        args.putString("type", type);
        numPad.setArguments(args);
        numPad.show(fm, numPad.getTag());

        fm.setFragmentResultListener("numpad", this, (req, res) -> {
            int number = res.getInt("number");
            ((TextView)view).setText(df.format(number));
            if(type.equals("distance")) return;

            if(obj instanceof ExpenseGasFragment) {
                ((ExpenseGasFragment)obj).calculateGasAmount();
            } else if(obj instanceof ExpenseServiceFragment) {
                ((ExpenseServiceFragment)obj).setTotalServicePayment(number);
            } else if(obj instanceof ExpenseStmtsDialog) {
                ((ExpenseStmtsDialog) obj).setGasTotalPayment(view, number);
            } else if(obj instanceof ExpenseStmtsDialog.ServicedItemListAdapter) {
                ((ExpenseStmtsDialog.ServicedItemListAdapter)obj).setServicedItemPayment(title, number);
            }
        });
    }
    
    public void showMemoPad(FragmentManager fm, View view, String itemName, int maxLength) {
        if(memoPad == null) memoPad = MemoPadDialog.getInstance();
        if(memoPad.isAdded()) return;

        Bundle args = new Bundle();
        args.putString("title", itemName);
        args.putString("memo", ((TextView)view).getText().toString());
        args.putInt("maxLength", maxLength);
        memoPad.setArguments(args);
        memoPad.show(fm, memoPad.getTag());
    }
}
