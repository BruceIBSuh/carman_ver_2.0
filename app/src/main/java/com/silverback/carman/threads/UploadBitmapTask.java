package com.silverback.carman.threads;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.util.SparseArray;
import com.silverback.carman.viewmodels.ImageViewModel;
import java.lang.ref.WeakReference;

public class UploadBitmapTask extends ThreadTask implements UploadBitmapRunnable.BitmapResizeMethods{

    //private WeakReference<ImageViewModel> weakReference;
    private ImageViewModel imageViewModel;
    private final Runnable mBitmapUploadRunnable;
    private final SparseArray<Uri> sparseImageArray;
    private Uri imageUri;
    private int position;

    UploadBitmapTask(Context context) {
        mBitmapUploadRunnable = new UploadBitmapRunnable(context, this);
        sparseImageArray = new SparseArray<>();
    }

    void initBitmapTask(Uri uri, int position, ImageViewModel model) {
        imageUri = uri;
        this.position = position;
        //weakReference = new WeakReference<>(model);
        this.imageViewModel = model;
    }

    Runnable getBitmapUploadRunnable() {
        return mBitmapUploadRunnable;
    }

    @Override
    public Uri getAttachedImageUri() {
        return imageUri;
    }

    @Override
    public int getImagePosition() {
        return position;
    }

    @Override
    public void setBitmapTaskThread(Thread thread) {
        setCurrentThread(thread);
    }


    @Override
    public void setDownloadBitmapUri(final int key, final Uri uri) {
        Log.d("image key", String.valueOf(key));
        sparseImageArray.put(key, uri);
        imageViewModel.getDownloadBitmapUri().postValue(sparseImageArray);
//        sparseImageArray.clear();
//        if(weakReference != null) {
//            weakReference.get().getDownloadBitmapUri().postValue(sparseImageArray);
//        }
    }

    @Override
    public void handleUploadBitmapState(int state) {
        int outState = switch (state) {
            case UploadBitmapRunnable.UPLOAD_BITMAP_COMPLETE -> sThreadManager.TASK_COMPLETE;
            case UploadBitmapRunnable.UPLOAD_BITMAP_FAIL -> sThreadManager.TASK_FAIL;
            default -> 0;
        };

        handleTaskState(this, outState);
    }

    public void recycle(){
        sparseImageArray.clear();
//        if(weakReference != null) {
//            weakReference.clear();
//            weakReference = null;
//        }
    }
}
