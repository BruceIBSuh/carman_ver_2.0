package com.silverback.carman.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.text.style.ImageSpan;
import android.view.Display;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;
import androidx.exifinterface.media.ExifInterface;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.ImageViewModel;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;


public class ApplyImageResourceUtil {

    private static final LoggingHelper log = LoggingHelperFactory.create(ApplyImageResourceUtil.class);

    private final Context mContext;
    public ApplyImageResourceUtil(Context context) {
        mContext = context;
    }

    private Point getDisplaySize() {
        WindowManager wm = (WindowManager)mContext.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        Point size = new Point();
        display.getSize(size);

        return size;
    }

    public int getImageOrientation(Uri uri) {
        int orientation;
        try (InputStream is = mContext.getContentResolver().openInputStream(uri)) {
            if(is == null) return -1;
            ExifInterface exifInterface = new ExifInterface(is);
            orientation = exifInterface.getRotationDegrees();
        } catch(IOException e) {
            orientation = -1;
            e.printStackTrace();
        }

        return orientation;
    }


    public Uri rotateBitmapUri(Uri uri, int orientation) {
        Bitmap rotatedBitmap;
        Matrix matrix = new Matrix();
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;

        try {
            BitmapFactory.decodeStream(mContext.getContentResolver().openInputStream(uri), null, options);
        } catch(IOException e) {
            e.printStackTrace();
        }

        switch(orientation) {
            case 90: matrix.postRotate(90); break;
            case 180: matrix.postRotate(180); break;
            case 270: matrix.postRotate(270); break;
        }

        File imagePath = new File(mContext.getCacheDir(), "images/");
        if(!imagePath.exists()) {
            try { if(!imagePath.mkdir()) throw new NullPointerException();}
            catch(NullPointerException e) {e.printStackTrace();}
        }

        File fRotated = new File(imagePath, "tmpRotated.jpg");
        try (FileOutputStream fos = new FileOutputStream(fRotated) ){
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(mContext.getContentResolver(), uri);
            rotatedBitmap = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, false);
            rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);

            return FileProvider.getUriForFile(mContext, Constants.FILE_IMAGES, fRotated);

        } catch(IOException e) {
            e.printStackTrace();
        }

        return null;
    }

    public int calculateInSampleSize(BitmapFactory.Options options, int orientation) {
        Point size = getDisplaySize();
        int reqWidth = size.x;
        final int rawWidth = options.outWidth;
        final int rawHeight = options.outHeight;
        int inSampleSize = 1;

        if(orientation == 0 || orientation == 180) {
            if(rawWidth > reqWidth) {
                final int halfWidth = rawWidth / 2;
                while(halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2;
                }
            }
        } else {
            if(rawHeight > reqWidth) {
                final int halfWidth = rawHeight / 2;
                while(halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2;
                }
            }
        }

        return inSampleSize;
    }

    public byte[] compressBitmap(Bitmap bitmap, int maxSize)  {
        int compressDensity = 100;
        int streamLength;
        ByteArrayOutputStream baos;
        byte[] bmpByteArray;

        do{
            baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, compressDensity, baos);
            bmpByteArray = baos.toByteArray();
            streamLength = bmpByteArray.length;
            compressDensity -= 5;

        } while(streamLength >= maxSize);

        return bmpByteArray;
    }

    public void applyGlideToDrawable(String uriString, int size, ImageViewModel model) {
        if(TextUtils.isEmpty(uriString)) return;
        final float scale = mContext.getResources().getDisplayMetrics().density;
        int px_x = (int)(size * scale + 0.5f);
        int px_y = (int)(size * scale + 0.5f);

        Glide.with(mContext).load(Uri.parse(uriString)).override(px_x, px_y)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .fitCenter()
                .circleCrop()
                .into(new CustomTarget<Drawable>() {
                    @Override
                    public void onResourceReady(
                            @NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                        model.getGlideDrawableTarget().setValue(resource);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });

    }

    public void applyGlideToEmblem(Uri uri, int x, int y, ImageView view) {
        final float scale = mContext.getResources().getDisplayMetrics().density;
        int px_x = (int)(x * scale + 0.5f);
        int px_y = (int)(y * scale + 0.5f);

        Glide.with(mContext).load(uri).override(px_x, px_y)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .fitCenter()
                .into(view);
    }

    public void applyGlideToImageSpan(Context context, Uri uri, BoardImageSpanHandler spanHandler) {
        if(uri == null) return;
        final int size = Constants.IMAGESPAN_THUMBNAIL_SIZE;
        final float scale = context.getResources().getDisplayMetrics().density;
        int px = (int)(size * scale + 0.5f);

        Glide.with(context).asBitmap()
                .override(px)
                .fitCenter()
                .load(uri)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource,
                                                @Nullable Transition<? super Bitmap> transition) {

                        Bitmap bitmap = resource;
                        boolean isYoutube = false;

                        if(uri.toString().contains("youtube")) {
                           bitmap = addYoutubeLogoToThumbnail(context, resource);
                           isYoutube = true;
                        }

                        ImageSpan imgSpan = new ImageSpan(context, bitmap);
                        spanHandler.setImageSpan(imgSpan, isYoutube);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    @NonNull
    public Bitmap addYoutubeLogoToThumbnail(Context context, Bitmap res) {
        BitmapDrawable bitmapDrawable = (BitmapDrawable) ResourcesCompat.getDrawable (
                context.getResources(), com.silverback.carman.R.drawable.logo_youtube, null
        );

        Bitmap combinedBitmap = Bitmap.createBitmap(res.getWidth(), res.getHeight(), res.getConfig());
        Bitmap logoDrawable = (Objects.requireNonNull(bitmapDrawable).getBitmap());
        int width = logoDrawable.getWidth();
        int height = logoDrawable.getHeight();
        Bitmap logo = Bitmap.createScaledBitmap(logoDrawable, (int)(width * 0.7), (int)(height * 0.7), true);
        Canvas canvas = new Canvas(combinedBitmap);
        canvas.drawBitmap(res, 0f, 0f, null);
        canvas.drawBitmap(
                logo,
                (float)((res.getWidth() / 2) - (logo.getWidth() / 2)),
                (float)((res.getHeight() / 2) - (logo.getHeight() / 2)),
                null
        );

        return combinedBitmap;
    }
}
