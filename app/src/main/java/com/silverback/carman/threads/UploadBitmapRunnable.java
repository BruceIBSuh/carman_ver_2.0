package com.silverback.carman.threads;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.net.http.NetworkException;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.Constants;

import java.io.IOException;
import java.io.InputStream;
import java.net.UnknownHostException;

public class UploadBitmapRunnable implements Runnable {

    static final int UPLOAD_BITMAP_COMPLETE = 1;
    static final int UPLOAD_BITMAP_FAIL = -1;

    private final Context context;
    private final ApplyImageResourceUtil imageUtil;
    private final BitmapResizeMethods callback;
    private final StorageReference imgReference;

    public interface BitmapResizeMethods {
        Uri getAttachedImageUri();
        int getImagePosition();
        void setBitmapTaskThread(Thread thread);
        void setDownloadBitmapUri(int position, Uri uri);
        void handleUploadBitmapState(int state);
    }

    UploadBitmapRunnable(Context context, BitmapResizeMethods task) {
        this.context = context;
        this.callback = task;
        imageUtil = new ApplyImageResourceUtil(context);
        imgReference = FirebaseStorage.getInstance().getReference().child("post_images");
    }


    @Override
    public void run() {
        Log.d("run uploadbitmap", Thread.currentThread().toString());
        android.os.Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        callback.setBitmapTaskThread(Thread.currentThread());

        Uri uri = callback.getAttachedImageUri();
        int position = callback.getImagePosition();
        int orientation;

        if(uri.toString().contains("youtube") || uri.toString().contains("youtu.be")) {
            callback.setDownloadBitmapUri(position, uri);
            return;
        }

        try(InputStream is = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, options);

            orientation = imageUtil.getImageOrientation(uri);
            if(orientation != 1) uri = imageUtil.rotateBitmapUri(uri, orientation);
            options.inSampleSize = imageUtil.calculateInSampleSize(options, orientation);

            try(InputStream in = context.getContentResolver().openInputStream(uri)) {
                options.inJustDecodeBounds = false;
                final Bitmap resizedBitmap = BitmapFactory.decodeStream(in, null, options);
                if(resizedBitmap == null) throw new NullPointerException();

                byte[] bmpByteArray = imageUtil.compressBitmap(resizedBitmap, Constants.MAX_IMAGE_SIZE);
                uploadBitmapToStorage(bmpByteArray, position);
//                try {
//
//                } catch(UnknownHostException e) {
//                    Log.e("Network Exception: ", e.getMessage());
//                    Thread.currentThread().interrupt();
//                }
            }
        } catch(IOException | NullPointerException e) {e.getStackTrace();}
    }

    private void uploadBitmapToStorage(byte[] bitmapByteArray, final int position) { //throws UnknownHostException {
        Log.d("uploadBitmap", "image position" + position);
        final String filename = System.currentTimeMillis() + ".png";
        final StorageReference uploadReference = imgReference.child(filename);

        UploadTask uploadTask = uploadReference.putBytes(bitmapByteArray);
        uploadTask.addOnProgressListener(listener -> {})
                .addOnSuccessListener(snapshot -> {})
                .addOnFailureListener(Throwable::printStackTrace);

        uploadTask.continueWithTask(task -> uploadReference.getDownloadUrl())
                .addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        Uri downloadUri = task.getResult();
                        if(downloadUri != null) callback.setDownloadBitmapUri(position, downloadUri);
                        callback.handleUploadBitmapState(UPLOAD_BITMAP_COMPLETE);
                    } else callback.handleUploadBitmapState(UPLOAD_BITMAP_FAIL);
                });
    }
}
