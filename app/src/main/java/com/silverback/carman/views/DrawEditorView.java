package com.silverback.carman.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Xfermode;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import com.silverback.carman.R;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Objects;

public class DrawEditorView extends View {

    private static final int INIT_SIZE = 200;

    private final Context context;
    private Bitmap mBitmap;
    private Paint paint, canvasPaint;
    private ArrayList<EdgeDots> arrDots;
    private RectF boundaryRectF, cropRectF;
    private Point p1, p3;
    private Point p2, p4;
    private Point initPoint;
    private float[] coords;
    private float imgViewWidth, imgViewHeight;
    private float offsetX, offsetY;
    private float scale;
    private int radius;
    private int groupId = 2;
    private int dotId = -1;
    private int dotRds;
    private boolean isBoundary;
    private int toolbarHeight;


    public DrawEditorView(Context context) {
        super(context);
        this.context = context;
        init();
    }

    public DrawEditorView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this.context = context;
        init();
    }
    public DrawEditorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
        init();
    }
    public void setToolbarHeight(int height) {
        toolbarHeight = height;
    }

    private void init() {
        setFocusable(true);
        paint = new Paint();
        canvasPaint = new Paint();

        Xfermode xfermode = new PorterDuffXfermode(PorterDuff.Mode.CLEAR);
        canvasPaint.setColor(Color.parseColor("#AA000000"));

        paint.setAntiAlias(true);
        paint.setDither(true);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FFFFFF"));
        paint.setXfermode(xfermode);

        p1 = new Point();
        p2 = new Point();
        p3 = new Point();
        p4 = new Point();

        boundaryRectF = new RectF();
        cropRectF = new RectF();
        coords = new float[4];
        isBoundary = true;

        arrDots = new ArrayList<>();
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

    }

    @Override
    public void onSizeChanged(int newX, int newY, int oldX, int oldY) {
        p1.x = (newX - INIT_SIZE) / 2;
        p1.y = (newY - toolbarHeight - INIT_SIZE) / 2;
        p2.x = p1.x + INIT_SIZE;
        p2.y = p1.y;
        p3.x = p1.x + INIT_SIZE;
        p3.y = p1.y + INIT_SIZE;
        p4.x = p1.x;
        p4.y = p1.y + INIT_SIZE;

        radius = INIT_SIZE / 2;

        arrDots.add(0, new EdgeDots(context, R.drawable.reddot, p1, 0));
        arrDots.add(1, new EdgeDots(context, R.drawable.reddot, p2, 1));
        arrDots.add(2, new EdgeDots(context, R.drawable.reddot, p3, 2));
        arrDots.add(3, new EdgeDots(context, R.drawable.reddot, p4, 3));

        super.onSizeChanged(newX, newY, oldX, oldY);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawPaint(canvasPaint);
        int cx, cy;
        for(EdgeDots dot : arrDots) canvas.drawBitmap(dot.getBitmap(), dot.getX(), dot.getY(), null);

        dotRds = arrDots.get(0).getDotWidth() / 2;
        if (groupId == 1) {
            if(p1.x < p3.x && p1.y < p3.y) {
                coords[0] = p1.x + dotRds;
                coords[1] = p1.y + dotRds;
                coords[2] = p3.x + dotRds;
                coords[3] = p3.y + dotRds;

                cx = p1.x + dotRds + radius;
                cy = p3.y + dotRds - radius;
            } else {
                coords[0] = p3.x + dotRds;
                coords[1] = p3.y + dotRds;
                coords[2] = p1.x + dotRds;
                coords[3] = p1.y + dotRds;

                cx = p1.x + dotRds - radius;
                cy = p3.y + dotRds + radius;
            }
        } else {
            if(p2.x > p4.x && p2.y < p4.y){
                coords[0] = p4.x + dotRds;
                coords[1] = p2.y + dotRds;
                coords[2] = p2.x + dotRds;
                coords[3] = p4.y + dotRds;

                cx = p2.x + dotRds - radius;
                cy = p4.y + dotRds - radius;
            } else {
                coords[0] = p2.x + dotRds;
                coords[1] = p4.y + dotRds;
                coords[2] = p4.x + dotRds;
                coords[3] = p2.y + dotRds;

                cx = p2.x + dotRds + radius;
                cy = p4.y + dotRds + radius;
            }
        }

        cropRectF.set(coords[0], coords[1], coords[2], coords[3]);
        isBoundary = boundaryRectF.contains(cropRectF);
        canvas.drawCircle(cx, cy, radius, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {

        int X = (int)(event.getX());
        int Y = (int)(event.getY());
        int action = event.getAction();

        radius = (groupId == 1) ? Math.abs(p2.x - p4.x) / 2 : Math.abs(p1.x - p3.x) / 2;
        isBoundary = boundaryRectF.contains(cropRectF);

        switch(action) {
            case MotionEvent.ACTION_DOWN:
                initPoint = new Point(X, Y);
                dotId = -1;

                for(EdgeDots dot : arrDots) {
                    int dotX = dot.getX() + dot.getDotWidth() / 2;
                    int dotY = dot.getY() + dot.getDotHeight() / 2;

                    double dotRadius = Math.sqrt(((dotX - X) * (dotX - X) + (dotY - Y) * (dotY - Y)));
                    if(dotRadius < dot.getDotWidth()) {
                        dotId = dot.getID();
                        groupId = (dotId == 1 || dotId == 3) ? 2 : 1;
                        break;
                    }
                }

                break;

            case MotionEvent.ACTION_MOVE:
                if(dotId > -1) {
                    int prevX = arrDots.get(dotId).getX();
                    int prevY = arrDots.get(dotId).getY();
                    arrDots.get(dotId).setX(X);
                    arrDots.get(dotId).setY(Y);
                    int diffXY = (groupId == 1) ? arrDots.get(dotId).getX() - prevX :
                            prevX - arrDots.get(dotId).getX();
                    arrDots.get(dotId).setY(prevY + diffXY);

                    switch(dotId) {
                        case 0:
                            arrDots.get(1).setY(arrDots.get(0).getY());
                            arrDots.get(3).setX(arrDots.get(0).getX());
                            break;
                        case 1:
                            arrDots.get(0).setY(arrDots.get(1).getY());
                            arrDots.get(2).setX(arrDots.get(1).getX());
                            break;
                        case 2:
                            arrDots.get(3).setY(arrDots.get(2).getY());
                            arrDots.get(1).setX(arrDots.get(2).getX());
                            break;
                        case 3:
                            arrDots.get(2).setY(arrDots.get(3).getY());
                            arrDots.get(0).setX(arrDots.get(3).getX());
                            break;
                    }

                } else {
                    if(initPoint != null) {
                        int diffX = X - initPoint.x;
                        int diffY = Y - initPoint.y;
                        initPoint.x = X;
                        initPoint.y = Y;

                        for (EdgeDots dot : arrDots) {
                            dot.moveX(diffX);
                            dot.moveY(diffY);
                        }
                    }


                }

                invalidate();
                break;

            case MotionEvent.ACTION_UP:
                if(!isBoundary) {
                    if(coords[0] < offsetX) for(EdgeDots dot : arrDots) dot.moveX((int)(offsetX - coords[0] + 1));
                    if(coords[1] < offsetY) for(EdgeDots dot : arrDots) dot.moveY((int)(offsetY - coords[1] + 1));
                    if(coords[2] > imgViewWidth - offsetX) for(EdgeDots dot : arrDots) dot.moveX((int)(imgViewWidth - offsetX - coords[2] - 1));
                    if(coords[3] > imgViewHeight - offsetY) for(EdgeDots dot : arrDots) dot.moveY((int)(imgViewHeight - offsetY - coords[3] - 1));
                    invalidate();
                }

                performClick();
                break;
        }


        invalidate();
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }



    /**
     * setScaleMatrix is to scale up or down the original image source to fit it to the view.
     * @param uri to locate the image source
     * @param imageView to display the image
     *
     *
     */

    public void setScaleMatrix(DisplayMetrics metrics, Uri uri, ImageView imageView){
        imgViewWidth = imageView.getWidth();
        imgViewHeight = imageView.getHeight();

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        opts.inScreenDensity = metrics.densityDpi;
        opts.inTargetDensity =  metrics.densityDpi;

        try {BitmapFactory.decodeStream(context.getContentResolver().openInputStream(uri), null, opts);}
        catch(IOException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        int inSampleSize = getSampleSize(opts);
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = inSampleSize;

        try {
            mBitmap = BitmapFactory.decodeStream(context.getContentResolver().openInputStream(uri), null, opts);
        } catch(IOException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            } 
        }

        if(mBitmap == null) return;
        scale = Math.min(imgViewWidth / mBitmap.getWidth(), imgViewHeight / mBitmap.getHeight());

        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        offsetX = (imgViewWidth - mBitmap.getWidth() * scale) / 2;
        offsetY = (imgViewHeight - mBitmap.getHeight() * scale) / 2;
        matrix.postTranslate(offsetX, offsetY);

        imageView.setImageMatrix(matrix);
        imageView.setImageBitmap(mBitmap);
        boundaryRectF.set(offsetX, offsetY, imgViewWidth - offsetX, imgViewHeight - offsetY);
    }

    private int getSampleSize(BitmapFactory.Options opts) {
        int bmpWidth = opts.outWidth;
        int bmpHeight = opts.outHeight;
        int reqWidth = (int)imgViewWidth / 2;
        int reqHeight = (int)imgViewWidth / 2;
        int inSampleSize = 1;

        if(bmpWidth > reqWidth || bmpHeight > reqHeight) {
            final int halfHeight = bmpHeight / 2;
            final int halfWidth = bmpWidth / 2;
            while((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }

        return inSampleSize;
    }

    public Bitmap getCroppedBitmap() {
        if(!isBoundary) {
            String msg = context.getString(R.string.pref_img_outofbounds);
            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            return null;
        }

        Matrix cropMatrix = new Matrix();
        float left, top, right, bottom;

        if(groupId == 1) {
            left = (p1.x < p3.x)? (p1.x + dotRds - offsetX) / scale  : (p3.x + dotRds - offsetX) / scale;
            top = (p1.y < p3.y)? (p1.y + dotRds - offsetY) / scale  : (p3.y + dotRds - offsetY) / scale;
            right = (p1.x < p3.x)? (p3.x + dotRds - offsetX) /scale : (p1.x + dotRds - offsetX) / scale;
            bottom = (p1.y < p3.y)? (p3.y + dotRds - offsetY) / scale : (p1.y + dotRds - offsetY) / scale;

        } else {
            left = (p2.x > p4.x)? (p4.x + dotRds - offsetX) / scale : (p2.x + dotRds - offsetX) / scale;
            top = (p2.y < p4.y)? (p2.y + dotRds - offsetY) / scale : (p4.y + dotRds - offsetY) / scale;
            right = (p2.x > p4.x)? (p4.x + dotRds - offsetX) / scale : (p2.x + dotRds - offsetX) /scale;
            bottom = (p2.y < p4.y)? (p4.y + dotRds - offsetY) / scale : (p2.y + dotRds - offsetY) / scale;
        }

        RectF scaledRectF = new RectF(left, top, right, bottom);
        cropMatrix.mapRect(scaledRectF);
        float dest = (radius * 2) / scale;

        return Bitmap.createBitmap(mBitmap, (int)left, (int)top, (int)dest, (int)dest, cropMatrix, false);
    }

    private static class EdgeDots {
        private final Bitmap bitmap;
        private final Point point;
        private final int id;

        EdgeDots(Context context, int resId, Point point, int id) {
            this.id = id;
            this.point = point;
            bitmap = BitmapFactory.decodeResource(context.getResources(), resId);
        }

        int getDotWidth() {
            return bitmap.getWidth();
        }

        int getDotHeight() {
            return bitmap.getHeight();
        }

        Bitmap getBitmap() {
            return bitmap;
        }

        int getX() {
            return point.x;
        }
        int getY() {
            return point.y;
        }
        int getID() {
            return id;
        }

        void setX(int x) {
            point.x = x;
        }
        void setY(int y) {
            point.y = y;
        }

        void moveX(int x) {
            point.x = point.x + x;
        }
        void moveY(int y) {
            point.y = point.y + y;
        }
    }

}
