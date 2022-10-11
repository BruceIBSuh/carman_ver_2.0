package com.silverback.carman.adapters;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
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

import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.ServiceManagerDao;
import com.silverback.carman.databinding.ExpenseServiceItemBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class ExpenseSvcItemAdapter extends RecyclerView.Adapter<ExpenseSvcItemAdapter.ViewHolder> {

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseSvcItemAdapter.class);

    private final Context context;
    private final OnParentFragmentListener callback;
    private final JSONArray jsonArray;
    private final DecimalFormat df;
    private final SimpleDateFormat sdf;

    private final SparseArray<ServiceManagerDao.LatestServiceData> sparseArray;
    public boolean[] arrCheckedState;
    public int[] arrItemCost;
    public String[] arrItemMemo;

    private final String unit;
    private final String month;
    private final int curMileage;
    private final int safeColor;
    private final int warningColor;
    private int option;
    private long lastTime;
    private int lastMileage;

    // Listener to communicate b/w the parent fragment and the recyclerview adapter to get the values
    // from the service item recyclerview.
    public interface OnParentFragmentListener {
        void setItemPosition(int position);
        void subtractCost(int value);
        int getCurrentMileage();
        long getInitTime();
    }

    // Constructor
    public ExpenseSvcItemAdapter(Context context, JSONArray json, int opt,
                                 OnParentFragmentListener callback)
    {
        super();
        this.context = context;
        this.callback = callback;
        this.jsonArray = json;
        this.option = opt;

        // Fields
        unit = context.getResources().getString(R.string.unit_km);
        month = context.getResources().getString(R.string.unit_month);
        safeColor = ContextCompat.getColor(context, R.color.pbSafe);
        warningColor = ContextCompat.getColor(context, R.color.pbWarning);
        curMileage = callback.getCurrentMileage();
        /*
        lastMileage = 0;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MONTH,  -6);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        lastTime = cal.getTimeInMillis();
        log.i("init and current time: %s, %s", lastTime, System.currentTimeMillis());
        */

        sdf = new SimpleDateFormat(context.getResources().getString(R.string.date_format_2), Locale.KOREAN);
        df = BaseActivity.getDecimalFormatInstance();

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

        // Take the divider consideration into calculating the height.
        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(binding.getRoot().getLayoutParams());
        params.setMargins(0, 0, 0, Constants.DIVIDER_HEIGHT_EXPENSE);
        binding.getRoot().setLayoutParams(params);

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.binding.tvItemName.setText(jsonArray.optJSONObject(position).optString("name"));
        holder.binding.chkbox.setChecked(arrCheckedState[position]);
        holder.binding.chkbox.setOnCheckedChangeListener((buttion, isChecked) -> {
            final int pos = holder.getBindingAdapterPosition();
            log.i("Binding position: %s, %s", position, pos);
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
            setServiceHistory(holder, lastTime, lastMileage);
        } else {
            log.i("item: %s", jsonArray.optJSONObject(position).optString("name"));
            holder.binding.tvLastService.setText("");
            lastMileage = 0;
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.MONTH,  -6);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            lastTime = cal.getTimeInMillis();
        }
        /*
        else {
            try {
                lastMileage = Integer.parseInt(jsonArray.optJSONObject(position).getString("mileage"));
                holder.binding.tvLastService.setText("");
            } catch (JSONException e) { e.printStackTrace();}
        }

         */

        // Set the default values of mileage and month and animate the progressbar based on it.
        setPeriodByOption(holder, position, lastMileage, lastTime);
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
                } else if(payload instanceof ServiceManagerDao.LatestServiceData) {
                    log.i("LatestVerviceData:");
                    ServiceManagerDao.LatestServiceData data = (ServiceManagerDao.LatestServiceData)payload;
                    sparseArray.put(position, data);
                    setServiceHistory(holder, data.dateTime, data.mileage);
                    setPeriodByOption(holder, position, data.mileage, data.dateTime);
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
        log.i("partial binding for progressbar: %s, %s", sparseArray.size(), option);
        this.option = option;
        //notifyItemRangeChanged(0, jsonArray.length(), option);
        notifyItemRangeChanged(0, jsonArray.length());
    }

    private void setServiceHistory(ViewHolder holder, long dateTime, int miles) {
        String date = sdf.format(dateTime);
        String mileage = df.format(miles);
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        ssb.append(date).append(" ").append(mileage).append("km");
        int color = ContextCompat.getColor(context, android.R.color.holo_orange_dark);

        int flag = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE;
        if(option == 0) ssb.setSpan(new ForegroundColorSpan(color), date.length(), ssb.length(), flag);
        else if(option == 1) ssb.setSpan(new ForegroundColorSpan(color), 0, date.length(), flag);

        holder.binding.tvLastService.setText(ssb);
    }

    private void setPeriodByOption(ViewHolder holder, final int position, int lastMileage, long lastTime) {
        JSONObject jsonObject = jsonArray.optJSONObject(position);
        final int defaultMileage = jsonObject.optInt("mileage");
        final int defaultMonth = jsonObject.optInt("month");
        int lapse = 0;
        int maxValue = 0;

        final int flag = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE;
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        String mileageUnit = df.format(defaultMileage) + unit;
        String monthUnit = jsonObject.optInt("month") + month;
        ssb.append(mileageUnit).append(" / ").append(monthUnit);
        int color = ContextCompat.getColor(context, android.R.color.holo_orange_dark);

        // Service option label and the inital values should differ according to the service option.
        if (option == 0) { // Mileage
            ssb.setSpan(new ForegroundColorSpan(color), 0, mileageUnit.length(), flag);
            lapse = Math.min(curMileage - lastMileage, defaultMileage);
            maxValue = defaultMileage;
            log.i("mileage lapse: %s, %s, %s", position, lastMileage, lapse);

        } else if (option == 1) { // Month
            ssb.setSpan(new ForegroundColorSpan(color), mileageUnit.length() + 3, ssb.length(), flag);
            maxValue = defaultMonth * 30;// * 24 * 60;
            long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - lastTime);
            //lapse = (int)Math.min(((System.currentTimeMillis() - lastTime) / (1000 * 60 * 60 * 24)), maxValue);
            lapse = (int)Math.min(days, maxValue);
            log.i("lapse time: %s, %s", lapse, maxValue);

        }

        holder.binding.tvDefaultPeriod.setText(ssb);
        setServiceProgressBar(holder, lapse, maxValue);
    }



    private synchronized void setServiceProgressBar(ViewHolder holder, int lapse, int maxValue) {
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
    private static class ProgressBarAnimation extends Animation {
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
