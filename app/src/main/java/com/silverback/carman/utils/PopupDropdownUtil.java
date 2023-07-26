package com.silverback.carman.utils;

import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupWindow;

import androidx.core.content.ContextCompat;

import com.google.firebase.firestore.DocumentSnapshot;

import java.lang.ref.WeakReference;

public class PopupDropdownUtil extends PopupWindow {

    private WeakReference<View> weakViewRef;
    private WeakReference<View> weakAnchorRef;

    private static class ViewHolder {
        private static final PopupDropdownUtil sInstance = new PopupDropdownUtil();
    }

    public static PopupDropdownUtil getInstance() {
        return ViewHolder.sInstance;
    }

    public void setInitParams(View contentView, View anchorView){
        this.weakViewRef = new WeakReference<>(contentView);
        this.weakAnchorRef = new WeakReference<>(anchorView);
    }

    public PopupWindow createPopupWindow() {
        PopupWindow dropdown = new PopupWindow(weakViewRef.get(),
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );

        final DisplayMetrics metrics = weakViewRef.get().getContext().getResources().getDisplayMetrics();
        int offsetX = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 50, metrics);
        int offsetY = (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 40, metrics);

        Drawable background = ContextCompat.getDrawable(
                weakViewRef.get().getContext(), android.R.drawable.editbox_background
        );

        dropdown.setBackgroundDrawable(background);
        dropdown.showAsDropDown(weakAnchorRef.get(), -offsetX, -offsetY);
        dropdown.setOverlapAnchor(true);
        dropdown.setOutsideTouchable(true);
        dropdown.update();

        return dropdown;
    }
}
