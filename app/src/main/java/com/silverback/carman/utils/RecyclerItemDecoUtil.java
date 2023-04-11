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

public class RecyclerItemDecoUtil extends RecyclerView.ItemDecoration {

    public static LoggingHelper log = LoggingHelperFactory.create(RecyclerItemDecoUtil.class);

    private RecyclerStickyHeaderListener mListener;
    private final int dividerHeight;
    private final int padding;
    private final Paint paint;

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

    public RecyclerItemDecoUtil(int height, int padding, int color,
                                @NonNull RecyclerStickyHeaderListener listener) {
        this.mListener = listener;
        this.dividerHeight = height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    // Unless this is overrided, the divider partially hides recycler items.
    @Override
    public void getItemOffsets(@NonNull Rect outrect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.getItemOffsets(outrect, view, parent, state);
        outrect.bottom = dividerHeight;
    }

    // Draw before itemview
    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {
        log.i("onDraw");
    }

    // Draw after itemview
    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);

        // Draw the recycler divider between items.
        float left = parent.getPaddingStart() + padding;
        float right = parent.getWidth() - parent.getPaddingEnd() - padding;
        RecyclerView.LayoutParams params;

        for(int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            params = (RecyclerView.LayoutParams)child.getLayoutParams();
            float top = child.getBottom() + params.bottomMargin + padding;
            float bottom = top + dividerHeight - padding;
            c.drawRect(left, top, right, bottom, paint);
        }

        // Set the first item as the sticky holder.
        if(mListener != null) {
            View topChild = parent.getChildAt(0);
            int topChildPos = parent.getChildAdapterPosition(topChild);
            if(topChildPos == RecyclerView.NO_POSITION) return;

            // Ge the first header view, set the layout, the height of which is sent to the activity
            // to give it to the appbar margin bottom for occupying where the header resides in.
            View currentHeader = mListener.getHeaderLayoutView(parent, topChildPos);
            fixLayoutSize(parent, currentHeader);
            mListener.setHeaderHeight(currentHeader.getMeasuredHeight() + dividerHeight * 2);

            int contactPoint = currentHeader.getBottom();
            View childInContact = getChildInContact(parent, contactPoint);
            int childAdapterPos = parent.getChildAdapterPosition(childInContact);
            if(childAdapterPos == RecyclerView.NO_POSITION) return;

            if (mListener.isHeader(parent.getChildAdapterPosition(childInContact))) {
                //moveHeader(c, currentHeader, childInContact);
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
            /*
            //measure height tolerance with child if child is another header
            if (currentHeaderPos != i) {
                boolean isChildHeader = mListener.isHeader(parent.getChildAdapterPosition(child));
                if (isChildHeader) {
                    heightTolerance = mStickyHeaderHeight - child.getHeight();
                }
            }

            //add heightTolerance if child top be in display area
            int childBottomPosition;
            if (child.getTop() > 0) {
                childBottomPosition = child.getBottom() + heightTolerance;
            } else {
                childBottomPosition = child.getBottom();
            }

            if (childBottomPosition > contactPoint) {
                if (child.getTop() <= contactPoint) {
                    // This child overlaps the contactPoint
                    childInContact = child;
                    break;
                }
            }
             */
        }
        return childInContact;
    }

    private void drawHeader(Canvas c, View header) {
        c.save();
        c.translate(0, 0);
        header.draw(c);
        c.restore();
    }

    private void moveHeader(Canvas c, View currentHeader, View nextHeader) {
        c.save();
        c.translate(0, nextHeader.getTop() - currentHeader.getHeight());
        currentHeader.draw(c);
        c.restore();
    }


}
