package com.silverback.carman.adapters;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.StyleSpan;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.Transformation;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.ServiceManagerDao;
import com.silverback.carman.databinding.ItemviewExpenseSvcitemBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.ServiceProgressTask;
import com.silverback.carman.utils.Constants;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ExpenseSvcItemAdapter extends RecyclerView.Adapter<ExpenseSvcItemAdapter.ViewHolder> {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseSvcItemAdapter.class);

    private enum ServicePeriod { MILEAGE, MONTH }

    private final OnParentFragmentListener callback;
    private ServiceProgressTask progressTask;
    private final JSONArray jsonArray;
    private final DecimalFormat df;
    private final SimpleDateFormat sdf;

    private final SparseArray<ServiceManagerDao.LatestServiceData> sparseArray;
    //private final List<ServiceManagerDao.LatestServiceData> serviceDataList;
    public boolean[] arrCheckedState;
    public int[] arrItemCost;
    public String[] arrItemMemo;

    private final String unit;
    private final String month;
    private final int curMileage;
    private final int safeColor;
    private final int warningColor;
    private long currentTime;
    private long lastTime;
    private int lastMileage;
    private int option;

    // Listener to communicate b/w the parent fragment and the recyclerview adapter to get the values
    // from the service item recyclerview.
    public interface OnParentFragmentListener {
        void setItemPosition(int position);
        void addItemCost(String itemName, View view);
        void subtractCost(int value);
        int getCurrentMileage();
        long getInitTime();
        void setItemMemoTitle(String itemName, View view);

    }

    // Constructor
    public ExpenseSvcItemAdapter(Context context, JSONArray jsonArray, int option,
                                 OnParentFragmentListener callback)
    {
        super();
        this.callback = callback;
        this.jsonArray = jsonArray;
        this.option = option;
        //this.period = ServicePeriod.values()[option];

        unit = context.getResources().getString(R.string.unit_km);
        month = context.getResources().getString(R.string.unit_month);
        //spanColor = ContextCompat.getColor(context, android.R.color.holo_red_light);
        safeColor = ContextCompat.getColor(context, R.color.pbSafe);
        warningColor = ContextCompat.getColor(context, R.color.pbWarning);
        curMileage = callback.getCurrentMileage();
        //initTime = callback.getInitTime();

        //serviceDataList = new ArrayList<>();
        sparseArray = new SparseArray<>();
        sdf = new SimpleDateFormat(context.getResources().getString(R.string.date_format_2), Locale.KOREAN);
        df = BaseActivity.getDecimalFormatInstance();

        arrCheckedState = new boolean[jsonArray.length()];
        arrItemCost = new int[jsonArray.length()];
        arrItemMemo = new String[jsonArray.length()];
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ItemviewExpenseSvcitemBinding binding;
        ViewHolder(ItemviewExpenseSvcitemBinding binding){
            super(binding.getRoot());
            this.binding = binding;
        }

        public ProgressBar getServiceProgressBar() {
            return binding.progbar;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemviewExpenseSvcitemBinding binding = ItemviewExpenseSvcitemBinding.inflate(inflater, parent, false);

        // Must take the divider consideration into calculating the height.
        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(binding.getRoot().getLayoutParams());
        params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_EXPENSE);
        binding.getRoot().setLayoutParams(params);

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final String itemName = jsonArray.optJSONObject(position).optString("name");
        holder.binding.tvItemName.setText(itemName);
        holder.binding.chkbox.setChecked(arrCheckedState[position]);

        holder.binding.chkbox.setOnCheckedChangeListener((chkbox, isChecked) -> {
            final int pos = holder.getBindingAdapterPosition();
            arrCheckedState[pos] = isChecked;

            if(isChecked) {
                animSlideUpAndDown(holder.binding.layoutInputData, 0, 85);
                calcLayoutMargin(holder);

                // Get the item name and pass it to the fragment for setting the memo didalog title
                callback.setItemPosition(pos);
                holder.binding.tvItemCost.setOnClickListener(v -> callback.addItemCost(itemName, v));
                holder.binding.tvItemMemo.setOnClickListener(v -> callback.setItemMemoTitle(itemName, v));

            } else {
                callback.subtractCost(arrItemCost[pos]);
                holder.binding.tvItemCost.setText("0");
                holder.binding.tvItemMemo.setText("");
                animSlideUpAndDown(holder.binding.layoutInputData, 85, 0);
                holder.binding.tvItemMemo.setText(null);
            }
        });

        // Retain the service cost and memo when rebound.
        if (arrCheckedState[position]) {
            holder.binding.tvItemCost.setText(df.format(arrItemCost[position]));
            holder.binding.tvItemMemo.setText(arrItemMemo[position]);
        }

        // Retain the last service history with the mileage and time when it is rebound
        if(sparseArray.get(position) != null) {
        //if(sparseArray.indexOfKey(position) > 0) {
            lastMileage = sparseArray.get(position).mileage;
            lastTime = sparseArray.get(position).dateTime;
            setServiceHistory(holder, lastTime, lastMileage);
        } else {
            lastMileage = 0;
            lastTime = callback.getInitTime();
            holder.binding.tvLastService.setText("");
        }

        setPeriodByOption(holder, lastTime, lastMileage);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads){
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            for(Object payload: payloads) {
                /*
                if(payload instanceof SparseIntArray) {
                    SparseIntArray data = (SparseIntArray) payload;
                    holder.binding.tvItemCost.setText(df.format(data.valueAt(0)));
                    arrItemCost[position] = data.valueAt(0);

                 */
                if(payload instanceof Integer) {
                    arrItemCost[position] = (Integer)payload;
                } else if(payload instanceof String) {
                    String serviceMemo = (String) payload;
                //} else if(payload instanceof SparseArray<?>) {
                    //SparseArray<?> data = (SparseArray<?>)payload;
                    //holder.binding.tvItemMemo.setText(data.valueAt(0).toString());
                    //arrItemMemo[position] = data.valueAt(0).toString();
                    holder.binding.tvItemMemo.setText(serviceMemo);
                    arrItemMemo[position] = serviceMemo;

                } else if(payload instanceof ServiceManagerDao.LatestServiceData) {
                    ServiceManagerDao.LatestServiceData data = (ServiceManagerDao.LatestServiceData)payload;
                    lastMileage = data.mileage;
                    lastTime = data.dateTime;
                    setServiceHistory(holder, lastTime, lastMileage);
                    setPeriodByOption(holder, lastTime, lastMileage);
                }
            }

        }

    }

    @Override
    public int getItemCount() {
        return jsonArray.length();
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
       if(progressTask != null) progressTask = null;
    }

    // When an service item is checked, slide down the price and memo input to be ready to input.
    private void animSlideUpAndDown(View target, int startValue, int endValue) {
        // Convert dp to int
        int convEndValue = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, endValue, target.getResources().getDisplayMetrics());
        int convStartValue = (int)TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, startValue, target.getResources().getDisplayMetrics());

        ViewGroup.LayoutParams params = target.getLayoutParams();
        ValueAnimator animSlide = ValueAnimator.ofInt(convStartValue, convEndValue);
        animSlide.setDuration(500);

        animSlide.addUpdateListener(valueAnimator -> {
            params.height = (Integer)valueAnimator.getAnimatedValue();
            target.setLayoutParams(params);
        });

        animSlide.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(@NonNull Animator animation) {
                super.onAnimationEnd(animation);
                log.i("ValueAnimator.onAnimationEnd: %s", endValue);
                if(endValue > 0) {
                    params.height = WRAP_CONTENT;
                    target.setLayoutParams(params);
                    //target.requestLayout();
                }
            }
        });


        animSlide.start();
    }

    private void calcLayoutMargin(ViewHolder holder) {
        int height = holder.binding.layoutShowData.getMeasuredHeight();
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams)
                holder.binding.layoutInputData.getLayoutParams();
        params.topMargin = height;
    }

    public void setSvcPeriodOption(int option) {
        this.option = option;
        //this.period = ServicePeriod.values()[option];

        if(option == ServicePeriod.MONTH.ordinal()) currentTime = System.currentTimeMillis();
        notifyItemRangeChanged(0, jsonArray.length());
    }

    // Retrieve the service history from the room in the parent fragment and set it to the adapter,
    // then invoke the partial binding to update the recyclerview.
    public void setLatestService(final int position, ServiceManagerDao.LatestServiceData data) {
        log.i("update the latest service history: %s, %s", position, data);
        if(data != null) sparseArray.put(position, data);
        notifyItemChanged(position, data);
    }


    private void setServiceHistory(ViewHolder holder, final long dateTime, final int miles) {
        String date = sdf.format(dateTime);
        String mileage = df.format(miles);
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        ssb.append(date).append(String.format("%1s", "")).append(mileage).append("km");
        int flag = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE;

        switch(ServicePeriod.values()[option]) {
            case MILEAGE:
                //ssb.setSpan(new ForegroundColorSpan(spanColor), date.length(), ssb.length(), flag);
                ssb.setSpan(new StyleSpan(Typeface.BOLD), date.length() + 1, ssb.length(), flag);
                break;
            case MONTH:
                //ssb.setSpan(new ForegroundColorSpan(spanColor), 0, date.length(), flag);
                ssb.setSpan(new StyleSpan(Typeface.BOLD), 0, date.length(), flag);
                break;
        }

        holder.binding.tvLastService.setText(ssb);
    }


    private void setPeriodByOption(final ViewHolder holder, long lastTime, int lastMileage) {
        JSONObject jsonObject = jsonArray.optJSONObject(holder.getBindingAdapterPosition());
        final int defaultMileage = jsonObject.optInt("mileage");
        final int defaultMonth = jsonObject.optInt("month");
        int lapse = 0;
        int maxValue = 0;

        final int flag = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE;
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        String mileageUnit = df.format(defaultMileage) + unit;
        String monthUnit = jsonObject.optInt("month") + month;
        ssb.append(mileageUnit).append(" / ").append(monthUnit);

        switch(ServicePeriod.values()[option]) {
            case MILEAGE:
                ssb.setSpan(new StyleSpan(Typeface.BOLD), 0, mileageUnit.length(), flag);
                //ssb.setSpan(new ForegroundColorSpan(spanColor), 0, mileageUnit.length(), flag);
                maxValue = defaultMileage;
                lapse = Math.min((curMileage - lastMileage), maxValue);
                break;

            case MONTH:
                ssb.setSpan(new StyleSpan(Typeface.BOLD), mileageUnit.length() + 3, ssb.length(), flag);
                //ssb.setSpan(new ForegroundColorSpan(spanColor), mileageUnit.length() + 3, ssb.length(), flag);
                maxValue = defaultMonth * 30;
                int days = (int) ((currentTime - lastTime) / (1000 * 60 * 60 * 24));
                lapse = Math.min(days, maxValue);
                break;
        }

        // Put the service history in each item if any data exists.
        holder.binding.tvDefaultPeriod.setText(ssb);
        holder.binding.progbar.setMax(maxValue);
        holder.binding.progbar.setProgress(lapse);
        setServiceProgressBar(holder, lapse, maxValue);
    }


    private void setServiceProgressBar(final ViewHolder holder, int lapse, int maxValue) {
        int progColor = (lapse > maxValue * 0.5)? warningColor : safeColor;
        Drawable progressDrawable = ((LayerDrawable)holder.binding.progbar.getProgressDrawable()).getDrawable(1);
        progressDrawable.setColorFilter(progColor, PorterDuff.Mode.SRC_IN);

        // Animate the progress
        ProgressBarAnimation pbAnim = new ProgressBarAnimation(holder, 0, lapse);
        pbAnim.setDuration(1000);
        holder.binding.progbar.setMax(maxValue);
        //holder.binding.progbar.setProgress(lapse);
        holder.binding.progbar.startAnimation(pbAnim);
    }

    // ProgressBar Animation class referenced from StackOverflow
    private static class ProgressBarAnimation extends Animation {
        private final ProgressBar progbar;
        private final float from;
        private final float to;

        //ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
        ProgressBarAnimation(ViewHolder holder, float from, float to) {
            super();
            this.progbar = holder.getServiceProgressBar();
            this.from = from;
            this.to = to;
        }

        @Override
        protected synchronized void applyTransformation(float interpolatedTime, Transformation t) {
            super.applyTransformation(interpolatedTime, t);
            float value = from + (to - from) * interpolatedTime;
            progbar.setProgress((int)value);
        }
    }

}
