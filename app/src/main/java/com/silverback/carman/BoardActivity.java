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
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;
import com.silverback.carman.adapters.BoardPagerAdapter;
import com.silverback.carman.databinding.ActivityBoardBinding;
import com.silverback.carman.fragments.BoardEditFragment;
import com.silverback.carman.fragments.BoardReadFragment;
import com.silverback.carman.fragments.BoardWriteFragment;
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


public class BoardActivity extends BaseActivity implements
        View.OnClickListener,
        CheckBox.OnCheckedChangeListener,
        AppBarLayout.OnOffsetChangedListener {

    public enum PostingBoard { RECENT, POPULAR, AUTOCLUB, NOTI }
    public enum PostViewType { POST, AD, NOTI }
    public enum Media { GALLEARY, CAMERA, NO_IMAGE }
    public enum AutoFilter { AUTOMAKER, MODELNAME, ENGINETYPE, AUTOYEAR }

    public static final int CONTENT_VIEW_TYPE = 0;
    public static final int AD_VIEW_TYPE = 1;

    public static final int NUM_BOARD_PAGES = 4;
    public static final int PAGINATION = 20;
    public static final int PAGING_COMMENT = 3;
    public static final int PAGING_REPLY = 3;

    private ActivityBoardBinding binding;
    private BoardPagerAdapter pagerAdapter;
    private BoardWriteFragment writePostFragment;
    private ActionBar actionBar;
    private TextView tvAutoFilterMessage;

    private JSONArray jsonAutoArray;
    private List<CheckBox> chkboxList;
    private ArrayList<String> cbAutoFilter;
    private String jsonAutoFilter;
    private SpannableStringBuilder clubTitle;
    private boolean isLocked;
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

        if(getIntent().getBooleanExtra("isReadMode", false)) {
            BoardReadFragment readPostFragment = new BoardReadFragment();
            Bundle bundle = getIntent().getExtras();
            readPostFragment.setArguments(bundle);
            getSupportFragmentManager().beginTransaction().setReorderingAllowed(true)
                    .add(android.R.id.content, readPostFragment)
                    .commit();
            return;
        }

        setSupportActionBar(binding.boardToolbar);
        assert getSupportActionBar() != null;
        actionBar = getSupportActionBar();
        actionBar.setTitle(getString(R.string.board_general_title));
        actionBar.setDisplayHomeAsUpEnabled(true);

        chkboxList = new ArrayList<>();
        cbAutoFilter = new ArrayList<>();
        postingPage = PostingBoard.RECENT.ordinal();

        pagerAdapter = new BoardPagerAdapter(getSupportFragmentManager(), getLifecycle(), userId, cbAutoFilter);
        binding.boardPager.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
        binding.boardPager.setAdapter(pagerAdapter);
        binding.boardPager.registerOnPageChangeCallback(pagerCallback);

        if(autoId >= 0) {
            mRoom.settingPreferenceModel().loadAutoInfo(autoId).observe(this, autoData -> {
                jsonAutoFilter = autoData;
                createAutoFilter(jsonAutoFilter);
            });
        }

        int page = getIntent().getIntExtra("category", 0);
        if(page == PostingBoard.AUTOCLUB.ordinal()) {
            binding.boardPager.setCurrentItem(page);
        }

        List<String> titles = Arrays.asList(getResources().getStringArray(R.array.board_tab_title));
        new TabLayoutMediator(binding.tabBoard, binding.boardPager, (tab, position) ->
            tab.setText(titles.get(position))
        ).attach();

        binding.fabBoardWrite.setSize(FloatingActionButton.SIZE_AUTO);
        binding.fabBoardWrite.setOnClickListener(this);
    }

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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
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

    private final ViewPager2.OnPageChangeCallback pagerCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            super.onPageSelected(position);
            postingPage = position;

            switch(PostingBoard.values()[position]) {
                case RECENT: case POPULAR:
                    animAutoFilter(false);
                    final String general = getString(R.string.board_general_title);
                    actionBar.setTitle(general);
                    break;

                case AUTOCLUB:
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
                    break;
            }
        }
    };

    @Override
    public void onOffsetChanged(AppBarLayout appBarLayout, int i){}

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

        if(postingPage != PostingBoard.AUTOCLUB.ordinal()) {
            binding.boardPager.setCurrentItem(PostingBoard.RECENT.ordinal());
        }

        writePostFragment = new BoardWriteFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId); // userId defined in BaseActivity
        args.putString("userName", userName);
        args.putInt("page", postingPage);
        if(postingPage == PostingBoard.AUTOCLUB.ordinal()) {
            args.putString("autofilter", jsonAutoFilter);
            args.putBoolean("isLocked", isLocked);
            args.putStringArrayList("checkedList", cbAutoFilter);
        }
        writePostFragment.setArguments(args);

        getSupportFragmentManager().beginTransaction()
                .replace(android.R.id.content, writePostFragment)
                .commit();
    }

    @Override
    public void onCheckedChanged(CompoundButton chkbox, boolean isChecked) {

        if(isChecked) cbAutoFilter.add(chkbox.getText().toString());
        else cbAutoFilter.remove(chkbox.getText().toString());

        clubTitle = createAutoClubTitle();
        actionBar.setTitle(clubTitle);
        pagerAdapter.notifyItemChanged(PostingBoard.AUTOCLUB.ordinal(), cbAutoFilter);
    }

    private void animAutoFilter(boolean isAutoClub) {
        float y = (isAutoClub)? getActionbarHeight() : 0;
        ObjectAnimator slideAutoFilter = ObjectAnimator.ofFloat(binding.postScrollHorizontal, "y", y);
        slideAutoFilter.setDuration(500);
        slideAutoFilter.start();
    }

    public SpannableStringBuilder createAutoClubTitle() {
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        if(chkboxList.get(1) != null && chkboxList.get(1).isChecked()) {
            ssb.append(chkboxList.get(1).getText()).append(" ").append(chkboxList.get(0).getText());
            for(int i = 2; i < chkboxList.size(); i++) {
                if(chkboxList.get(i).isChecked()) {
                    ssb.append(" ").append(chkboxList.get(i).getText());
                }
            }

            int start = cbAutoFilter.get(1).length() + 1;
            int end = ssb.length();
            ssb.setSpan(new RelativeSizeSpan(0.6f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        } else { ssb.append(chkboxList.get(0).getText());}

        ssb.append(String.format("%4s", getString(R.string.board_filter_club)));
        return ssb;
    }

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

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(24);
        tvAutoFilterMessage.setMovementMethod(LinkMovementMethod.getInstance());
        binding.autofilter.addView(tvAutoFilterMessage, params);
    }

    public void createAutoFilter(String json) {
        if(TextUtils.isEmpty(json)) {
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

            if(jsonAutoArray.isNull(i)) {
                switch(AutoFilter.values()[i]) {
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
                if(cb.isChecked()) cbAutoFilter.add(cb.getText().toString());
                cb.setOnCheckedChangeListener(this);
            }

            binding.autofilter.addView(cb, params);
        }

        clubTitle = createAutoClubTitle();
        if(postingPage == PostingBoard.AUTOCLUB.ordinal()) actionBar.setTitle(clubTitle);

        binding.imgbtnLock.setOnClickListener(imgview -> {
            isLocked = !isLocked;
            mSettings.edit().putBoolean(Constants.AUTOCLUB_LOCK, isLocked).apply();
            switchFilterLockImg(isLocked);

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

    public void chooseImageMedia(int media) {
        switch(Media.values()[media]) {
            case GALLEARY:
                mGetContent.launch("image/*");
                break;

            case CAMERA:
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

    public void requestPermCallback(boolean isGranted) {}

    public void getAttachedImageUri(Uri uri) {
        Fragment fragment = getSupportFragmentManager().findFragmentById(android.R.id.content);
        if(fragment instanceof BoardWriteFragment) {
            writePostFragment.addImageThumbnail(uri);
        } else if(fragment instanceof BoardEditFragment) {
            ((BoardEditFragment)fragment).addImageThumbnail(uri);
        }
    }

    private void getCameraImage(boolean isTaken) {
        if(!isTaken) return;
        Fragment fragment = getSupportFragmentManager().findFragmentById(android.R.id.content);
        if(fragment instanceof BoardWriteFragment) {
            writePostFragment.addImageThumbnail(photoUri);
        } else if(fragment instanceof BoardEditFragment) {
            ((BoardEditFragment) fragment).addImageThumbnail(photoUri);
        }
    }

    private void getSettingResultBack(ActivityResult result) {
        if(result.getData() == null) return;
        switch(result.getResultCode()) {
            case Constants.REQUEST_BOARD_SETTING_USERNAME:
                String userName = result.getData().getStringExtra("userName");
                String msg = String.format(getString(R.string.board_username_set), userName);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                break;

            case Constants.REQUEST_BOARD_SETTING_AUTOCLUB:
                String autofilter = result.getData().getStringExtra("autofilter");
                if(!TextUtils.isEmpty(autofilter)) {
                    try {
                        JSONArray jsonArray = new JSONArray(autofilter);
                        cbAutoFilter.add(0, jsonArray.get(0).toString());

                        for(int i = 0; i < jsonArray.length(); i++) {
                            final String key = Constants.AUTOFILTER + i;
                            if(i == 0) mSettings.edit().putBoolean(key, true).apply();
                            else mSettings.edit().putBoolean(key, false).apply();
                        }

                        postingPage = PostingBoard.AUTOCLUB.ordinal();
                        pagerAdapter.notifyItemChanged(PostingBoard.AUTOCLUB.ordinal(), cbAutoFilter);

                    } catch(JSONException e) {e.printStackTrace();}
                }

                break;

            default: break;
        }
    }


    public FloatingActionButton getFAB() {
        return binding.fabBoardWrite;
    }
    public SpannableStringBuilder getAutoClubTitle() {
        return clubTitle;
    }
}
