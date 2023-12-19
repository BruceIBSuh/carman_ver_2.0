package com.silverback.carman.adapters;

import android.content.Context;
import android.os.Build;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.google.common.collect.Lists;
import com.silverback.carman.R;
import com.silverback.carman.databinding.MainRecyclerGasBinding;
import com.silverback.carman.threads.StationGasRunnable;
import com.silverback.carman.threads.StationGasInfoRunnable;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class StationGasAdapter extends RecyclerView.Adapter<StationGasAdapter.ViewHolder> {

    private Context context;
    private List<StationGasRunnable.GasStationItem> stationList;
    private final AsyncListDiffer<StationGasRunnable.GasStationItem> mDiffer;
    private final OnGasAdapterListener mListener;
    private final DecimalFormat df;

    public interface OnGasAdapterListener {
        void onGasItemClicked(int logo, StationGasRunnable.GasStationItem gasStationInfo);
    }

    public StationGasAdapter(OnGasAdapterListener listener) {
        super();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_GAS);
        mListener = listener;
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
        df.applyPattern("#,###");
        df.setDecimalSeparatorAlwaysShown(false);
    }

    public void submitGasStationList(List<StationGasRunnable.GasStationItem> gasStationList) {
        this.stationList = gasStationList;
        mDiffer.submitList(Lists.newArrayList(gasStationList));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerGasBinding binding;
        public ViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerGasBinding.bind(itemView);
        }

        ImageView getLogoImageView() { return binding.imgLogo; }
        TextView getNameView() { return binding.tvStnName; }
        TextView getPriceView() { return binding.tvValuePrice; }
        TextView getDistanceView() { return binding.tvValueDistance; }
        ImageView getCarWashView() { return binding.imgviewCarwash; }
        ImageView getCvSView() { return binding.imgviewCvs; }
        ImageView getSvcView() { return binding.imgviewSvc; }

    }

    @NonNull
    @Override
    public StationGasAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.main_recycler_gas, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StationGasAdapter.ViewHolder holder, int position) {
        final StationGasRunnable.GasStationItem data = mDiffer.getCurrentList().get(position);
        int resLogo = getGasStationImage(data.stnCompany);

        holder.getLogoImageView().setImageDrawable(ContextCompat.getDrawable(context, resLogo));
        holder.getNameView().setText(data.stnName);
        holder.getPriceView().setText(String.format("%s%2s", df.format(data.gasPrice), context.getString(R.string.unit_won)));
        holder.getDistanceView().setText(String.format("%s%2s", df.format(data.distance), context.getString(R.string.unit_meter)));

        int washVisible = (data.isCarWash)? View.VISIBLE : View.GONE;
        int cvsVisible = (data.isCVS)? View.VISIBLE : View.GONE;
        int svcVisible = (data.isService)? View.VISIBLE : View.GONE;

        holder.getCarWashView().setVisibility(washVisible);
        holder.getCvSView().setVisibility(cvsVisible);
        holder.getSvcView().setVisibility(svcVisible);

        holder.itemView.setOnClickListener(view -> {
            //if(mListener != null) mListener.onGasItemClicked(resLogo, stationList.get(position));
            if(mListener != null) mListener.onGasItemClicked(resLogo, data);
        });
    }

    @Override
    public void onBindViewHolder(@NonNull StationGasAdapter.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            for(Object payload : payloads) {
                if(payload instanceof SparseArray){
                    Object obj = ((SparseArray<?>)payload).valueAt(position);
                    StationGasInfoRunnable.Info info = (StationGasInfoRunnable.Info)obj;
                    if(info.carWashYN.matches("Y")) holder.getCarWashView().setVisibility(View.VISIBLE);
                    if(info.maintYN.matches("Y")) holder.getSvcView().setVisibility(View.VISIBLE);
                    if(info.cvsYN.matches("Y")) holder.getCvSView().setVisibility(View.VISIBLE);
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    private static final DiffUtil.ItemCallback<StationGasRunnable.GasStationItem> DIFF_CALLBACK_GAS =
            new DiffUtil.ItemCallback<StationGasRunnable.GasStationItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull StationGasRunnable.GasStationItem oldItem,
                                               @NonNull StationGasRunnable.GasStationItem newItem)
                {
                    return oldItem.hashCode() == newItem.hashCode();
                }

                @Override
                public boolean areContentsTheSame(@NonNull StationGasRunnable.GasStationItem oldItem,
                                                  @NonNull StationGasRunnable.GasStationItem newItem)
                {
                    return oldItem.gasPrice == newItem.gasPrice;
                }
            };

    public List<StationGasRunnable.GasStationItem> sortStationList(boolean isPriceOrder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (isPriceOrder) {
                Collections.sort(stationList, Comparator.comparingInt(t -> t.gasPrice));
            } else {
                Collections.sort(stationList, Comparator.comparingInt(t -> (int) t.distance));
            }

        } else {
            if (isPriceOrder) {
                Collections.sort(stationList, (t1, t2) -> Integer.compare((int) t1.gasPrice, (int) t2.gasPrice));
            } else {
                Collections.sort(stationList, (t1, t2) -> Integer.compare((int) t1.distance, (int) t2.distance));
            }
        }

        return stationList;
    }

    private static int getGasStationImage(String name) {
        int resId = -1;
        switch (name) {
            case "SKE" -> resId = R.drawable.logo_sk;
            case "GSC" -> resId = R.drawable.logo_gs;
            case "HDO" -> resId = R.drawable.logo_hyundai;
            case "SOL" -> resId = R.drawable.logo_soil;
            case "RTO" -> resId = R.drawable.logo_pb;
            case "RTX" -> resId = R.drawable.logo_express;
            case "NHO" -> resId = R.drawable.logo_nonghyup;
            case "E1G" -> resId = R.drawable.logo_e1g;
            case "SKG" -> resId = R.drawable.logo_skg;
            case "ETC" -> resId = R.drawable.logo_anonym;
            default -> {}
        }

        return resId;
    }

}
