package com.silverback.carman.graph;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;

import com.silverback.carman.R;

public class ExpenseConfigView extends View {

    private final int numSector = 4;

    private RectF rectF;
    private Paint bgPaint;
    private Paint gasPaint, svcPaint, washPaint, miscPaint;
    private final int[] arrArcColor = new int[numSector];

    private int mViewWidth;
    private int mViewHeight;

    private float gasAngle, svcAngle, washAngle, miscAngle;

    public ExpenseConfigView(Context context) {
        super(context);
        init();
    }

    public ExpenseConfigView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getAttributes(context, attrs);
        init();
    }

    private void getAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.getTheme().obtainStyledAttributes(attrs, R.styleable.ExpenseConfigView, 0, 0);
        try {
            arrArcColor[0] = ta.getColor(R.styleable.ExpenseConfigView_gasColor, 0);
            arrArcColor[1] = ta.getColor(R.styleable.ExpenseConfigView_svcColor, 0);
            arrArcColor[2] = ta.getColor(R.styleable.ExpenseConfigView_washColor, 0);
            arrArcColor[3] = ta.getColor(R.styleable.ExpenseConfigView_miscColor, 0);
        } finally { ta.recycle(); }
    }

    private void init(){
        rectF = new RectF();
        bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.parseColor("#E0E0E0"));

        gasPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        svcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        washPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        miscPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        gasPaint.setColor(arrArcColor[0]);
        svcPaint.setColor(arrArcColor[1]);
        washPaint.setColor(arrArcColor[2]);
        miscPaint.setColor(arrArcColor[3]);
    }

    public void setExpenseConfigData(int... data) {
        int totalSum = 0;
        for(Integer expense : data) totalSum += expense;
        int gasExp = data[0];
        int svcExp = data[1];
        int washExp = data[2];
        int miscExp = data[3];

        gasAngle = Math.round(((float) gasExp / totalSum) * 360);
        svcAngle = Math.round(((float) svcExp / totalSum) * 360);
        washAngle = Math.round(((float) washExp / totalSum) * 360);
        miscAngle = Math.round(((float) miscExp / totalSum) * 360);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        final float radius = (float)mViewHeight/2;
        final float left = (float)mViewWidth / 2 - radius;
        rectF.set(left, 0, left + radius * 2, mViewHeight);
        canvas.drawCircle((float)mViewWidth/2, (float)mViewHeight/2, radius, bgPaint);

        canvas.drawArc(rectF, 0, gasAngle, true, gasPaint);
        canvas.drawArc(rectF, gasAngle, svcAngle, true, svcPaint);
        canvas.drawArc(rectF, gasAngle + svcAngle, washAngle, true, washPaint);
        canvas.drawArc(rectF, gasAngle + svcAngle + washAngle, miscAngle, true, miscPaint);

    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        int minWidth = getPaddingLeft() + getPaddingRight() + getSuggestedMinimumWidth();
        mViewWidth = resolveSizeAndState(minWidth, widthMeasureSpec, 1);
        int minHeight = getPaddingTop() + getPaddingBottom() + getSuggestedMinimumHeight();
        mViewHeight = resolveSizeAndState(minHeight, heightMeasureSpec, 1);

        setMeasuredDimension(mViewWidth, mViewHeight);
    }
}
