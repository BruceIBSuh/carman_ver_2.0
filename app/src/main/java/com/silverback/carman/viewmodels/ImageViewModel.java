package com.silverback.carman.viewmodels;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.style.ImageSpan;
import android.util.SparseArray;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class ImageViewModel extends ViewModel {

    private MutableLiveData<SparseArray<Uri>> downloadBitmapUri;
    private MutableLiveData<SparseArray<ImageSpan>> sparseImageSpanArray;
    private MutableLiveData<Drawable> glideDrawableTarget;

    public MutableLiveData<SparseArray<Uri>> getDownloadBitmapUri() {
        if(downloadBitmapUri == null) downloadBitmapUri = new MutableLiveData<>();
        return downloadBitmapUri;
    }

    public MutableLiveData<SparseArray<ImageSpan>> getImageSpanArray() {
        if(sparseImageSpanArray == null) sparseImageSpanArray = new MutableLiveData<>();
        return sparseImageSpanArray;
    }

    public MutableLiveData<Drawable> getGlideDrawableTarget() {
        if(glideDrawableTarget == null) glideDrawableTarget = new MutableLiveData<>();
        return glideDrawableTarget;
    }

}
