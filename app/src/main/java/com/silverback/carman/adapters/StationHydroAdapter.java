package com.silverback.carman.adapters;

import android.content.Context;
import android.text.TextUtils;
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
import java.util.List;

public class StationHydroAdapter extends RecyclerView.Adapter<StationHydroAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationHydroAdapter.class);

    private Context context;
    private OnHydroItemClickListener callback;
    private List<StationHydroRunnable.HydroStationObj> hydroList;
    private final DecimalFormat df;
    private String distUnit;

    public interface OnHydroItemClickListener {
        void onHydroItemClicked(int position);
    }

    public StationHydroAdapter(OnHydroItemClickListener callback) {
        this.callback = callback;
        //this.hydroList = hydroList;
        this.df = (DecimalFormat) DecimalFormat.getInstance();

    }

    public void setHydroStationList(List<StationHydroRunnable.HydroStationObj> hydroList) {
        this.hydroList = hydroList;
    }

    protected static class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerHydroBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerHydroBinding.bind(itemView);
        }

        TextView getHydroNameView() { return binding.tvHydroName; }
        //TextView getHydroAddrsView() { return binding.tvHydroAddrs; }
        TextView getHydroBizhourView() { return binding.tvHydroBizhour; }
        TextView getHydroPriceView() { return binding.tvHydroPrice; }
        TextView getHydroChgrNumView() { return binding.tvChgrNum; }
        TextView getHydroPhone() { return binding.tvHydroDistance; }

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
        StationHydroRunnable.HydroStationObj obj = hydroList.get(position);
        String addrs = obj.getAddrs();
        if(TextUtils.isEmpty(addrs)) addrs = context.getString(R.string.main_hydro_close);

        float distance = Math.round((float)obj.getDistance()/100) / 10f;

        holder.getHydroNameView().setText(obj.getName());
        //holder.getHydroAddrsView().setText(addrs);
        holder.getHydroPriceView().setText(String.format(
                "%s/%s", obj.getPrice(), context.getString(R.string.unit_kg)));
        holder.getHydroChgrNumView().setText(String.format(
                "%s %s", obj.charger, context.getString(R.string.unit_chgr)));
        holder.getHydroBizhourView().setText(obj.getBizhour());
        holder.getHydroPhone().setText(df.format(distance).concat(distUnit));

        holder.itemView.setOnClickListener(item -> callback.onHydroItemClicked(position));
    }

    @Override
    public int getItemCount() {
        return hydroList.size();
    }
}
