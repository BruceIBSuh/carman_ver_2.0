package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.collect.Lists;
import com.silverback.carman.R;
import com.silverback.carman.databinding.MainRecyclerHydroBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationHydroInfoRunnable;
import com.silverback.carman.threads.StationHydroRunnable;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;


public class StationHydroAdapter extends RecyclerView.Adapter<StationHydroAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroAdapter.class);

    private Context context;
    private final OnHydroItemClickListener callback;
    private final AsyncListDiffer<StationHydroRunnable.HydroStationModel> mDiffer;
    private final DecimalFormat df;
    private String distUnit;

    private SimpleDateFormat sdf;
    private Calendar cal;
    private String weekdayBiz, weekendBiz;
    private int today, hour, min;
    private String currentTime;

    public interface OnHydroItemClickListener {
        void onHydroItemClicked(int position);
    }

    public StationHydroAdapter(OnHydroItemClickListener callback) {
        this.callback = callback;
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_HYDRO);
        this.df = (DecimalFormat) NumberFormat.getInstance();
        this.cal = Calendar.getInstance();

        sdf = new SimpleDateFormat("HH:mm");
        today = cal.get(Calendar.DAY_OF_WEEK);
        min = cal.get(Calendar.MINUTE);
        currentTime = sdf.format(cal.getTime());
    }

    public void setHydroStationList(List<StationHydroRunnable.HydroStationModel> hydroList) {
        mDiffer.submitList(Lists.newArrayList(hydroList));
    }

    protected class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerHydroBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerHydroBinding.bind(itemView);
        }

        void bindHydroItem(StationHydroRunnable.HydroStationModel obj) {
            //binding.imgHydroState.setImageDrawable(getHydroIndicator(obj));
            binding.tvHydroName.setText(obj.hydroName);
            binding.tvChgrNum.setText(String.format("%s %s", Integer.parseInt(obj.dispenser), context.getString(R.string.unit_chgr)));
            binding.tvHydroPrice.setText(String.format("%s%s / %s", df.format(obj.hydroPrice),
                    context.getString(R.string.unit_won), context.getString(R.string.unit_kg)));

            float distance = Math.round((float)obj.getDistance()/100) / 10f;
            binding.tvHydroDistance.setText(df.format(distance).concat(distUnit));

            weekdayBiz = (TextUtils.isEmpty(obj.mondayOpen))?
                    String.format("%s-%s", obj.tuesdayOpen, obj.tuesdayClose):
                    String.format("%s-%s", obj.mondayOpen, obj.mondayClose);
            binding.tvValueWeekday.setText(weekdayBiz);

            weekendBiz = (TextUtils.isEmpty(obj.satOpen)) ?
                    String.format("%s-%s", obj.sunOpen, obj.sunClose) :
                    String.format("%s-%s", obj.satOpen, obj.satClose);

            if(obj.satOpen == null && obj.sunOpen == null) {
                binding.tvLabelWeekend.setVisibility(View.GONE);
                binding.tvValueWeekend.setVisibility(View.GONE);
            } else binding.tvValueWeekend.setText(weekendBiz);

            StringBuilder sb = decodeHydroBizhour(obj.bizDayCode);
            String dayoff = (sb.length() == 0)?context.getString(R.string.yearround) : sb.toString();
            binding.tvValueDayoff.setText(dayoff);

            // Should do go to partial binding
            //binding.imgHydroState.setImageDrawable(getHydroIndicator(obj));
        }

        void bindHydroInfo(StationHydroInfoRunnable.HydroInfoModel model) {
            int drawableRes = -1;
            switch(model.operation) {
                case 10 -> drawableRes = android.R.drawable.presence_offline;
                case 20 -> drawableRes = android.R.drawable.presence_offline;
                case 30 -> drawableRes = android.R.drawable.presence_online;
            }

            binding.imgHydroState.setImageResource(drawableRes);
        }
    }

    @NonNull
    @Override
    public StationHydroAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        this.distUnit = context.getString(R.string.unit_km);
        View view = LayoutInflater.from(context).inflate(R.layout.main_recycler_hydro, parent, false);
        return new StationHydroAdapter.ViewHolder(view);

    }

    @Override
    public void onBindViewHolder(@NonNull StationHydroAdapter.ViewHolder holder, int position) {
        //StationHydroRunnable.HydroStationModel obj = hydroList.get(position);
        StationHydroRunnable.HydroStationModel obj = mDiffer.getCurrentList().get(position);
        holder.bindHydroItem(obj);
        holder.itemView.setOnClickListener(item -> callback.onHydroItemClicked(position));
    }

    @Override
    public void onBindViewHolder(StationHydroAdapter.ViewHolder holder, int position,
                                 List<Object>payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            for(Object obj : payloads) {
                if(obj instanceof StationHydroInfoRunnable.HydroInfoModel) {
                    StationHydroInfoRunnable.HydroInfoModel model = (StationHydroInfoRunnable.HydroInfoModel)obj;
                    holder.bindHydroInfo(model);
                }
            }

        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    private static final DiffUtil.ItemCallback<StationHydroRunnable.HydroStationModel> DIFF_CALLBACK_HYDRO =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull StationHydroRunnable.HydroStationModel oldItem,
                                               @NonNull StationHydroRunnable.HydroStationModel newItem)
                {
                    return oldItem.hashCode() == newItem.hashCode();
                }

                @Override
                public boolean areContentsTheSame(@NonNull StationHydroRunnable.HydroStationModel oldItem,
                                                  @NonNull StationHydroRunnable.HydroStationModel newItem)
                {
                    return oldItem.hydroId.equals(newItem.hydroId) && oldItem.hydroName.equals(newItem.hydroName);
                }
            };

    private StringBuilder decodeHydroBizhour(String code) {
        enum DAY { Mon, Tues, Wed, Thurs, Fri, Sat, Sun, Holiday }
        char[] arrChar = code.toCharArray();
        String[] days = new String[arrChar.length];
        for(int i = 0; i < days.length; i++) days[i] = Character.toString(arrChar[i]);

        StringBuilder sb = new StringBuilder();
        int index = 0;
        for(String day : days) {
            if(day.equals("0")) {
                switch (DAY.values()[index]) {
                    case Mon -> sb.append("월");case Tues -> sb.append("화");
                    case Wed -> sb.append("수");case Thurs -> sb.append("목");
                    case Fri -> sb.append("금");case Sat -> sb.append("토");
                    case Sun -> sb.append("일");case Holiday -> sb.append("공");
                }
            }
            index++;
        }
        return sb;
    }

    private Drawable getHydroIndicator(StationHydroRunnable.HydroStationModel obj) {
        int daycode = 0;
        switch(today) {
            case 1 -> daycode = 6; case 2 -> daycode = 0; case 3 -> daycode = 1;
            case 4 -> daycode = 2; case 5 -> daycode = 3; case 6 -> daycode = 4;
            case 7 -> daycode = 4; case 8 -> daycode = 5;
        }

        StringBuilder sb = decodeHydroBizhour(obj.bizDayCode);
        // No dayoff
        if(sb.length() == 0) {
            int curHour = Integer.parseInt(currentTime.trim().substring(0, 2));
            int curMin = Integer.parseInt(currentTime.trim().substring(3, 5));

            String day = (today == 1 || today == 7) ? weekendBiz : weekdayBiz;
            int openHour = Integer.parseInt(day.trim().substring(0, 2));
            int openMin = Integer.parseInt(day.trim().substring(3, 5));
            int closeHour = Integer.parseInt(day.trim().substring(6, 8));
            int closeMin = Integer.parseInt(day.trim().substring(9, 11));
            boolean isOpen = curHour > openHour || (curHour == openHour && curMin > openMin);
            boolean isClose = curHour > closeHour || (curHour == closeHour && curHour > closeMin);

            return (isOpen && !isClose)
                    ? context.getDrawable(android.R.drawable.presence_online)
                    : context.getDrawable(android.R.drawable.presence_offline);
        } else {
            String[] days = obj.bizDayCode.split("(?!^)");
            if(days[daycode].equals("0")) {
                return context.getDrawable(android.R.drawable.presence_busy);
            }
        }

        return context.getDrawable(android.R.drawable.presence_online);
    }
}
