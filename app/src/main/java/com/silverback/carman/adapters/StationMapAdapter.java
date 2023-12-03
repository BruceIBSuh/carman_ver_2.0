package com.silverback.carman.adapters;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.ads.AdRequest;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.StationMapActivity;
import com.silverback.carman.databinding.BoardItemviewAdBinding;
import com.silverback.carman.databinding.MapEvInfoBinding;
import com.silverback.carman.databinding.MapGasCommentBinding;
import com.silverback.carman.databinding.MapGasInfoBinding;
import com.silverback.carman.databinding.MapHydroInfoBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class StationMapAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapAdapter.class);

    public enum ItemViewType { HEADER_STN_INFO, COMMENT, AD }

    private final Context context;
    private final FirebaseFirestore firestore;
    private final AsyncListDiffer<StationMapActivity.MultiTypeCommentItem> mDiffer;
    private final SimpleDateFormat sdf;
    private final DecimalFormat df;
    private final ClipboardManager clipboardManager;

    private final StationMapActivity.Station station;

    private MapGasInfoBinding gasBinding;
    private MapEvInfoBinding evBinding;
    private MapHydroInfoBinding hydroBinding;

    private int totalCommentNum;
    private int logo;

    public StationMapAdapter(Context context, StationMapActivity.Station station) {
        this.context = context;
        this.station = station;

        firestore = FirebaseFirestore.getInstance();
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_COMMENT);
        clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        sdf = new SimpleDateFormat("yy.MM.dd HH:mm", Locale.getDefault());
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());

    }

    public void submitPostList(List<StationMapActivity.MultiTypeCommentItem> multiTypeList) {
        mDiffer.submitList(multiTypeList);
    }

    public void setTotalCommentNum(int commentNum) {
        this.totalCommentNum = commentNum;
    }

    public void setStationLogo(int logo) {
        this.logo = logo;
    }

    public class HeaderViewHolder extends RecyclerView.ViewHolder {
        public HeaderViewHolder(View headerView){
            super(headerView);
            switch(station) {
                case GAS -> gasBinding = MapGasInfoBinding.bind(headerView);
                case EV -> evBinding = MapEvInfoBinding.bind(headerView);
                case HYDRO ->  hydroBinding = MapHydroInfoBinding.bind(headerView);
                default -> throw new IllegalArgumentException(station + "is an unknown device!");
            }
        }

        TextView getFavoriteNumView() { return gasBinding.tvValueNumFavorite; }
        RatingBar getRatingBarView() { return gasBinding.rbGasEval; }

        void bindGasItem(StationMapActivity.MultiTypeCommentItem item) {
            gasBinding.tvStnName.setText(item.getStationInfo().stnName);
            gasBinding.tvStnAddrs.setText(item.getStationInfo().addrsNew);
            gasBinding.imgStation.setImageResource(logo);

            int wash = (item.getStationInfo().isCarWash) ? R.string.map_value_ok : R.string.map_value_not_ok;
            int svc = (item.getStationInfo().isService) ? R.string.map_value_ok : R.string.map_value_not_ok;
            int cvs = (item.getStationInfo().isCVS) ? R.string.map_value_yes : R.string.map_value_no;
            gasBinding.tvWash.setText(context.getString(wash));
            gasBinding.tvCvs.setText(context.getString(cvs));
            gasBinding.tvService.setText(context.getString(svc));
            gasBinding.tvValueNumComment.setText(df.format(totalCommentNum));
            gasBinding.btnCopy.setOnClickListener(v -> {
                ClipData clip = ClipData.newPlainText("address", item.getStationInfo().addrsNew);
                clipboardManager.setPrimaryClip(clip);
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    View rootView = ((StationMapActivity) context).findViewById(R.id.root_stationMap);
                    String copy = item.getStationInfo().stnName + " " + context.getString(R.string.map_copy_addrs);
                    Snackbar.make(rootView, copy, Snackbar.LENGTH_SHORT).show();
                }
            });
        }

        void bindEvItem(StationMapActivity.MultiTypeCommentItem item) {
            evBinding.tvEvName.setText(item.getEvStationInfo().statNm);
            evBinding.tvEvAddrs.setText(item.getEvStationInfo().addr);
            evBinding.tvStatId.setText(item.getEvStationInfo().statId);

            String phone = item.getEvStationInfo().busiCall;
            String bizCall = (TextUtils.isEmpty(phone)|| Objects.requireNonNull(phone).matches("null"))
                    ? context.getString(R.string.map_ev_no_contact)
                    : item.getEvStationInfo().busiCall;
            evBinding.tvEvBiz.setText(String.format("%s (%s)", item.getEvStationInfo().busiNm, bizCall));


            String access = (item.getEvStationInfo().limitYn)
                    ? item.getEvStationInfo().limitDetail
                    : context.getString(R.string.map_value_no);
            evBinding.tvAccessLimit.setText(access);

            String parking = item.getEvStationInfo().parkingFree
                    ? context.getString(R.string.map_value_yes)
                    : context.getString(R.string.map_value_no);
            evBinding.tvParking.setText(parking);

            String useTime = item.getEvStationInfo().useTime;
            if(TextUtils.isEmpty(useTime) || Objects.requireNonNull(useTime).matches("null")) {
                evBinding.tvUsetime.setText(context.getString(R.string.map_ev_void));
            } else evBinding.tvUsetime.setText(useTime);

            String chgrSite = item.getEvStationInfo().location;
            if(TextUtils.isEmpty(chgrSite) || Objects.requireNonNull(chgrSite).matches("null")) {
                evBinding.tvChgrLocation.setText(context.getString(R.string.map_ev_void));
            } else evBinding.tvChgrLocation.setText(chgrSite);

            evBinding.btnEvCopy.setOnClickListener(v -> {
                ClipData clip = ClipData.newPlainText("address", item.getEvStationInfo().addr);
                clipboardManager.setPrimaryClip(clip);

                if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    String sb = item.getEvStationInfo().statNm + " " + item.getEvStationInfo().addr;
                    Snackbar.make(evBinding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
                }
            });

        }

        void bindHydroItem(StationMapActivity.MultiTypeCommentItem item) {
            hydroBinding.tvHydroName.setText(item.getHydroInfo().hydroName);
            hydroBinding.tvHydroPhone.setText(item.getHydroInfo().hydroCall);

            String addr = (TextUtils.isEmpty(item.getHydroInfo().addrNew))?
                    item.getHydroInfo().addrOld : item.getHydroInfo().addrNew;
            hydroBinding.tvHydroAddrs.setText(addr);

            hydroBinding.tvHydroType.setText(item.getHydroInfo().hydroStnType);
            hydroBinding.tvHydroSupply.setText(item.getHydroInfo().supplyType);
            hydroBinding.tvHydroVehicle.setText(item.getHydroInfo().vehicle);
            hydroBinding.tvHydroDispenser.setText(item.getHydroInfo().dispenser);

            hydroBinding.btnHydroCopy.setOnClickListener(v -> {
                ClipData clip = ClipData.newPlainText("address", addr);
                clipboardManager.setPrimaryClip(clip);

                if(Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    String sb = item.getHydroInfo().hydroName + " " + addr;
                    Snackbar.make(hydroBinding.getRoot(), sb, Snackbar.LENGTH_SHORT).show();
                }
            });
        }


    }

    private static class CommentViewHolder extends RecyclerView.ViewHolder {
        private final MapGasCommentBinding binding;
        public CommentViewHolder(View itemView) {
            super(itemView);
            binding = MapGasCommentBinding.bind(itemView);
        }

        ImageView getUserImageView() { return binding.imgUserpic; }
        TextView getUserNameView() { return binding.tvNickname; }
        TextView getTimeView() { return binding.tvCommentTimestamp; }
        TextView getCommentView() { return binding.tvComments; }
        RatingBar getCommentRatingView() { return binding.rbCommentsRating; }
    }


    private static class AdViewHolder extends RecyclerView.ViewHolder {
        BoardItemviewAdBinding adBinding;
        public AdViewHolder(View adView){
            super(adView);
            adBinding = BoardItemviewAdBinding.bind(adView);
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        ItemViewType itemViewType = ItemViewType.values()[viewType];

        return switch (itemViewType) {
            case HEADER_STN_INFO -> {
                switch (station) {
                    case GAS -> {
                        View gasView = inflater.inflate(R.layout.map_gas_info, parent, false);
                        yield new HeaderViewHolder(gasView);
                    }

                    case EV -> {
                        View evView = inflater.inflate(R.layout.map_ev_info, parent, false);
                        yield new HeaderViewHolder(evView);
                    }

                    case HYDRO -> {
                        View hydroView = inflater.inflate(R.layout.map_hydro_info, parent, false);
                        yield new HeaderViewHolder(hydroView);
                    }

                    default -> throw new IllegalArgumentException(station + "is an unknown device!");
                }
            }

            case AD -> {
                View adView = inflater.inflate(R.layout.board_itemview_ad, parent, false);
                yield new AdViewHolder(adView);
            }

            case COMMENT -> {
                View commentView = inflater.inflate(R.layout.map_gas_comment, parent, false);
                yield new CommentViewHolder(commentView);
            }
        };

    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        StationMapActivity.MultiTypeCommentItem item = mDiffer.getCurrentList().get(position);
        ItemViewType itemViewType = ItemViewType.values()[viewType];

        switch (itemViewType) {
            case HEADER_STN_INFO -> {
                HeaderViewHolder header = (HeaderViewHolder) holder;
                switch(station) {
                    case GAS -> header.bindGasItem(item);
                    case EV -> header.bindEvItem(item);
                    case HYDRO -> header.bindHydroItem(item);
                }
            }

            case AD -> {
                AdViewHolder adViewHolder = (AdViewHolder) holder;
                AdRequest adRequest = new AdRequest.Builder().build();
                adViewHolder.adBinding.adView.loadAd(adRequest);
            }

            case COMMENT -> {
                CommentViewHolder comment = (CommentViewHolder) holder;
                DocumentSnapshot doc = item.getDocument();
                comment.getUserNameView().setText(doc.getString("name"));
                comment.getTimeView().setText(sdf.format(Objects.requireNonNull(doc.getDate("timestamp"))));
                if (!TextUtils.isEmpty(doc.getString("comments"))) {
                    comment.getCommentView().setText(doc.getString("comments"));
                } else comment.getCommentView().setVisibility(View.GONE);
                Long rating = doc.getLong("rating");
                if (rating != null) comment.getCommentRatingView().setRating((float) rating);
                final String userId = doc.getString("userId");
                if (TextUtils.isEmpty(userId)) {
                    comment.getUserNameView().setText(doc.getString("user_name"));
                    Glide.with(context).load(R.drawable.ic_user_blank).into(comment.getUserImageView());
                } else
                    setPostUserProfile(userId, comment.getUserNameView(), comment.getUserImageView());
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);
        else {
            StationMapActivity.EvaluateFavStation obj = (StationMapActivity.EvaluateFavStation) payloads.get(0);
            HeaderViewHolder header = (HeaderViewHolder)holder;

            header.getFavoriteNumView().setText(df.format(obj.favoriteNum));

            if(obj.evalNum > 0) {
                float rating = (float)(obj.evalSum / obj.evalNum);
                header.getRatingBarView().setStepSize(0.5f);
                header.getRatingBarView().setRating(rating);
            }
        }
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    @Override
    public int getItemViewType(int position) {
        return mDiffer.getCurrentList().get(position).getViewType();
    }

    @Override
    public long getItemId(int position) {
        StationMapActivity.MultiTypeCommentItem multiItem = mDiffer.getCurrentList().get(position);
        return multiItem.getViewId();
    }

    private void setPostUserProfile(String userId, TextView textView, ImageView imageView) {
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            List<?> names = (List<?>)user.get("user_names");
            if(names == null || names.size() == 0) return;
            textView.setText((String)names.get(names.size() - 1));

            String image = user.getString("user_pic");
            Uri uri = (!TextUtils.isEmpty(image))? Uri.parse(image) : null;
            Glide.with(context).load(uri).placeholder(R.drawable.ic_user_blank).fitCenter()
                    .circleCrop().into(imageView);
        });
    }

    private static final DiffUtil.ItemCallback<StationMapActivity.MultiTypeCommentItem> DIFF_CALLBACK_COMMENT =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                               @NonNull StationMapActivity.MultiTypeCommentItem newItem) {
                    return oldItem.getViewId() == newItem.getViewId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                                  @NonNull StationMapActivity.MultiTypeCommentItem newItem) {
                    if (oldItem.getViewType() == ItemViewType.HEADER_STN_INFO.ordinal()) return true;

                    else if (oldItem.getViewType() == newItem.getViewType()) {
                        if (oldItem.getViewType() == ItemViewType.COMMENT.ordinal()) {
                            return oldItem.getDocument().equals(newItem.getDocument());
                        } else if (oldItem.getViewType() == ItemViewType.AD.ordinal()) {
                            return oldItem.getViewId() == newItem.getViewId();
                        }
                    }

                    return false;
                }

                public Object getChangePayload(@NonNull StationMapActivity.MultiTypeCommentItem oldItem,
                                               @NonNull StationMapActivity.MultiTypeCommentItem newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };

    public boolean isHeaderView(int position) {
        int viewType = mDiffer.getCurrentList().get(position).getViewType();
        return viewType == ItemViewType.HEADER_STN_INFO.ordinal();
    }

    public View getHeaderView() {
        return switch(station) {
            case GAS -> gasBinding.getRoot();
            case EV -> evBinding.getRoot();
            case HYDRO -> hydroBinding.getRoot();
            default -> throw new IllegalArgumentException(station.toString());
        };
    }
}
