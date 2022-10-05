package com.silverback.carman.adapters;

import android.animation.ValueAnimator;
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
import android.widget.CheckBox;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.ServiceManagerDao;
import com.silverback.carman.databinding.ExpenseServiceItemBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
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

    private final OnParentFragmentListener callback;
    private final JSONArray jsonArray;
    private final DecimalFormat df;
    private final SimpleDateFormat sdf;

    private final SparseArray<ServiceManagerDao.LatestServiceData> sparseArray;
    public boolean[] arrCheckedState;
    public int[] arrItemCost;
    public String[] arrItemMemo;

    // Fields
    private String format, unit, month;
    private int curMileage;
    private int safeColor, warningColor;
    private int option;

    // Listener to communicate b/w the parent fragment and the recyclerview adapter to get the values
    // from the service item recyclerview.
    public interface OnParentFragmentListener {
        void setItemPosition(int position);
        void subtractCost(int value);
        int getCurrentMileage();
    }

    // Constructor
    public ExpenseSvcItemAdapter(JSONArray jsonArray, int option, OnParentFragmentListener callback) {
        super();
        this.callback = callback;
        this.jsonArray = jsonArray;
        this.option = option;

        df = BaseActivity.getDecimalFormatInstance();
        sdf = new SimpleDateFormat("yy.MM.dd(E)HH:mm", Locale.getDefault());
        arrCheckedState = new boolean[jsonArray.length()];
        arrItemCost = new int[jsonArray.length()];
        arrItemMemo = new String[jsonArray.length()];
        sparseArray = new SparseArray<>();


    }

    protected static class ViewHolder extends RecyclerView.ViewHolder {
        ExpenseServiceItemBinding binding;
        ViewHolder(ExpenseServiceItemBinding binding){
            super(binding.getRoot());
            this.binding = binding;
            // Take the divider consideration into calculating the height.
            ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(itemView.getLayoutParams());
            params.setMargins(0, 0, 0, Constants.DIVIDER_HEIGHT_EXPENSE);
            itemView.setLayoutParams(params);
        }


        void animSlideUpAndDown(View target, int startValue, int endValue) {
            // Convert dp to int
            int convEndValue = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, endValue, target.getResources().getDisplayMetrics());
            int convStartValue = (int)TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, startValue, target.getResources().getDisplayMetrics());


            ViewGroup.LayoutParams params = binding.layoutInputData.getLayoutParams();
            ValueAnimator animSlide = ValueAnimator.ofInt(convStartValue, convEndValue);
            animSlide.addUpdateListener(valueAnimator -> {
                //target.getLayoutParams().height = (Integer)valueAnimator.getAnimatedValue();
                // target.requestLayout();
                params.height = (Integer)valueAnimator.getAnimatedValue();
                binding.layoutInputData.setLayoutParams(params);
            });

            animSlide.setDuration(500);
            animSlide.start();
        }

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ExpenseServiceItemBinding binding = ExpenseServiceItemBinding.inflate(inflater, parent, false);
        // Set initial values.
        format = parent.getResources().getString(R.string.date_format_2);
        unit = parent.getResources().getString(R.string.unit_km);
        month = parent.getResources().getString(R.string.unit_month);
        safeColor = ContextCompat.getColor(parent.getContext(), R.color.pbSafe);
        warningColor = ContextCompat.getColor(parent.getContext(), R.color.pbWarning);
        curMileage = callback.getCurrentMileage();

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        log.i("full binding");
        JSONObject jsonObject = jsonArray.optJSONObject(position);
        final int defaultMileage = jsonObject.optInt("mileage");
        final int defaultMonth = jsonObject.optInt("month");
        long lastTime = 0;
        int lastMileage = 0;
        int maxValue = 0;
        int lapse = 0;

        holder.binding.tvItemName.setText(jsonObject.optString("name"));
        holder.binding.chkbox.setChecked(arrCheckedState[position]);
        holder.binding.chkbox.setOnCheckedChangeListener((buttion, isChecked) -> {
            final int pos = holder.getBindingAdapterPosition();
            arrCheckedState[pos] = isChecked;
            if(isChecked) {
                callback.setItemPosition(pos);
                calcLayoutMargin(holder);
                holder.animSlideUpAndDown(holder.binding.layoutInputData, 0, 80);

            } else {
                callback.subtractCost(arrItemCost[pos]);
                holder.animSlideUpAndDown(holder.binding.layoutInputData, 80, 0);
                holder.binding.tvItemCost.setText("0");
                holder.binding.tvItemMemo.setText("");
            }
        });

        // Retain the values of service cost and memo when rebound.
        if (arrCheckedState[position]) {
            holder.binding.tvItemCost.setText(df.format(arrItemCost[position]));
            holder.binding.tvItemMemo.setText(arrItemMemo[position]);
        }

        // SparseArray should be used to sync the adapter w/ the db, the data of which are set by
        // setServiceData() defined below. It is because the data from the db are not guaranteed
        // in order by the loop index.
        if(sparseArray.get(position) != null) {
            lastMileage = sparseArray.get(position).mileage;
            lastTime = sparseArray.get(position).dateTime;
            log.i("last time in sparseArray: %s", lastTime);
            String date = BaseActivity.formatMilliseconds(format, lastTime);
            String mileage = df.format(lastMileage);
            holder.binding.tvLastService.setText(String.format("%s %s%s", date, mileage, unit));
        } else holder.binding.tvLastService.setText("");

        SpannableStringBuilder ssb = new SpannableStringBuilder();
        String mileageUnit = df.format(defaultMileage) + unit;
        String monthUnit = jsonObject.optInt("month") + month;
        ssb.append(mileageUnit).append("/").append(monthUnit);
        // Service option label and the inital values should differ according to the service option.
        if (option == 0) { // Mileage
            ssb.setSpan(new StyleSpan(Typeface.BOLD), //new ForegroundColorSpan(Color.RED),
                    0, mileageUnit.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            lapse = Math.min(curMileage - lastMileage, defaultMileage);
            maxValue = defaultMileage;
            log.i("mileage lapse: %s, %s", lapse, maxValue);

        } else if (option == 1) { // Month
            ssb.setSpan(new StyleSpan(Typeface.BOLD), //new ForegroundColorSpan(Color.RED),
                    mileageUnit.length() + 1, ssb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            lapse = (int)(Math.min(System.currentTimeMillis() - lastTime, maxValue) / (1000 * 60));
            maxValue = defaultMonth * 30 * 24 * 60;
            log.i("Time lapse: %s, %s", lapse, maxValue);
        }

        holder.binding.tvDefaultPeriod.setText(ssb);
        setServiceProgressBar(holder, lapse, maxValue);
    }

    /*
     * Partial Bind: onBindViewHolder(holder, pos, payloads) vs Full bind: onBindViewHolder(holder, pos)
     * The payloads parameter is a merge list from notifyItemChanged(int, Object) or
     * notifyItemRangeChanged(int, int, Object).
     * If the payloads list is not empty, the ViewHolder is currently bound to old data and
     * Adapter may run an efficient partial update using the payload info. If the payload is empty,
     * Adapter must run a full bind. Adapter should not assume that the payload passed in notify methods
     * will be received by onBindViewHolder()
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads){
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            for(Object payload: payloads) {
                // Service cost holder.binding.layoutInputData.setVisibility(View.GONE);
                if(payload instanceof SparseIntArray) {
                    log.i("SparseIntArray");
                    SparseIntArray data = (SparseIntArray)payload;
                    holder.binding.tvItemCost.setText(df.format(data.valueAt(0)));
                    arrItemCost[position] = data.valueAt(0);
                // Service memo
                } else if(payload instanceof SparseArray<?>) {
                    log.i("SparseArray<?>");
                    SparseArray<?> data = (SparseArray<?>)payload;
                    holder.binding.tvItemMemo.setText(data.valueAt(0).toString());
                    arrItemMemo[position] = data.valueAt(0).toString();

                // Latest servce mileage and month
                } if(payload instanceof ServiceManagerDao.LatestServiceData) {
                    log.i("partial binding for period and progressbar");
                    // Big Bugs due to async issue.
                    ServiceManagerDao.LatestServiceData data = (ServiceManagerDao.LatestServiceData)payload;
                    //String date = BaseActivity.formatMilliseconds(format, data.dateTime);
                    String date = sdf.format(data.dateTime);
                    String mileage = df.format(data.mileage);

                    JSONObject jsonObject = jsonArray.optJSONObject(position);
                    int lapse = 0;
                    int maxValue = 0;

                    if(option == 0) {
                        maxValue = jsonObject.optInt("mileage");
                        final int lastMileage = data.mileage;
                        lapse = Math.min(curMileage - lastMileage, maxValue);

                    } else if(option == 1) {
                        log.i("option changed");
                        final int defaultMonth = jsonObject.optInt("month");
                        maxValue = defaultMonth * 30 * 24 * 60;
                        final long lastTime = data.dateTime;
                        log.i("time lapse: %s, %s", maxValue, lastTime);
                        lapse = (int)(Math.min(System.currentTimeMillis() - lastTime, maxValue) / (1000 * 60));
                    }

                    // Partial Binding of the last service and the ProgressBar
                    holder.binding.tvLastService.setText(String.format("%s %s%s", date, mileage, unit));
                    /*
                    if(serviceOpt == 0) holder.binding.tvLastService.setText(date);
                    else if(serviceOpt == 1) holder.binding.tvLastService.setText(String.format("%s%2s", mileage, unit));
                     */
                    // Set the progress color according to the period / maxMileage ratio.
                    setServiceProgressBar(holder, lapse, maxValue);
                }
            }

        }

    }

    @Override
    public int getItemCount() {
        return jsonArray.length();
    }

    private void calcLayoutMargin(ViewHolder holder) {
        int height = holder.binding.layoutShowData.getMeasuredHeight();
        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams)holder.binding.layoutInputData.getLayoutParams();
        params.topMargin = height;
    }

    public void setServiceOption(int option) {
        log.i("option: %s", option);
        this.option = option;
        notifyItemRangeChanged(0, jsonArray.length());
    }

    // Invoked in RecyclerServiceItemView
    public void setServiceData(int position, ServiceManagerDao.LatestServiceData data) {
        log.i("item position: %s", position);
        sparseArray.put(position, data);
        //notifyDataSetChanged();
        notifyItemChanged(position, data);
    }

    private synchronized void setServiceProgressBar(ViewHolder holder, int lapse, int maxValue) {
        //log.i("progressbar anim: %s, %s", holder.binding.tvItemName.getText(), lapse);
        int progressColor = (lapse >= (maxValue * 0.8))? warningColor : safeColor;
        final ProgressBar pb = holder.binding.progbarServicePeriod;

        Drawable progressDrawable = ((LayerDrawable)pb.getProgressDrawable()).getDrawable(1);
        progressDrawable.setColorFilter(progressColor, PorterDuff.Mode.SRC_IN);

        // Animate the progress
        ProgressBarAnimation pbAnim = new ProgressBarAnimation(pb, 0, lapse);
        pbAnim.setDuration(1000);
        pb.setMax(maxValue);
        pb.startAnimation(pbAnim);

    }

    // ProgressBar Animation class referenced from StackOverflow
    static class ProgressBarAnimation extends Animation {
        private final ProgressBar progressBar;
        private final float from;
        private final float to;

        //ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
        ProgressBarAnimation(ProgressBar progressBar, float from, float to) {
            super();
            this.from = from;
            this.to = to;
            this.progressBar = progressBar;
        }

        @Override
        protected void applyTransformation(float interpolatedTime, Transformation t) {
            super.applyTransformation(interpolatedTime, t);
            float value = from + (to - from) * interpolatedTime;
            progressBar.setProgress((int)value);
        }

    }
}
