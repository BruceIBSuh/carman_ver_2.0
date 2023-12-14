package com.silverback.carman.utils;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class RecyclerItemDecoUtil extends RecyclerView.ItemDecoration {

    private static final LoggingHelper log = LoggingHelperFactory.create(RecyclerItemDecoUtil.class);

    private RecyclerStickyHeaderListener mListener;
    private final int dividerHeight;
    private final int padding;
    private final Paint paint;
    private boolean isHeaderSet = false;

    public interface RecyclerStickyHeaderListener {
        boolean isHeader(int position);
        View getHeaderLayoutView(RecyclerView recyclerView, int position);
        void setHeaderHeight(int height);
    }

    public RecyclerItemDecoUtil(int height, int padding, int color) {
        this.dividerHeight = height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    @Keep
    public RecyclerItemDecoUtil(int height, int padding, int color,
                                @NonNull RecyclerStickyHeaderListener listener) {
        this.mListener = listener;
        this.dividerHeight = height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    @Override
    public void getItemOffsets(@NonNull Rect outrect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.getItemOffsets(outrect, view, parent, state);
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {}

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);
        float left = parent.getPaddingStart() + padding;
        float right = parent.getWidth() - parent.getPaddingEnd() - padding;
        RecyclerView.LayoutParams params;
        for(int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            params = (RecyclerView.LayoutParams)child.getLayoutParams();
            log.i("bottom margin: %s, %s, %s", padding, params.topMargin, params.bottomMargin);
            int top = child.getBottom();// + params.bottomMargin + padding;
            float bottom = top + dividerHeight + params.topMargin - padding;
            log.i("divider: %s, %s, %s", padding, top, bottom);
            c.drawRect(left, top, right, bottom, paint);
        }

        if(mListener != null) {
            View topChild = parent.getChildAt(0);
            int topChildPos = parent.getChildAdapterPosition(topChild);
            if(topChildPos == RecyclerView.NO_POSITION) return;

            View currentHeader = mListener.getHeaderLayoutView(parent, topChildPos);
            fixLayoutSize(parent, currentHeader);

            int contactPoint = currentHeader.getBottom();
            View childInContact = getChildInContact(parent, contactPoint);
            int childAdapterPos = parent.getChildAdapterPosition(childInContact);
            if(childAdapterPos == RecyclerView.NO_POSITION) return;

            if (mListener.isHeader(parent.getChildAdapterPosition(childInContact))) {
                return;
            }

            drawHeader(c, currentHeader);
        }
    }

    private void fixLayoutSize(View parent, View headerView) {
        int widthSpec = View.MeasureSpec.makeMeasureSpec(parent.getWidth(), View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(parent.getHeight(), View.MeasureSpec.UNSPECIFIED);
        int childWidth = ViewGroup.getChildMeasureSpec (widthSpec,
                parent.getPaddingLeft() + parent.getPaddingRight(), headerView.getLayoutParams().width);
        int childHeight = ViewGroup.getChildMeasureSpec (heightSpec,
                parent.getPaddingTop() + parent.getPaddingBottom(), headerView.getLayoutParams().height);

        headerView.measure(childWidth, childHeight);
        headerView.layout(0, 0, headerView.getMeasuredWidth(), headerView.getMeasuredHeight());

        if(!isHeaderSet) {
            mListener.setHeaderHeight(headerView.getMeasuredHeight() + dividerHeight * 2);
            isHeaderSet = true;
        }
    }

    private View getChildInContact(RecyclerView parent, int contactPoint) {
        View childInContact = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if(child.getBottom() > contactPoint) {
                if(child.getTop() < contactPoint) {
                    childInContact = child;
                    break;
                }
            }
        }

        return childInContact;
    }

    private void drawHeader(Canvas c, View header) {
        c.save();
        c.translate(0, 0);
        header.draw(c);
        c.restore();
    }
}
