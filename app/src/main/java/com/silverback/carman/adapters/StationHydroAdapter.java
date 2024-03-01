package com.silverback.carman.adapters;

import android.content.Context;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import com.silverback.carman.threads.StationHydroStnRunnable;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;


public class StationHydroAdapter extends RecyclerView.Adapter<StationHydroAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroAdapter.class);

    private final int[] drawableRes = {
            android.R.drawable.presence_online,
            android.R.drawable.presence_invisible,
            android.R.drawable.presence_busy,
            android.R.drawable.presence_offline
    };

    private Context context;
    private final OnHydroItemClickListener callback;
    private final AsyncListDiffer<StationHydroStnRunnable.HydroStationModel> mDiffer;
    private final DecimalFormat df;
    private String distUnit;

    private String weekdayBiz, weekendBiz;
    private final int today;
    private final String currentTime;
    private final String holiday;
    private boolean isDayoff;
    private int state;

    public interface OnHydroItemClickListener {
        void onHydroItemClicked(int position);
    }

    public StationHydroAdapter(Context context, String holiday,
                               OnHydroItemClickListener callback) {
        this.context = context;
        this.callback = callback;
        this.df = (DecimalFormat) NumberFormat.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_HYDRO);
        Calendar cal = Calendar.getInstance();

        this.holiday = holiday;
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        today = cal.get(Calendar.DAY_OF_WEEK);
        currentTime = sdf.format(cal.getTime());
    }

    public void setHydroStationList(List<StationHydroStnRunnable.HydroStationModel> hydroList) {
        mDiffer.submitList(Lists.newArrayList(hydroList));
    }

    protected class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerHydroBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerHydroBinding.bind(itemView);
        }

        void bindHydroItem(StationHydroStnRunnable.HydroStationModel obj) {
            binding.tvHydroName.setText(obj.hydroName);
            if(obj.getChargeCapa() > 0) {
                String capa = String.valueOf(obj.getChargeCapa());
                String unit = context.getString(R.string.unit_vehicle);
                binding.tvChgrNum.setText(String.format("%s%s", capa, unit));
            } else binding.tvChgrNum.setText("n/a");

            binding.tvHydroPrice.setText(String.format("%s%s / %s", df.format(obj.hydroPrice), context.getString(R.string.unit_won), context.getString(R.string.unit_kg)));

            float distance = Math.round((float) obj.getDistance() / 100) / 10f;
            binding.tvHydroDistance.setText(df.format(distance).concat(distUnit));

            weekdayBiz = (TextUtils.isEmpty(obj.mondayOpen)) ?
                    String.format("%s-%s", obj.tuesdayOpen, obj.tuesdayClose) :
                    String.format("%s-%s", obj.mondayOpen, obj.mondayClose);
            binding.tvValueWeekday.setText(weekdayBiz);

            weekendBiz = (TextUtils.isEmpty(obj.satOpen)) ?
                    String.format("%s-%s", obj.sunOpen, obj.sunClose) :
                    String.format("%s-%s", obj.satOpen, obj.satClose);

            if (obj.satOpen == null && obj.sunOpen == null) {
                binding.tvLabelWeekend.setVisibility(View.GONE);
                binding.tvValueWeekend.setVisibility(View.GONE);
            } else binding.tvValueWeekend.setText(weekendBiz);

            StringBuilder sb = decodeHydroBizCode(obj.bizDayCode);
            String dayoff = (sb.length() == 0) ? context.getString(R.string.yearround) : sb.toString();
            binding.tvValueDayoff.setText(dayoff);

            state = getHydroIndicator(obj.bizDayCode);
            //binding.imgHydroState.setImageResource(state);

            /*
            int operationCode = obj.getOperationCode();
            if(state != drawableRes[2] && operationCode > 0) {
                switch(operationCode) {
                    case 10 -> state = drawableRes[3];
                    case 20 -> state = drawableRes[1];
                    default -> state = drawableRes[0];
                }
            }
            binding.imgHydroState.setImageResource(state);
             */
            log.i("pos state: %s, %s", obj.hydroName, obj.getPosState());
            if(obj.getPosState() != 0) {
                String msg = null;
                switch(obj.getPosState()) {
                    case 1 -> msg = "영업중지";
                    case 2 -> msg = "점검중";
                    case 3 -> msg = "T/T교체중";
                    case 9 -> msg = "기타 고장";
                }

                //binding.imgHydroState.setImageResource(drawableRes[3]);
                state = drawableRes[3];
                binding.tvPosState.setVisibility(View.VISIBLE);
                binding.tvPosState.setText(msg);
            } else binding.tvPosState.setVisibility(View.GONE);

            binding.imgHydroState.setImageResource(state);
        }

        TextView getChargeCapa() { return binding.tvChgrNum; }
        boolean checkDayOff() {
            return isDayoff;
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

        StationHydroStnRunnable.HydroStationModel obj = mDiffer.getCurrentList().get(position);
        holder.bindHydroItem(obj);
        holder.itemView.setOnClickListener(item -> callback.onHydroItemClicked(position));
    }

    @Override
    public void onBindViewHolder(@NonNull StationHydroAdapter.ViewHolder holder, int position,
                                 List<Object>payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            for(Object payload : payloads) {
                if(payload instanceof StationHydroInfoRunnable.HydroInfoModel model) {
                    if(model.chgrCapa > 0) {
                        String capa = String.valueOf(model.chgrCapa);
                        String unit = context.getString(R.string.unit_vehicle);
                        holder.getChargeCapa().setText(String.format("%s%s", capa, unit));
                    } else holder.getChargeCapa().setText("n/a");

                    if(!holder.checkDayOff()) {
                        switch(model.operation) {
                            case 30 -> state = drawableRes[0];
                            case 20 -> state = drawableRes[1];
                            case 10 -> state = drawableRes[3];
                        }
                    }
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    private static final DiffUtil.ItemCallback<StationHydroStnRunnable.HydroStationModel> DIFF_CALLBACK_HYDRO =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull StationHydroStnRunnable.HydroStationModel oldItem,
                        @NonNull StationHydroStnRunnable.HydroStationModel newItem)
                {
                    return oldItem.hashCode() == newItem.hashCode();
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull StationHydroStnRunnable.HydroStationModel oldItem,
                        @NonNull StationHydroStnRunnable.HydroStationModel newItem)
                {
                    return oldItem.hydroId.equals(newItem.hydroId) && oldItem.hydroName.equals(newItem.hydroName);
                }
            };


    private StringBuilder decodeHydroBizCode(String code) {
        enum DAY { Mon, Tues, Wed, Thurs, Fri, Sat, Sun, Holiday }
        String[] days = code.split("(?!^)");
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
                sb.append(" ");
            }
            index++;
        }
        return sb;
    }

    private int getHydroIndicator(String bizDayCode) {
        int daycode = -1;
        switch(today) {
            case 1 -> daycode = 6; case 2 -> daycode = 0; case 3 -> daycode = 1;
            case 4 -> daycode = 2; case 5 -> daycode = 3; case 6 -> daycode = 4;
            case 7 -> daycode = 5;
        }

        String[] days = bizDayCode.split("(?!^)");
        isDayoff = days[daycode].equals("0") || (!TextUtils.isEmpty(holiday) && days[7].equals("0"));
        if(isDayoff) return this.drawableRes[2];

        int curHour = Integer.parseInt(currentTime.trim().substring(0, 2));
        int curMin = Integer.parseInt(currentTime.trim().substring(3, 5));
        String day = (today == 1 || today == 7) ? weekendBiz : weekdayBiz;

        int openHour = Integer.parseInt(day.trim().substring(0, 2));
        int openMin = Integer.parseInt(day.trim().substring(3, 5));
        int closeHour = Integer.parseInt(day.trim().substring(6, 8));
        int closeMin = Integer.parseInt(day.trim().substring(9, 11));

        boolean isOpen = (curHour > openHour) || (curHour == openHour && curMin >= openMin);
        boolean isClose = curHour > closeHour || (curHour == closeHour && curHour > closeMin);

        return (isOpen && !isClose) ? this.drawableRes[0] : this.drawableRes[1];
    }
}
