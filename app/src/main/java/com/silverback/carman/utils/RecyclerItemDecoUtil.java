package com.silverback.carman.utils;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class RecyclerItemDecoUtil extends RecyclerView.ItemDecoration{

    public static LoggingHelper log = LoggingHelperFactory.create(RecyclerItemDecoUtil.class);

    private int height = 0;
    private int padding = 0;
    private final Paint paint;
    private boolean isSticky;
    private View headerView;
    private SectionCallback callback;

    public interface SectionCallback {
        boolean isSection(int position);
        CharSequence getSectionHeader(int position);
    }

    public RecyclerItemDecoUtil(int height, int padding, int color) {
        this.height= height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    public RecyclerItemDecoUtil(RecyclerView recyclerView, int height, int color,
                                @NonNull SectionCallback callback) {
        this.height = height;
        this.callback = callback;
        paint = new Paint();
        paint.setColor(color);

        headerView = inflateHeaderView(recyclerView);
        fixLayoutSize(headerView, recyclerView);


    }

    // Unless this is overrided, the divider partially hides recycler items.
    @Override
    public void getItemOffsets(@NonNull Rect outrect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.getItemOffsets(outrect, view, parent, state);
        outrect.bottom = height;
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {}

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);



        float left = parent.getPaddingLeft() + padding;
        float right = parent.getWidth() - parent.getPaddingEnd() - padding;
        RecyclerView.LayoutParams params;

        for(int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            // Set the stcky header view.
            final int position = parent.getChildAdapterPosition(child);

            if(position == 0 && callback != null && callback.isSection(position)) {
                isSticky = true;
                drawHeader(c, child, headerView);
            }

            params = (RecyclerView.LayoutParams)child.getLayoutParams();
            float top = child.getBottom() + params.bottomMargin + padding;
            float bottom = top + height - padding;

            c.drawRect(left, top, right, bottom, paint);
        }
    }

    private void drawHeader(Canvas canvas, View childView, View headerView) {
        canvas.save();
        if(isSticky) canvas.translate(0, Math.max(0, childView.getTop() - headerView.getHeight()));
        else canvas.translate(0, childView.getTop() - headerView.getHeight());

        headerView.draw(canvas);
        canvas.restore();
    }

    private View inflateHeaderView(RecyclerView recyclerView) {
        final LayoutInflater inflater = LayoutInflater.from(recyclerView.getContext());
        return inflater.inflate(R.layout.map_gas_info, recyclerView, false);
    }

    private void fixLayoutSize(View view, ViewGroup parent) {
        int widthSpec = View.MeasureSpec.makeMeasureSpec(parent.getWidth(), View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(parent.getHeight(), View.MeasureSpec.UNSPECIFIED);
        int childWidth = ViewGroup.getChildMeasureSpec (
                widthSpec, parent.getPaddingLeft() + parent.getPaddingRight(), view.getLayoutParams().width);
        int childHeight = ViewGroup.getChildMeasureSpec (
                heightSpec, parent.getPaddingTop() + parent.getPaddingBottom(), view.getLayoutParams().height);

        view.measure(childWidth, childHeight);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
    }
}
