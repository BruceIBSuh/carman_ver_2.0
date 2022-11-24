package com.silverback.carman.utils;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.silverback.carman.R;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

public class RecyclerItemDecoUtil extends RecyclerView.ItemDecoration {

    public static LoggingHelper log = LoggingHelperFactory.create(RecyclerItemDecoUtil.class);
    private int mStickyHeaderHeight;
    private int height = 0;
    private int padding = 0;
    private final Paint paint;
    private boolean isSticky;
    private View headerView;
    private boolean isCollapsed;
    //private SectionCallback callback;

    /*
    public interface RecyclerStickyHeaderListener {
        int getHeaderPositionForItem(int itemPosition);
        int getHeaderLayout(int headerPosition);
        void bindHeaderData(View header, int headerPosition);
        boolean isHeader(int itemPosition);
    }

    public RecyclerItemDecoUtil(@NonNull RecyclerStickyHeaderListener listener) {
        mListener = listener;
        paint = new Paint();
    }

     */

    public RecyclerItemDecoUtil(int height, int padding, int color) {
        this.height= height;
        this.padding= padding;
        paint = new Paint();
        paint.setColor(color);
    }

    /*
    public RecyclerItemDecoUtil(RecyclerView recyclerView, int height, int color) {
        this.height = height;
        paint = new Paint();
        paint.setColor(color);

        headerView = inflateHeaderView(recyclerView);
        fixLayoutSize(headerView, recyclerView);
    }

     */

    // Unless this is overrided, the divider partially hides recycler items.
    @Override
    public void getItemOffsets(@NonNull Rect outrect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {

        super.getItemOffsets(outrect, view, parent, state);
        outrect.bottom = height;
    }

    // Draw before itemview
    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {}

    // Draw after itemview
    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);
        // Null Check
        /*
        if(mListener != null) {
            View topChild = parent.getChildAt(0);
            if(topChild == null) return;

            int topChildPos = parent.getChildAdapterPosition(topChild);
            if(topChildPos == RecyclerView.NO_POSITION) return;

            int headerPos = mListener.getHeaderPositionForItem(topChildPos);
            View currentHeader = getHeaderViewForItem(headerPos, parent);

            fixLayoutSize(parent, currentHeader);
            int contactPoint = currentHeader.getBottom();
            View childInContact = getChildInContact(parent, contactPoint, headerPos);

            if (childInContact != null && mListener.isHeader(parent.getChildAdapterPosition(childInContact))) {
                moveHeader(c, currentHeader, childInContact);
                return;
            }

            drawHeader(c, currentHeader);
        }

         */

        // Draw the recycler divider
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

    /*
    private View getHeaderViewForItem(int headerPos, RecyclerView parent) {
        int layoutResId = mListener.getHeaderLayout(headerPos);
        View header = LayoutInflater.from(parent.getContext()).inflate(layoutResId, parent, false);
        mListener.bindHeaderData(header, headerPos);
        return header;
    }

    private void moveHeader(Canvas c, View currentHeader, View nextHeader) {
        c.save();
        c.translate(0, nextHeader.getTop() - currentHeader.getHeight());
        currentHeader.draw(c);
        c.restore();
    }


    private View getChildInContact(RecyclerView parent, int contactPoint, int currentHeaderPos) {
        View childInContact = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            int heightTolerance = 0;
            View child = parent.getChildAt(i);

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
        }
        return childInContact;
    }

    private void drawHeader(Canvas c, View header) {
        c.save();
        c.translate(0,  0);
        header.draw(c);
        c.restore();
    }

    private void drawHeader(Canvas canvas, View childView, View headerView) {
        canvas.save();
        if(isCollapsed) {
            log.i("canvas traslate for collapsing");
            canvas.translate(500, Math.max(0, childView.getTop() - headerView.getHeight()));
        } else {
            //canvas.translate(0, childView.getTop() - headerView.getHeight());
        }

        headerView.draw(canvas);
        canvas.restore();
    }

    private View inflateHeaderView(RecyclerView recyclerView) {
        final LayoutInflater inflater = LayoutInflater.from(recyclerView.getContext());
        return inflater.inflate(R.layout.map_gas_info, recyclerView, false);
    }

     */

    private void fixLayoutSize(View view, View parent) {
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
