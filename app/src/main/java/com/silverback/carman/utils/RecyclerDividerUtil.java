package com.silverback.carman.utils;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class RecyclerDividerUtil extends RecyclerView.ItemDecoration{

    public static LoggingHelper log = LoggingHelperFactory.create(RecyclerDividerUtil.class);

    private final int height;
    private final int padding;
    private final Paint paint;

    public RecyclerDividerUtil(int height, int padding, int color) {
        this.height= height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    // Unless this is overrided, the divider partially hides recycler items.
    @Override
    public void getItemOffsets(
            @NonNull Rect outrect, @NonNull View view,
            @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {

        outrect.bottom = height;
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {}

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {

        float left = parent.getPaddingLeft() + padding;
        float right = parent.getWidth() - parent.getPaddingEnd() - padding;
        RecyclerView.LayoutParams params;

        for(int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            params = (RecyclerView.LayoutParams)child.getLayoutParams();
            float top = child.getBottom() + params.bottomMargin + padding;
            float bottom = top + height - padding;
            c.drawRect(left, top, right, bottom, paint);
        }
    }
}
