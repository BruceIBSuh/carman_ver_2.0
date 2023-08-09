package com.silverback.carman.viewmodels;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.SparseArray;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class ImageViewModel extends ViewModel {

    private MutableLiveData<SparseArray<Uri>> downloadBitmapUri;
    private MutableLiveData<Drawable> glideDrawableTarget;

    public MutableLiveData<SparseArray<Uri>> getDownloadBitmapUri() {
        if(downloadBitmapUri == null) downloadBitmapUri = new MutableLiveData<>();
        return downloadBitmapUri;
    }

    public MutableLiveData<Drawable> getGlideDrawableTarget() {
        if(glideDrawableTarget == null) glideDrawableTarget = new MutableLiveData<>();
        return glideDrawableTarget;
    }

}
