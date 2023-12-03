package com.silverback.carman.adapters;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.MainRecyclerHydroBinding;
import com.silverback.carman.threads.StationHydroRunnable;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;


public class StationHydroAdapter extends RecyclerView.Adapter<StationHydroAdapter.ViewHolder> {

    private Context context;
    private final OnHydroItemClickListener callback;
    private List<StationHydroRunnable.HydroStationModel> hydroList;
    private final DecimalFormat df;
    private String distUnit;

    public interface OnHydroItemClickListener {
        void onHydroItemClicked(int position);
    }

    public StationHydroAdapter(OnHydroItemClickListener callback) {
        this.callback = callback;
        this.df = (DecimalFormat) NumberFormat.getInstance();

    }

    public void setHydroStationList(List<StationHydroRunnable.HydroStationModel> hydroList) {
        this.hydroList = hydroList;
    }

    protected class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerHydroBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerHydroBinding.bind(itemView);
        }

        void bindHydroItem(StationHydroRunnable.HydroStationModel obj) {
            binding.tvHydroName.setText(obj.hydroName);
            binding.tvChgrNum.setText(String.format("%s %s", Integer.parseInt(obj.dispenser), context.getString(R.string.unit_chgr)));
            binding.tvHydroPrice.setText(String.format("%s%s / %s", df.format(obj.hydroPrice),
                    context.getString(R.string.unit_won), context.getString(R.string.unit_kg)));

            float distance = Math.round((float)obj.getDistance()/100) / 10f;
            binding.tvHydroDistance.setText(df.format(distance).concat(distUnit));

            String weekday = (TextUtils.isEmpty(obj.mondayOpen))?
                    String.format("%s-%s", obj.tuesdayOpen, obj.tuesdayClose):
                    String.format("%s-%s", obj.mondayOpen, obj.mondayClose);
            binding.tvValueWeekday.setText(weekday);

            String weekend = (TextUtils.isEmpty(obj.satOpen)) ?
                    String.format("%s-%s", obj.sunOpen, obj.sunClose) :
                    String.format("%s-%s", obj.satOpen, obj.satClose);
            if(obj.satOpen == null && obj.sunOpen == null) {
                binding.tvLabelWeekend.setVisibility(View.GONE);
                binding.tvValueWeekend.setVisibility(View.GONE);
            } else binding.tvValueWeekend.setText(weekend);

            binding.tvValueDayoff.setText(decodeHydroBizhour(obj.bizHour));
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
        StationHydroRunnable.HydroStationModel obj = hydroList.get(position);
        holder.bindHydroItem(obj);
        holder.itemView.setOnClickListener(item -> callback.onHydroItemClicked(position));
    }

    @Override
    public int getItemCount() {
        return hydroList.size();
    }

    private String decodeHydroBizhour(String code) {
        enum DAY {Mon,Tues,Wed,Thurs,Fri,Sat,Sun,Holiday}
        char[] arrChar = code.toCharArray();
        String[] days = new String[arrChar.length];
        for(int i = 0; i < days.length; i++) days[i] = Character.toString(arrChar[i]);
        Log.d("days length", String.valueOf(days.length));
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
        return (sb.length() == 0)? context.getString(R.string.yearround) : sb.toString();
    }
}
