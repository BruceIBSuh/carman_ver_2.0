package com.silverback.carman.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class YoutubePostingtUtil {
    final String regex =  "^https?://.*(?:youtu.be/|v/|u/\\w/|embed/|watch?v=)([^#&?]*).*$";
    final String youtubeThumb = "^https?\\//(?img.youtube.com)";

    private final Pattern pattern;
    private Matcher matcher;
    private boolean isYoutube;

    public YoutubePostingtUtil(){
        pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    public boolean checkYoutubeThumbnailUri(String imageUri) {
        matcher = pattern.matcher(imageUri);
        return matcher.matches();
    }

    public Uri downloadYoutubeThumbnail(String youtubeUrl) {
        String vid ="";
        //Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        matcher = pattern.matcher(youtubeUrl);
        if (matcher.matches()) vid = matcher.group(1);
        String youtubeThumbnail = "http://img.youtube.com/vi/" + vid + "/" + "0.jpg";
        return Uri.parse(youtubeThumbnail);
    }

    public void applyGlideToYoutube(Context context, Uri uri, ImageView imageView) {
        if(uri == null ) return;
        Glide.with(context).asBitmap()
                .fitCenter()
                .load(uri)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource,
                                                @Nullable Transition<? super Bitmap> transition) {

                        Bitmap youtubeThumbnail = addYoutubeLogoToThumbnail(context, resource, 2);
                        imageView.setImageBitmap(youtubeThumbnail);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    @NonNull
    public Bitmap addYoutubeLogoToThumbnail(Context context, Bitmap res, float scale) {
        BitmapDrawable bitmapDrawable = (BitmapDrawable) ResourcesCompat.getDrawable (
                context.getResources(), com.silverback.carman.R.drawable.logo_youtube, null
        );

        Bitmap combinedBitmap = Bitmap.createBitmap(res.getWidth(), res.getHeight(), res.getConfig());
        Bitmap logoDrawable = (Objects.requireNonNull(bitmapDrawable).getBitmap());

        int width = logoDrawable.getWidth();
        int height = logoDrawable.getHeight();

        Bitmap logo = Bitmap.createScaledBitmap(logoDrawable, (int)(width * scale), (int)(height * scale), true);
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
