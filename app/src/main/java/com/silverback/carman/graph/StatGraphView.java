package com.silverback.carman.graph;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import androidx.core.content.ContextCompat;
import com.silverback.carman.R;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class StatGraphView extends View {

    private static final String[] monthLabel = new String[] {
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12"
    };


    private final Context context;
    private ArrayList<Float> percentList;
    private ArrayList<Float> targetPercentList;
    private DecimalFormat df;
    private int[] monthlyExpense;

    private Paint textPaint, fgPaint, axisPaint, expenseNumPaint;
    private Rect rect;
    private int topMargin;
    private int barWidth;

    private int graphAxisColor;
    private int graphLabelColor;

    private int mViewWidth;
    private int interval;
    private int axisStroke;

    private int bottomTextDescent;
    private int bottomTextHeight;

    private int GRAPH_SIDE_MARGIN;
    private int WIDEN_FIRST_INTERVAL;
    private int TEXT_TOP_MARGIN;

    private final Runnable animator = new Runnable() {
        @Override
        public void run() {
            boolean needNewFrame = false;
            for(int i = 0; i < targetPercentList.size(); i++) {
                if (percentList.get(i) < targetPercentList.get(i)) {
                    percentList.set(i, percentList.get(i) + 0.02f);
                    needNewFrame = true;

                } else if (percentList.get(i) > targetPercentList.get(i)){
                    percentList.set(i, percentList.get(i) - 0.02f);
                    needNewFrame = true;
                }

                if(Math.abs(targetPercentList.get(i) - percentList.get(i)) < 0.02f){
                    percentList.set(i, targetPercentList.get(i));
                }

            }

            if(needNewFrame) postDelayed(this, 5);
            invalidate();
        }
    };

    public StatGraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
        getAttributes(context, attrs);
        init();
    }

    private void getAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.getTheme().obtainStyledAttributes(attrs, R.styleable.StatGraphView, 0, 0);
        try {
            graphAxisColor = ta.getColor(R.styleable.StatGraphView_graphAxisColor, 0);
            graphLabelColor = ta.getColor(R.styleable.StatGraphView_graphLabelColor, 0);
        } finally { ta.recycle(); }

    }

    private void init() {
        int textSize = getResources().getDimensionPixelSize(R.dimen.extraSmallText);
        GRAPH_SIDE_MARGIN = dip2px(context, 15);
        WIDEN_FIRST_INTERVAL = dip2px(context, 5);
        TEXT_TOP_MARGIN = dip2px(context, 5);

        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
        df.applyPattern("#,###");
        topMargin = dip2px(context, 30);
        barWidth = dip2px(context, 15);

        fgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fgPaint.setColor(ContextCompat.getColor(context, R.color.graphBarColor));

        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(graphAxisColor);
        axisPaint.setStyle(Paint.Style.STROKE);
        axisPaint.setStrokeWidth(3);

        expenseNumPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        expenseNumPaint.setColor(graphLabelColor);
        expenseNumPaint.setTextSize(textSize);
        expenseNumPaint.setTextAlign(Paint.Align.CENTER);

        textPaint = new Paint();
        textPaint.setAntiAlias(true);
        textPaint.setTextSize(textSize);
        textPaint.setColor(graphLabelColor);
        textPaint.setTextAlign(Paint.Align.CENTER);

        rect = new Rect();
        percentList = new ArrayList<>();
        axisStroke = (int)axisPaint.getStrokeWidth();
    }

    public void setGraphData(int[] monthlyTotal){
        int maxExpense = monthlyTotal[0];
        for(int i = 1; i < monthlyTotal.length; i++) {
            if(monthlyTotal[i] > maxExpense) maxExpense = monthlyTotal[i];
        }

        setDataList(monthlyTotal, maxExpense);
        setBottomTextList();
    }

    public void setBottomTextList() {
        Rect r = new Rect();
        for(String s : monthLabel) {
            textPaint.getTextBounds(s, 0, s.length(), r);
            if(bottomTextHeight < r.height()) {
                bottomTextHeight = r.height();
            }
            if(barWidth < r.width()) {
                barWidth = r.width();
            }
            if(bottomTextDescent < (Math.abs(r.bottom))) {
                bottomTextDescent = Math.abs(r.bottom);
            }
        }

        setMinimumWidth(2);
        postInvalidate();
    }

    public void setDataList(int[] expense, int max) {
        targetPercentList = new ArrayList<>();
        monthlyExpense = expense;
        if(max == 0) max = 1;

        for(Integer integer : expense) {
            targetPercentList.add(1 - (float)integer / (float)max);
        }

        if(percentList.isEmpty() || percentList.size() < targetPercentList.size()) {
            int temp = targetPercentList.size() - percentList.size();
            for(int i = 0; i < temp; i++) {
                percentList.add(1f);
            }
        } else if(percentList.size() > targetPercentList.size()) {
            int temp = percentList.size() - targetPercentList.size();
            for(int i = 0; i < temp; i++) {
                percentList.remove(percentList.size() - 1);
            }
        }

        setMinimumWidth(2);
        removeCallbacks(animator);
        post(animator);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        interval = (mViewWidth - GRAPH_SIDE_MARGIN * 2 - axisStroke) / 12;
        canvas.drawLine(GRAPH_SIDE_MARGIN - WIDEN_FIRST_INTERVAL,
                getHeight() - bottomTextHeight - TEXT_TOP_MARGIN,
                mViewWidth - GRAPH_SIDE_MARGIN,
                getHeight() - bottomTextHeight - TEXT_TOP_MARGIN,
                axisPaint);

        canvas.drawLine(GRAPH_SIDE_MARGIN - WIDEN_FIRST_INTERVAL,
                getHeight() - bottomTextHeight - TEXT_TOP_MARGIN,
                GRAPH_SIDE_MARGIN - WIDEN_FIRST_INTERVAL,
                topMargin - 25,
                axisPaint);

        if(percentList != null && !percentList.isEmpty()) {
            for(int index = 0; index < percentList.size(); index++) {

                rect.set(GRAPH_SIDE_MARGIN + (interval * index) + interval / 2 - barWidth / 2,
                        topMargin + (int)((getHeight() - topMargin - bottomTextHeight - TEXT_TOP_MARGIN - axisStroke) * percentList.get(index)),
                        GRAPH_SIDE_MARGIN + (interval * index) + interval / 2 + barWidth / 2,
                        getHeight() - bottomTextHeight - TEXT_TOP_MARGIN - axisStroke);

                canvas.drawRect(rect, fgPaint);

                if(monthlyExpense[index] > 0) {
                    canvas.drawText(df.format(monthlyExpense[index] / 1000),
                            GRAPH_SIDE_MARGIN + (interval * index) + (float)(interval / 2),
                            topMargin + (int)((getHeight() - topMargin - bottomTextHeight - TEXT_TOP_MARGIN) * percentList.get(index)) - 5,
                            expenseNumPaint);
                }
            }
        }

        int month = 0;
        for(String s : monthLabel) {
            canvas.drawText(s, GRAPH_SIDE_MARGIN + (interval * month) + (float)(interval / 2),
                    getHeight() - bottomTextDescent,
                    textPaint);
            month++;
        }

        canvas.drawText(getResources().getString(R.string.graph_x_axis_month), mViewWidth - GRAPH_SIDE_MARGIN - 10, getHeight() - bottomTextDescent, textPaint);
        canvas.drawText(getResources().getString(R.string.graph_y_axis_unit), GRAPH_SIDE_MARGIN - WIDEN_FIRST_INTERVAL, topMargin - 45, textPaint);
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        mViewWidth = measureWidth(widthMeasureSpec);
        int mViewHeight = measureHeight(heightMeasureSpec);

        setMeasuredDimension(mViewWidth, mViewHeight);
    }


    private int measureWidth(int measureSpec) {
        int preferred = monthLabel.length * interval + GRAPH_SIDE_MARGIN * 2;
        return getMeasurement(measureSpec, preferred);
    }

    private int measureHeight(int measureSpec){
        int preferred = 300;
        return getMeasurement(measureSpec, preferred);
    }

    private int getMeasurement(int measureSpec, int preferred){

        int specSize = MeasureSpec.getSize(measureSpec);
        int measurement;

        switch(MeasureSpec.getMode(measureSpec)){
            case MeasureSpec.EXACTLY: case MeasureSpec.UNSPECIFIED:
                measurement = specSize;
                break;
            case MeasureSpec.AT_MOST:
                measurement = Math.min(preferred, specSize);
                break;
            default:
                measurement = preferred;
                break;
        }

        return measurement;
    }

    private int dip2px(Context context, float dipValue) {
        final float scale = context.getResources().getDisplayMetrics().density;
        return (int)(dipValue * scale + 0.5f);
    }

}
