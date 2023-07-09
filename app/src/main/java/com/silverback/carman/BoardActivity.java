/*
 * Copyright (C) 2012 The Carman Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.silverback.carman;

import android.Manifest;
import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.adapters.BoardPagerAdapter;
import com.silverback.carman.databinding.ActivityBoardBinding;
import com.silverback.carman.fragments.BoardEditFragment;
import com.silverback.carman.fragments.BoardPagerFragment;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.fragments.BoardWriteFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/*
 * This activity is mainly composed of a framelayout that alternatively contains either a viewpager
 * or the fragments to edit or write a post.
 *
 * The viewpager has fragments statically created for categorized posting board and controlled by
 * BoardPagerAdapter which extends FragmentStateAdapter.
 *
 * The fragment to write a post(BoardWriteFragment) comes in when clicking the fab, replacing the
 * viewpager defined in the activity. The fragment to edit a post(BoardEditFragment) replaces the
 * viewpager in the same way when clicking the edit button.  The edit button menu turns visible
 * in the toolbar as long as the fragment for reading a post(BoardReadFragment) pops up and the
 * post is owned by the user.
 *
 * Communications b/w the fragments are mostly made with ViewModel(FramentSharedModel), some cases
 * use interfaces, though.
 *
 * As far as the autoclub page is concenred, OnAutoFilterCheckBoxListener passes any change of the
 * checkbox values to BoardPagerFragment for making dynamic query of posts based on it.
 *
 * OnEditModeListener defined in BoardReadFragment notifies that the user chooses the edit button
 * to open BoardEditFragment.
 *
 * The toolbar menu should be basically handled in the parent activity but may be controlled by
 * each fragment. Thus, the return boolean value in OnOptionsItemSelected() depends on whether the
 * menu proceed(false) or consume(true). MenuHost and MenuProvider should be applied instead of
 * using setHasOptionsMenu(true)
 */

public class BoardActivity extends BaseActivity implements
        View.OnClickListener,
        CheckBox.OnCheckedChangeListener,
        //BoardPagerFragment.OnFirstQueryListener,
        AppBarLayout.OnOffsetChangedListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardActivity.class);



    public enum PostingBoard { RECENT, POPULAR, AUTOCLUB, NOTI }
    public enum PostViewType { POST, AD, NOTI }
    public enum Media { GALLEARY, CAMERA, NO_IMAGE }
    public enum AutoFilter { AUTOMAKER, MODELNAME, ENGINETYPE, AUTOYEAR }

    public static final int CONTENT_VIEW_TYPE = 0;
    public static final int AD_VIEW_TYPE = 1;
    //public static final int AD_POSITION = 2;

    public static final int NUM_BOARD_PAGES = 4;
    public static final int PAGINATION = 20;
    public static final int PAGING_COMMENT = 3;
    public static final int PAGING_REPLY = 3;


    private FirebaseFirestore firestore;
    private ActivityBoardBinding binding;
    private BoardPagerAdapter pagerAdapter;
    private BoardWriteFragment writePostFragment;
    private ActionBar actionBar;
    private Menu menu;
    private TextView tvAutoFilterMessage;

    // Fields
    private JSONArray jsonAutoArray;
    private List<CheckBox> chkboxList;
    private ArrayList<String> cbAutoFilter;//having checkbox values for working as autofilter.
    //private boolean isGeneral; //check if a post should be uploaded to the general or just auto.
    private String jsonAutoFilter; //auto data saved in SharedPreferences as JSON String.
    private SpannableStringBuilder clubTitle;
    private boolean isLocked, isReadMode;
    private int postingPage;
    private Uri photoUri;


    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::getSettingResultBack);
    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::getAttachedImageUri);
    private final ActivityResultLauncher<Uri> mTakePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), this::getCameraImage);
    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::requestPermCallback);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBoardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Wneh clicking a posting title in MainActivity, add BoardReadFragment to show its content,
        // then back to MainActivity.
        if(getIntent().getBooleanExtra("isReadMode", false)) {
            BoardReadFragment readPostFragment = new BoardReadFragment();
            Bundle bundle = getIntent().getExtras();
            readPostFragment.setArguments(bundle);
            getSupportFragmentManager().beginTransaction().setReorderingAllowed(true)
                    .add(android.R.id.content, readPostFragment)
                    //.addToBackStack(null)
                    .commit();
            // Update the field of "cnt_view" increasing the number.
            //DocumentReference docref = snapshot.getReference();
            //addViewCount(snapshot.getReference(), position);
            return;
        }

        setSupportActionBar(binding.boardToolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setTitle(getString(R.string.board_general_title));
        actionBar.setDisplayHomeAsUpEnabled(true);

        // chkboxList is created by whether the autodata is set. cbAutoFilter is created by whether
        // each checkbox item is checked.
        firestore = FirebaseFirestore.getInstance();
        chkboxList = new ArrayList<>();
        cbAutoFilter = new ArrayList<>();
        postingPage = PostingBoard.RECENT.ordinal();


        // ViewPager2
        pagerAdapter = new BoardPagerAdapter(getSupportFragmentManager(), getLifecycle(), userId, cbAutoFilter);
        // Set the default DEFAULT_OFFSCREEN_PAGES = 0 for this class to prevent preloading.
        binding.boardPager.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
        //binding.boardPager.setOffscreenPageLimit(3);
        binding.boardPager.setAdapter(pagerAdapter);
        //binding.boardPager.setVisibility(View.GONE);//show progressbar unitl the query completes.
        binding.boardPager.registerOnPageChangeCallback(pagerCallback);

        // The autoId starts with 0 up to the max auto number and is defined in BaseActivity, not here.
        // Then, load the auto data to create the auto filter.
        if(autoId >= 0) {
            mRoom.settingPreferenceModel().loadAutoInfo(autoId).observe(this, autoData -> {
                log.i("load autoinfo:%s", autoData);
                jsonAutoFilter = autoData;
                createAutoFilter(jsonAutoFilter);
                //postingPage = PostingBoard.AUTOCLUB.ordinal();
                //binding.boardPager.registerOnPageChangeCallback(pagerCallback);
            });
        }

        // Intent extra sent from MainActivity when clicking the board icons such as noti, recent
        // and autoclub icon makes the viewpager directly move to the corresponding page.
        int page = getIntent().getIntExtra("category", 0);
        if(page == PostingBoard.AUTOCLUB.ordinal()) {
            binding.boardPager.setCurrentItem(page);
           // pagerCallback.onPageSelected(page);
        } //else pagerCallback.onPageSelected(postingPage);


        // TabLayoutMediator which interconnects TabLayout and ViewPager2
        List<String> titles = Arrays.asList(getResources().getStringArray(R.array.board_tab_title));
        new TabLayoutMediator(binding.tabBoard, binding.boardPager, (tab, position) ->
            tab.setText(titles.get(position))
        ).attach();

        // FAB tapping creates BoardWriteFragment in the framelayout
        binding.fabBoardWrite.setSize(FloatingActionButton.SIZE_AUTO);
        binding.fabBoardWrite.setOnClickListener(this);
    }

    // Should be defined for the autofilter to property work as long as the activity is resumed
    // by onActivityResult callback.
    @Override
    public void onResume() {
        super.onResume();
    }
    @Override
    public void onPause() {
        super.onPause();
    }
    @Override
    public void onDestroy() {
        super.onDestroy();
        binding.boardPager.unregisterOnPageChangeCallback(pagerCallback);
    }

    /*
     * On Android 3.0 and higher, the options menu is considered to always be open when menu items
     * are presented in the appbar. When an event occurs and you want to make a menu update,
     * you must call invalidateOptionsMenu() to request that the system call onPrepareOptionsMenu().
     *
     * What's difference b/w return true and super.onCreateOptionsMenu(menu) is, if true, no menu
     * items are able to be set in the child.
     */

    // If your Activity's onOptionsItemSelected method returns true, the call is consumed in the
    // activity and fragment's onOptionsItemSelected is not called. So, return false in your Activity
    // onOptionsItemSelected method or parent class implementation via super.onOptionsItemSelected
    // call (default implementation returns false).
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        this.menu = menu;
        getMenuInflater().inflate(R.menu.board_options, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else return super.onOptionsItemSelected(item);
    }

    // Implement the abstract class of ViewPager2.OnPageChangeCallback, which has replaced the previous
    // interface type.
    private final ViewPager2.OnPageChangeCallback pagerCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            super.onPageSelected(position);
            //binding.fabBoardWrite.setVisibility(View.VISIBLE);
            postingPage = position;

            switch(PostingBoard.values()[position]) {
                case RECENT: case POPULAR:
                    animAutoFilter(false);
                    final String general = getString(R.string.board_general_title);
                    actionBar.setTitle(general);
                    break;

                case AUTOCLUB:
                    log.i("onPageSelected to the autoclub page");
                    animAutoFilter(true);

                    if(cbAutoFilter.size() > 0) {
                        clubTitle = createAutoClubTitle();
                        actionBar.setTitle(clubTitle);
                    } else {
                        final String autoclub = getString(R.string.board_tab_title_autoclub);
                        Objects.requireNonNull(getSupportActionBar()).setTitle(autoclub);
                    }

                    break;

                case NOTI:
                    animAutoFilter(false);
                    binding.fabBoardWrite.setVisibility(View.INVISIBLE);
                    final String noti = getString(R.string.board_tab_title_notification);
                    actionBar.setTitle(noti);
                    //binding.fabBoardWrite.setVisibility(View.GONE);
                    break;
            }
        }
    };

    // Implement AppBarLayout.OnOffsetChangedListener
    @Override
    public void onOffsetChanged(AppBarLayout appBarLayout, int i){}

    // FAB event handler to write a post. Unless the user name is provided, go to SettingActivity
    @Override
    public void onClick(View view) {
        String userName = mSettings.getString(Constants.USER_NAME, null);
        if(TextUtils.isEmpty(userName)) {
            final String msg = getString(R.string.board_msg_username);
            Snackbar snackbar = Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.board_msg_action_setting, v -> {
                Intent intent = new Intent(this, SettingActivity.class);
                intent.putExtra("caller", Constants.REQUEST_BOARD_SETTING_USERNAME);
                activityResultLauncher.launch(intent);
            }).show();
            return;
        }

        // Except the autoclub page, set the current page to the recent board and move back to the
        // board right after a posting has uploaded.
        if(postingPage != PostingBoard.AUTOCLUB.ordinal()) {
            binding.boardPager.setCurrentItem(PostingBoard.RECENT.ordinal());
        }

        //
        writePostFragment = new BoardWriteFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId); // userId defined in BaseActivity
        args.putString("userName", userName);
        args.putInt("page", postingPage);
        if(postingPage == PostingBoard.AUTOCLUB.ordinal()) {
            args.putString("autofilter", jsonAutoFilter);
        }
        writePostFragment.setArguments(args);

        getSupportFragmentManager().beginTransaction()
                .replace(android.R.id.content, writePostFragment)
                //.addToBackStack(null)
                .commit();
    }

    // Implement CheckBox.OnCheckedChangedListener to notify that a checkbox value changes.
    // The values will be used for conditions for querying posts. At the same time, the automodel
    // checkbox state will manage to set the toolbar title.
    @Override
    public void onCheckedChanged(CompoundButton chkbox, boolean isChecked) {
        //final int index = (int)chkbox.getTag();
        if(isChecked) cbAutoFilter.add(chkbox.getText().toString());
        else cbAutoFilter.remove(chkbox.getText().toString());

        // Set the club title in the autoclub as the value changes.
        clubTitle = createAutoClubTitle();
        actionBar.setTitle(clubTitle);

        log.i("autoclub when the filter changed: %s", cbAutoFilter);
        // Query the autoclub posts relying on the checkbox values.
        pagerAdapter.notifyItemChanged(PostingBoard.AUTOCLUB.ordinal(), cbAutoFilter);
    }

    /*
    protected void addTabIconAndTitle(TabLayout tabLayout) {
        List<String> tabTitleList = null;
        List<Drawable> tabIconList = null;
        tabTitleList = Arrays.asList(getResources().getStringArray(R.array.board_tab_title));

//        if(context instanceof ExpenseActivity) {
//            tabTitleList = Arrays.asList(getResources().getStringArray(R.array.tab_carman_title));
//            Drawable[] icons = {
//                    ContextCompat.getDrawable(this, R.drawable.ic_gas),
//                    ContextCompat.getDrawable(this, R.drawable.ic_service),
//                    ContextCompat.getDrawable(this, R.drawable.ic_stats)};
//            tabIconList = Arrays.asList(icons);
//
//        } else if(context instanceof BoardActivity) {
//            tabTitleList = Arrays.asList(getResources().getStringArray(R.array.board_tab_title));
//        }

        for(int i = 0; i < tabLayout.getTabCount(); i++) {
            Objects.requireNonNull(tabLayout.getTabAt(i)).setText(tabTitleList.get(i));
            //Objects.requireNonNull(tabLayout.getTabAt(i)).setIcon(tabIconList.get(i));
        }
    }

     */

    // Slide down the tab as the activity is created.
    public void animTabLayout() {
        //float y = (state)? getActionbarHeight() : 0;
        final float tabHeight = getActionbarHeight();
        ObjectAnimator animTab = ObjectAnimator.ofFloat(binding.tabBoard, "y", tabHeight);
        animTab.setDuration(100);

        animTab.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(@NonNull Animator animator) {}
            @Override
            public void onAnimationEnd(@NonNull Animator animator) {
                binding.boardPager.setVisibility(View.VISIBLE);
                if(postingPage != PostingBoard.RECENT.ordinal()) {
                    binding.boardPager.setCurrentItem(postingPage, false);
                }
            }
            @Override
            public void onAnimationCancel(@NonNull Animator animator) {}
            @Override
            public void onAnimationRepeat(@NonNull Animator animator) {}
        });

        animTab.start();
    }

    /*
     * When BoardPagerFragment is set to page 2 indicating AutoClub, the filter layout that consists
     * menu by clicking the filter button. Clicking the button again or switching the page, it should
     * be switched.
     * @param state: if false, the filter should be visible and vice versa.
     */
    private void animAutoFilter(boolean isAutoClub) {
        float y = (isAutoClub)? getActionbarHeight() : 0;
        ObjectAnimator slideAutoFilter = ObjectAnimator.ofFloat(binding.postScrollHorizontal, "y", y);
        slideAutoFilter.setDuration(500);
        slideAutoFilter.start();
    }

    // Create the toolbar title which depends on which checkbox is checked and is applied only when
    // the viewpager has the auto club page.
    public SpannableStringBuilder createAutoClubTitle() {
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        if(chkboxList.get(1) != null && chkboxList.get(1).isChecked()) {
            ssb.append(chkboxList.get(1).getText()).append(" ").append(chkboxList.get(0).getText());
            for(int i = 2; i < chkboxList.size(); i++) {
                if(chkboxList.get(i).isChecked()) ssb.append(" ").append(chkboxList.get(i).getText());
            }

            int start = cbAutoFilter.get(1).length() + 1;
            int end = ssb.length();
            ssb.setSpan(new RelativeSizeSpan(0.6f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else { ssb.append(chkboxList.get(0).getText());}

        ssb.append(String.format("%4s", getString(R.string.board_filter_club)));
        return ssb;
    }

    // In case that any auto filter that is initially saved as a json string is not set, show the
    // text which contains a clickable span to initiate SettingPrefActivity to set the auto filter.
    private void setNoAutoFilterText() {
        tvAutoFilterMessage = new TextView(this);
        SpannableString ss = new SpannableString(getString(R.string.board_autoclub_set));
        ClickableSpan clickableSpan = new ClickableSpan(){
            @Override
            public void onClick(@NonNull View textView) {
                int requestCode = Constants.REQUEST_BOARD_SETTING_AUTOCLUB;
                Intent intent = new Intent(BoardActivity.this, SettingActivity.class);
                intent.putExtra("caller", requestCode);
                activityResultLauncher.launch(intent);
            }
        };

        ss.setSpan(clickableSpan, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ForegroundColorSpan(Color.RED), 0, 2, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvAutoFilterMessage.setText(ss);

        // Required to make ClickableSpan workable.
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(24);
        tvAutoFilterMessage.setMovementMethod(LinkMovementMethod.getInstance());
        binding.autofilter.addView(tvAutoFilterMessage, params);
    }

    /*
     * Dynamically create checkboxes based on the auto data saved in SharedPreferences as JSONString.
     * If the auto data is empty or null, show the clickable spanned message to ask the user to set
     * auto data in SettingPreferenceActivity.
     *
     * If the the auto data is given, the checkbox list should differ according to which fragment
     * the framelayout contains. BoardWriteFragment adds an extra checkbox for whether a post may
     * read not only in the autoclub but also in the general board.
     *
     * Checked values in the checkbox list are passed to cbAutoFilter in order to be used as a query
     * condition on postings.
     *
     * @param context activity
     * @param json JSONString
     * @param v parent container
     * @throws JSONException may occur while converting JSONString to JSONArray
     */
    public void createAutoFilter(String json) {
        if(TextUtils.isEmpty(json)) {
            log.i("createAutofilter: %s", json);
            setNoAutoFilterText();
            binding.imgbtnLock.setVisibility(View.GONE);
            return;
        }

        if(tvAutoFilterMessage != null) {
            binding.autofilter.removeView(binding.autofilter.getChildAt(2));
        }

        try { jsonAutoArray = new JSONArray(json);}
        catch (JSONException | NullPointerException e) { e.printStackTrace(); }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );

        params.setMarginEnd(10);

        isLocked = mSettings.getBoolean(Constants.AUTOCLUB_LOCK, false);
        switchFilterLockImg(isLocked);
        jsonAutoArray.remove(2);//Exclude the auto type.

        for(int i = 0; i < jsonAutoArray.length(); i++) {
            CheckBox cb = new CheckBox(this);
            cb.setTag(i);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            cb.setTextColor(Color.WHITE);
            chkboxList.add(i, cb);

            // The null item should be replaced w/ the item label.
            if(jsonAutoArray.isNull(i)) {
                switch(AutoFilter.values()[i]) {
                    // The first case shouldn't be applied.
                    case AUTOMAKER:
                        setNoAutoFilterText();
                        binding.imgbtnLock.setVisibility(View.GONE);
                        return;
                    case MODELNAME: cb.setText(R.string.pref_auto_model); break;
                    case ENGINETYPE: cb.setText(R.string.pref_engine_type);break;
                    case AUTOYEAR: cb.setText(R.string.board_filter_year);break;
                }

                cb.setEnabled(false);

            } else {
                cb.setText(jsonAutoArray.optString(i));
                if(i == 0) {
                    cb.setChecked(true);
                    cb.setEnabled(false);
                } else {
                    final String key = Constants.AUTOFILTER + i;
                    boolean b = mSettings.getBoolean(key, false);
                    cb.setChecked(b);
                    if(isLocked) cb.setEnabled(false);
                }
                // Add the checkbox value to the list if it is checked.
                if(cb.isChecked()) cbAutoFilter.add(cb.getText().toString());
                cb.setOnCheckedChangeListener(this);
            }

            binding.autofilter.addView(cb, params);
        }

        // Set the club title based on this autofilter.
        clubTitle = createAutoClubTitle();
        if(postingPage == PostingBoard.AUTOCLUB.ordinal()) actionBar.setTitle(clubTitle);

        //addTabIconAndTitle(binding.tabBoard);
        binding.imgbtnLock.setOnClickListener(imgview -> {
            isLocked = !isLocked;
            mSettings.edit().putBoolean(Constants.AUTOCLUB_LOCK, isLocked).apply();
            switchFilterLockImg(isLocked);

            //Persist each checkbox value in the setting -> refactor: required to save in Room
            for(int i = 1; i < chkboxList.size(); i++) {
                if(isLocked) {
                    chkboxList.get(i).setEnabled(false);
                    String key = Constants.AUTOFILTER + i;
                    mSettings.edit().putBoolean(key, chkboxList.get(i).isChecked()).apply();

                } else chkboxList.get(i).setEnabled(!jsonAutoArray.isNull(i));
            }
        });
    }

    private void switchFilterLockImg(boolean isLocked) {
        int res = (isLocked)? R.drawable.ic_autofilter_lock : R.drawable.ic_autofilter_unlock;
        binding.imgbtnLock.setImageResource(res);
        if(binding.imgbtnLock.getVisibility() == View.GONE) {
            binding.imgbtnLock.setVisibility(View.VISIBLE);
        }
    }

    // Referenced either in BoardWriteFragmnet or in BoardEditFragment and notified of which media
    // (camera or gallery) to select in ImageChooserFragment. According to the selected media,
    // startActivityForResult() defined in the parent activity is invoked and the oil is notified
    // to the activity and it is, in turn, sent back here by calling
    public void chooseImageMedia(int media, View rootView) {
        switch(Media.values()[media]) {
            case GALLEARY:
                mGetContent.launch("image/*");
                break;

            case CAMERA:
                //PermissionCheckUtil perm = PermissionCheckUtil.getInstance();
                permCheckUtil.setPermissionLauncher(permLauncher, null);
                String rationale = getString(R.string.rationale_camera);
                String permission = Manifest.permission.CAMERA;
                permCheckUtil.checkRuntimeSinglePerm(this, permission, rationale, () -> {
                    String fileName = new SimpleDateFormat("yyMMdd_HHmmss", Locale.US).format(new Date());
                    File tmpFile = new File(getCacheDir(), fileName + ".jpg");//new SimpleDateFormat(
                    photoUri = FileProvider.getUriForFile(this, Constants.FILE_IMAGES, tmpFile);
                    mTakePicture.launch(photoUri);
                });
                break;

            default: break;
        }
    }

    public void requestPermCallback(boolean isGranted) {
        log.i("Camera Permission : %s", isGranted);
        if(!isGranted) {
            log.i("camera perm required. Move to the permission setting page");
        }
    }

    // ActivityResultCallback for ActivityResultContracts.GetContent()
    public void getAttachedImageUri(Uri uri) {
        Fragment fragment = getSupportFragmentManager().findFragmentById(android.R.id.content);
        if(fragment instanceof BoardWriteFragment) {
            writePostFragment.addImageThumbnail(uri);
        } else if(fragment instanceof BoardEditFragment) {
            ((BoardEditFragment)fragment).addImageThumbnail(uri);
        }
    }

    // ActivityResultCalback for ActivityResultContract.TakePicture();
    private void getCameraImage(boolean isTaken) {
        if(!isTaken) return;
        Fragment fragment = getSupportFragmentManager().findFragmentById(android.R.id.content);
        if(fragment instanceof BoardWriteFragment) {
            writePostFragment.addImageThumbnail(photoUri);
        } else if(fragment instanceof BoardEditFragment) {
            ((BoardEditFragment) fragment).addImageThumbnail(photoUri);
        }
    }

    // ActivityResultCallback for ActivityResultContracts.StartActivityForResult()
    private void getSettingResultBack(ActivityResult result) {
        if(result.getData() == null) return;
        switch(result.getResultCode()) {
            // This resultback method works only when no name is set. Name resetting will be
            // done by sending the intent from MainActivity to SettingActivity, not here.
            case Constants.REQUEST_BOARD_SETTING_USERNAME:
                String userName = result.getData().getStringExtra("userName");
                String msg = String.format(getString(R.string.board_username_set), userName);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                break;

            case Constants.REQUEST_BOARD_SETTING_AUTOCLUB:
                /*
                log.i("setting autoclub: %s", result.getData().getStringExtra("autodata"));
                if(TextUtils.isEmpty(result.getData().getStringExtra("autodata"))) return;
                */

                // Get the autofilter updated as JSONString from SettingActivity.
                String autofilter = result.getData().getStringExtra("autofilter");
                if(!TextUtils.isEmpty(autofilter)) {
                    log.i("set the autofilter to join the autoclub");
                    try {
                        // Set the automaker as the initial autofilter unless the value are null.
                        JSONArray jsonArray = new JSONArray(autofilter);
                        cbAutoFilter.add(0, jsonArray.get(0).toString());
                        // Reset the setting values to false except the first automaker one.
                        for(int i = 0; i < jsonArray.length(); i++) {
                            final String key = Constants.AUTOFILTER + i;
                            if(i == 0) mSettings.edit().putBoolean(key, true).apply();
                            else mSettings.edit().putBoolean(key, false).apply();
                        }

                        // Reset the current posting page and update the autoclub page to show the
                        // autofilter in the infobar.
                        postingPage = PostingBoard.AUTOCLUB.ordinal();
                        pagerAdapter.notifyItemChanged(PostingBoard.AUTOCLUB.ordinal(), cbAutoFilter);

                    } catch(JSONException e) {e.printStackTrace();}
                }

                //clubTitle = createAutoClubTitle();
                //addTabIconAndTitle(binding.tabBoard);
                break;

            default: break;
        }
    }

    public void setUserProfile(String userId, TextView textView, ImageView imageView) {
        // Handle the admin noti and tip page
        if(TextUtils.isEmpty(userId)) {
            textView.setText(getString(R.string.board_posting_admin));
            Glide.with(this).load((Uri) null).placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imageView);
            return;
        }

        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            if(user.get("user_names") != null) {
                List<?> names = (List<?>)user.get("user_names");
                assert names != null;
                textView.setText((String)names.get(names.size() - 1));
            }

            // Set the user image
            Uri userImage = null;
            if(user.getString("user_pic") != null) userImage = Uri.parse(user.getString("user_pic"));
            Glide.with(this).load(userImage).placeholder(R.drawable.ic_user_blank_white)
                    .fitCenter().circleCrop().into(imageView);
        });
    }

    // Autofilter values referenced in BoardPagerFragment as well as BoardWriteFragment. The value
    // of whehter a post should be uploaded in the general board is referenced in the same fragments
    // to query or upload posts.
    public ArrayList<String> getAutoFilterValues() {
        return cbAutoFilter;
    }
    // Referenced in BoardPagerFragment for its vision control as the recyclerview scrolls.
    public FloatingActionButton getFAB() {
        return binding.fabBoardWrite;
    }
    // Get the post title in the AutoClub.
    public SpannableStringBuilder getAutoClubTitle() {
        return clubTitle;
    }
}
