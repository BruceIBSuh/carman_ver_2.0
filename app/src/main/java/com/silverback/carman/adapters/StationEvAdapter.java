package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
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
import com.silverback.carman.BaseActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.MainRecyclerEvCollapsedBinding;
import com.silverback.carman.databinding.MainRecyclerEvExpandedBinding;
import com.silverback.carman.fragments.MainStationFragment;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationEvRunnable;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class StationEvAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final LoggingHelper log = LoggingHelperFactory.create(StationEvAdapter.class);
    public static final int VIEW_COLLAPSED = 0;
    public static final int VIEW_EXPANDED = 1;

    private final OnEvItemClickListener callback;
    private final AsyncListDiffer<MainStationFragment.MultiTypeEvItem> mDiffer;
    private final DecimalFormat df;
    private Context context;

    public interface OnEvItemClickListener {
        void onEvExpandIconClicked(String name, int position, int count);
        void onEvItemClicked(int position);
    }

    public StationEvAdapter(OnEvItemClickListener callback) {
        this.callback = callback;
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_EV);
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
        df.applyPattern("#,###");
        df.setDecimalSeparatorAlwaysShown(false);
    }

    public void submitEvList(List<MainStationFragment.MultiTypeEvItem> evList) {
        mDiffer.submitList(Lists.newArrayList(evList)/*, postingAdapterCallback::onSubmitPostingListDone*/);
    }

    private static class CollapsedViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerEvCollapsedBinding binding;
        public CollapsedViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerEvCollapsedBinding.bind(itemView);
        }

        ImageView getChgrStateView() { return binding.ivChgrStatus; }
        TextView getOpenChgrCountView() { return binding.tvCntOpen; }
        TextView getEvStationName() {
            return binding.tvEvName;
        }
        TextView getDistanceView() { return binding.tvDistance;}
        TextView getCntChgrView() { return binding.tvCntChgr; }
        TextView getStationTypeView() { return binding.tvStationType; }
        //TextView getLimitDetailView() { return binding.tvLimitDetail; }
        TextView getChgrTypeView() { return binding.tvChgrType;}
        //TextView getChgrBizInfo() { return binding.tvBizInfo; }
        ImageView getImageView() { return binding.imgviewExpand; }
        View getExpandIconView() { return binding.frameExpand; }
    }

    private static class ExpandedViewHolder extends RecyclerView.ViewHolder {
        private final MainRecyclerEvExpandedBinding binding;
        public ExpandedViewHolder(View itemView) {
            super(itemView);
            binding = MainRecyclerEvExpandedBinding.bind(itemView);
        }
        
        ImageView getChgrStateView() { return binding.imgviewExpanded; }
        TextView getChgrIdView() { return binding.tvChgrId; }
        TextView getChgrOutput() { return binding.tvChgrOutput; }
        TextView getChgrTime() { return binding.tvChgrTime; }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);
        switch(viewType) {
            case VIEW_COLLAPSED:
                View view = inflater.inflate(R.layout.main_recycler_ev_collapsed, parent, false);
                return new CollapsedViewHolder(view);

            case VIEW_EXPANDED:
            default:
                View view2 = inflater.inflate(R.layout.main_recycler_ev_expanded, parent, false);
                return new ExpandedViewHolder(view2);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        MainStationFragment.MultiTypeEvItem multiItem = mDiffer.getCurrentList().get(position);
        StationEvRunnable.Item info = multiItem.getItem();

        switch(viewType) {
            case VIEW_COLLAPSED:
                CollapsedViewHolder holder = (CollapsedViewHolder)viewHolder;
                holder.getChgrStateView().setImageDrawable(getCollapsedDrawable(info));

                // Set the number of chargers available to charge
                if(info.getCntOpen() > 0) {
                    final String cntChargerOpen = String.valueOf(info.getCntOpen());
                    holder.getOpenChgrCountView().setText(cntChargerOpen);
                } else holder.getOpenChgrCountView().setText("");

                // Reset the ev station name w/
                String stnName = info.statNm.replaceAll(MainStationFragment.regexEvName, "");
                holder.getEvStationName().setText(stnName);

                // TEMP CODE: station type which should be refactored.
                holder.getStationTypeView().setVisibility(View.GONE);
                //String stnType = String.format("%s, %s: %s", info.busiNm, info.getStnType(), info.getStnTypeDetail());
                //holder.getStationTypeView().setText(stnType);

                holder.getDistanceView().setText(df.format(info.getDistance()));
                holder.getChgrTypeView().setText(info.getChgrType());

                // Set the number of chargers in an EV station and the multi-charger image overlapped.
                // Click event handler is set to expand chargers in an Ev station.
                holder.getCntChgrView().setText(String.valueOf(info.getCntCharger()));
                int res = (info.getCntCharger() > 1)
                        ? R.drawable.main_ev_expand_multi
                        : R.drawable.main_ev_expand_single;
                holder.getImageView().setImageResource(res);

//                holder.getImageView().setOnClickListener(view -> callback.onEvExpandIconClicked(
//                        stnName, holder.getBindingAdapterPosition(), info.getCntCharger()
//                ));

                holder.getExpandIconView().setOnClickListener(v -> callback.onEvExpandIconClicked(
                        stnName, holder.getBindingAdapterPosition(), info.getCntCharger()
                ));

                viewHolder.itemView.setOnClickListener(view -> {
                    if(callback != null) callback.onEvItemClicked(viewHolder.getBindingAdapterPosition());
                });


                break;

            case VIEW_EXPANDED:
                ExpandedViewHolder expandedHolder = (ExpandedViewHolder) viewHolder;
                expandedHolder.getChgrStateView().setImageDrawable(getExpandedDrawable(info.stat));
                String name = info.statNm + "_" + info.chgerId;
                expandedHolder.getChgrIdView().setText(name);

                ChargerState chgrState = ChargerState.getByState(info.stat);
                assert chgrState != null;

                String detail = setChargingState(info, chgrState);
                expandedHolder.getChgrTime().setText(detail);

                if(!TextUtils.isEmpty(info.output)) {
                    final String label = context.getString(R.string.main_chgr_label_output);
                    String output = String.format("%s%2s%2s", label, info.output, "kw");
                    expandedHolder.getChgrOutput().setText(output);
                } else expandedHolder.getChgrOutput().setVisibility(View.GONE);

                break;
        }

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else log.i("partial binding: %s, %s", payloads, payloads.size());

    }


    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    @Override
    public int getItemViewType(int position) {
        return mDiffer.getCurrentList().get(position).getViewType();
    }

    private Drawable getCollapsedDrawable(StationEvRunnable.Item info) {
        int resource;
        if(info.getCntOpen() > 0) resource = android.R.drawable.presence_online;
        else if(info.getCntCharging() > 0) resource = android.R.drawable.presence_away;
        else resource = android.R.drawable.presence_busy;
        return ContextCompat.getDrawable(context, resource);
    }

    private Drawable getExpandedDrawable(int state) {
        int resource;
        ChargerState chgrState = ChargerState.getByState(state);
        assert chgrState != null;

        switch(chgrState) {
            case CHARGER_READY: resource = android.R.drawable.presence_online; break;
            case CHARGER_OCCUPIED: resource = android.R.drawable.presence_away; break;
            default: resource = android.R.drawable.presence_busy; break;
        }

        return ContextCompat.getDrawable(context, resource);
    }

    private String setChargingState(StationEvRunnable.Item info, ChargerState state) {
        switch(state) {
            case MAL_COMMUNICATION: return context.getString(R.string.main_chgr_state_disconntected);
            case CHARGER_CHECK: return context.getString(R.string.main_chgr_state_inspect);
            case CHARGER_CLOSED: return context.getString(R.string.main_chgr_state_shutdown);
            case CHARGER_UNKNOWN: return context.getString(R.string.main_chgr_state_nosignal);

            case CHARGER_READY:
                return String.format("%s%3s%s%3s%s", context.getString(R.string.main_chgr_label_update),
                        info.statUpdDt.substring(8, 10), context.getString(R.string.unit_hour),
                        info.statUpdDt.substring(10, 12), context.getString(R.string.unit_min));

            case CHARGER_OCCUPIED:
                if(TextUtils.isEmpty(info.nowTsdt)) {
                    String label = context.getString(R.string.main_chgr_label_start);
                    String nodata = context.getString(R.string.main_chgr_no_data);
                    return String.format("%s%5s", label, nodata);
                }

                int chgrHour = Integer.parseInt(info.nowTsdt.substring(8, 10));
                int chgrMin = Integer.parseInt(info.nowTsdt.substring(10, 12));
                log.i("charger occupied time: %s, %s", chgrHour, chgrMin);

                String currentTime = BaseActivity.formatMilliseconds("HH:mm", System.currentTimeMillis());
                int curHour = Integer.parseInt(currentTime.substring(0, 2));
                int curMin = Integer.parseInt(currentTime.substring(3, 5));

                int hourDiff, minDiff;
                int value = (curHour >= chgrHour) ?
                        (curHour * 60 + curMin) - (chgrHour * 60 + chgrMin) :
                        ((1440 - (chgrHour * 60 + chgrMin)) + (curHour * 60 + curMin));

                hourDiff = value / 60;
                minDiff = value % 60;
                return String.format("%s%3s%s%s%s (%s%s%s%s)",
                        context.getString(R.string.main_chgr_label_start),
                        chgrHour, context.getString(R.string.unit_hour),
                        chgrMin, context.getString(R.string.unit_min),
                        hourDiff, context.getString(R.string.unit_hours),
                        minDiff, context.getString(R.string.unit_min));

            default: return null;
        }
    }

    private static final DiffUtil.ItemCallback<MainStationFragment.MultiTypeEvItem> DIFF_CALLBACK_EV =
            new DiffUtil.ItemCallback<MainStationFragment.MultiTypeEvItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull MainStationFragment.MultiTypeEvItem oldItem,
                                               @NonNull MainStationFragment.MultiTypeEvItem newItem) {
                    return oldItem.hashCode() == newItem.hashCode();
                }

                @Override
                public boolean areContentsTheSame(@NonNull MainStationFragment.MultiTypeEvItem oldItem,
                                                  @NonNull MainStationFragment.MultiTypeEvItem newItem) {

                    if(oldItem.getViewType() == newItem.getViewType()) {
                        if(oldItem.getViewType() == 0) {
                            return oldItem.getItemId().equals(newItem.getItemId());
                        } else if(oldItem.getViewType() == 1) {
                            return oldItem.getItemId().equals(newItem.getItemId());
                        }
                    }
                    return false;

                }

                public Object getChangePayload(@NonNull MainStationFragment.MultiTypeEvItem oldItem,
                                               @NonNull MainStationFragment.MultiTypeEvItem newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };


    public enum ChargerState {
        MAL_COMMUNICATION(1), CHARGER_READY(2), CHARGER_OCCUPIED(3), CHARGER_CLOSED(4),
        CHARGER_CHECK(5), CHARGER_UNKNOWN(9);

        int state;
        ChargerState(int state) {
            this.state = state;
        }
        public int getState() {
            return state;
        }

        public static ChargerState getByState(int state) {
            for(ChargerState chgrState : ChargerState.values()) {
                if(chgrState.state == state) return chgrState;
            }
            return null;
        }
    }
}
