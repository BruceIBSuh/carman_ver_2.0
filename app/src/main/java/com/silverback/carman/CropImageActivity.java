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

    private static final LoggingHelper log = LoggingHelperFactory.create(CropImageActivity.class);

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

            File imagePath = new File(getFilesDir(), "images/");
            if (!imagePath.exists()) {
                try {
                    boolean hasImagePath = imagePath.mkdir();
                    if (!hasImagePath) throw new FileNotFoundException();
                } catch(FileNotFoundException e){
                    e.printStackTrace();
                    return;
                }
            } else {
                for(File file : Objects.requireNonNull(imagePath.listFiles())) {
                    if(file.getName().contains("userImage")) {
                        getApplicationContext().deleteFile(file.getName());
                    }
                }
            }

            SimpleDateFormat sdf = new SimpleDateFormat("hhmmss", Locale.US);
            String filename = sdf.format(Calendar.getInstance().getTimeInMillis());
            File imgFile = new File(imagePath, "userImage_" + filename + ".jpg");

            byte[] byteUserImage = scaleDownCroppedBitmap(croppedBitmap);

            try(FileOutputStream fos = new FileOutputStream(imgFile);
                BufferedOutputStream bos = new BufferedOutputStream(fos)) {
                bos.write(byteUserImage);
            } catch(IOException e) {
                e.printStackTrace();
            } finally {
                Uri croppedUri = FileProvider.getUriForFile (this,
                        getApplicationContext().getPackageName() + ".fileprovider", imgFile);
                Intent resultIntent = new Intent();
                resultIntent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                resultIntent.setData(croppedUri);
                setResult(RESULT_OK, resultIntent);
                finish();
            }

        } else finish();
    }


    private byte[] scaleDownCroppedBitmap(final Bitmap bitmap) throws IllegalArgumentException {
        int compressDensity = 100;
        int streamLength;
        ByteArrayOutputStream baos;
        byte[] bmpByteArray;

        do {
            baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, compressDensity, baos);
            bmpByteArray = baos.toByteArray();
            streamLength = bmpByteArray.length;
            compressDensity -= 5;

        } while(streamLength >= Constants.MAX_ICON_SIZE);


        return bmpByteArray;
    }
}
