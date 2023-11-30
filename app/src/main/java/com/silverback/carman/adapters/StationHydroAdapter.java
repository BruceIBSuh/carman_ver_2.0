package com.silverback.carman.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.MainRecyclerHydroBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationHydroRunnable;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;


public class StationHydroAdapter extends RecyclerView.Adapter<StationHydroAdapter.ViewHolder> {

    private final static LoggingHelper log = LoggingHelperFactory.create(StationHydroAdapter.class);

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

    protected static class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerHydroBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerHydroBinding.bind(itemView);
        }

        TextView getHydroNameView() { return binding.tvHydroName; }
        TextView getHydroBizhourView() { return binding.tvHydroBizhour; }
        TextView getHydroPriceView() { return binding.tvHydroPrice; }
        TextView getHydroChgrNumView() { return binding.tvChgrNum; }
        TextView getHydroDistance() { return binding.tvHydroDistance; }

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
        float distance = Math.round((float)obj.getDistance()/100) / 10f;

        holder.getHydroNameView().setText(obj.hydroName);
        holder.getHydroDistance().setText(df.format(distance).concat(distUnit));
        holder.getHydroPriceView().setText(String.format("%s / %s", df.format(obj.hydroPrice), context.getString(R.string.unit_kg)));
        holder.getHydroChgrNumView().setText(String.format("%s %s", Integer.parseInt(obj.dispenser), context.getString(R.string.unit_chgr)));

        String bizHour = obj.getWeekdayBizHour() + "\n" + obj.getWeekendBizHour();
        holder.getHydroBizhourView().setText(bizHour);

        holder.itemView.setOnClickListener(item -> callback.onHydroItemClicked(position));
    }

    @Override
    public int getItemCount() {
        return hydroList.size();
    }
}
