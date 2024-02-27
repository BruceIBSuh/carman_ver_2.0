package com.silverback.carman;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.FileProvider;

import com.silverback.carman.databinding.ActivityCropImageBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.views.DrawEditorView;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Objects;

public class CropImageActivity extends AppCompatActivity implements View.OnClickListener{

    private ApplyImageResourceUtil imgResUtil;
    private Uri mUri;
    private DrawEditorView drawView;
    private ImageView mImageView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityCropImageBinding binding = ActivityCropImageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Toolbar cropImageToolbar = findViewById(R.id.toolbar_crop_Image);
        setSupportActionBar(cropImageToolbar);

        if(getIntent() != null) mUri = getIntent().getData();

        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        imgResUtil = new ApplyImageResourceUtil(this);

        mImageView = binding.imgUserpic;
        drawView = binding.viewCustomDrawEditorView;
        Button btnConfirm = binding.btnEditorConfirm;
        Button btnCancel = binding.btnEditorCancel;

        btnConfirm.setOnClickListener(this);
        btnCancel.setOnClickListener(this);

        drawView.setToolbarHeight(cropImageToolbar.getMinimumHeight() + 100);
        mImageView.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                drawView.setScaleMatrix(metrics, mUri, mImageView);
                mImageView.getViewTreeObserver().removeOnPreDrawListener(this);
                return true;
            }
        });
    }

    @Override
    public void onClick(View v) {
        if(v.getId() == R.id.btn_editor_confirm) {
            Bitmap croppedBitmap = drawView.getCroppedBitmap();
            if (croppedBitmap == null) return;

            byte[] byteUserImage = imgResUtil.compressBitmap(croppedBitmap, Constants.MAX_ICON_SIZE);
            Intent resultIntent = new Intent();
            resultIntent.putExtra("byteArray", byteUserImage);
            setResult(RESULT_OK, resultIntent);
        }

        finish();
    }
}
