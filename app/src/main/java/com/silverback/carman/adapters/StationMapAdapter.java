package com.silverback.carman.adapters;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.ads.AdRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.silverback.carman.R;
import com.silverback.carman.StationMapActivity;
import com.silverback.carman.databinding.BoardItemviewAdBinding;
import com.silverback.carman.databinding.MapGasCommentBinding;
import com.silverback.carman.databinding.MapGasInfoBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.threads.StationGasRunnable;

import java.util.List;
import java.util.Objects;

public class StationMapAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>{

    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(StationMapAdapter.class);

    // Define Types
    //private final int TYPE_HEADER = 0;
    //private final int TYPE_AD = 1;
    //private final int TYPE_ITEM = 2;
    private enum ItemType { STATION_INFO, COMMENT, AD }

    //private final DocumentReference docRef;
    private Context context;
    private FirebaseFirestore firestore;
    private final List<DocumentSnapshot> snapshotList;
    private final StationGasRunnable.Item gasStationInfo;

    /*
    public StationMapAdapter(String stnId, List<DocumentSnapshot> snapshotList) {
        this.snapshotList = snapshotList;
        docRef = FirebaseFirestore.getInstance().collection("gas_station").document(stnId);
    }

     */
    public StationMapAdapter(StationGasRunnable.Item item, List<DocumentSnapshot> snapshots) {
        this.snapshotList = snapshots;
        this.gasStationInfo = item;
        log.i("gas station info: %s", item.addrsNew);
        firestore = FirebaseFirestore.getInstance();
    }


    // ViewHolder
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

    private static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final MapGasInfoBinding binding;
        public HeaderViewHolder(View headerView){
            super(headerView);
            binding = MapGasInfoBinding.bind(headerView);
        }

        TextView getStationNameView() { return binding.tvStnName; }
        TextView getStationAddrsView() { return binding.tvStnAddrs; }
        TextView getCarWashView() { return binding.tvWash; }
        TextView getCvsView() { return binding.tvCvs; }
        TextView getServiceView() { return binding.tvService; }
        ImageView getStationImageView() { return binding.imgStation; }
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
        // Objects
        context = parent.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);
        ItemType itemType = ItemType.values()[viewType];
        switch(itemType) {
            case STATION_INFO:
                View headerView = inflater.inflate(R.layout.map_gas_info, parent, false);
                return new HeaderViewHolder(headerView);
            case AD:
                View adView = inflater.inflate(R.layout.board_itemview_ad, parent, false);
                return new AdViewHolder(adView);
            case COMMENT:
            default:
                View commentView = inflater.inflate(R.layout.map_gas_comment, parent, false);
                return new CommentViewHolder(commentView);
        }

        /*
        switch(viewType) {
            case TYPE_HEADER:
                View headerView = inflater.inflate(R.layout.map_gas_info, parent, false);
                return new HeaderViewHolder(headerView);
            case TYPE_AD:
                View adView = inflater.inflate(R.layout.board_itemview_ad, parent, false);
                return new AdViewHolder(adView);
            case TYPE_ITEM:
            default:
                View commentView = inflater.inflate(R.layout.map_gas_comment, parent, false);
                return new CommentViewHolder(commentView);
        }

         */
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = getItemViewType(position);
        ItemType type = ItemType.values()[viewType];
        switch(type) {
            case STATION_INFO:
                HeaderViewHolder header = (HeaderViewHolder)holder;
                header.getStationNameView().setText(gasStationInfo.stnName);
                header.getStationAddrsView().setText(gasStationInfo.addrsNew);

                int wash = (gasStationInfo.isCarWash)?R.string.map_value_ok:R.string.map_value_not_ok;
                int svc = (gasStationInfo.isService)?R.string.map_value_ok:R.string.map_value_not_ok;
                int cvs = (gasStationInfo.isCVS)?R.string.map_value_yes:R.string.map_value_no;

                header.getCarWashView().setText(context.getString(wash));
                header.getCvsView().setText(context.getString(cvs));
                header.getServiceView().setText(context.getString(svc));
                break;

            case AD:
                AdViewHolder adViewHolder = (AdViewHolder)holder;
                AdRequest adRequest = new AdRequest.Builder().build();
                adViewHolder.adBinding.adView.loadAd(adRequest);
                break;

            case COMMENT:
            default:
                log.i("comment on station");
                CommentViewHolder comment = (CommentViewHolder)holder;
                DocumentSnapshot doc = snapshotList.get(position - 1);
                comment.getUserNameView().setText(doc.getString("name"));
                comment.getTimeView().setText(Objects.requireNonNull(doc.getTimestamp("timestamp")).toDate().toString());
                comment.getCommentView().setText(doc.getString("comments"));
                Long rating = doc.getLong("rating");
                if(rating != null) comment.getCommentRatingView().setRating((float)rating);

                final String userId = doc.getString("userId");
                if(TextUtils.isEmpty(userId)) {
                    comment.getUserNameView().setText(doc.getString("user_name"));
                    Glide.with(context).load(R.drawable.ic_user_blank_white).into(comment.getUserImageView());
                } else setPostUserProfile(userId, comment.getUserNameView(), comment.getUserImageView());

                break;
        }


        /*
        if(position == 0) dispStationInfo();
        else bindCommentToView(snapshotList.get(position));

        final String userId = snapshotList.get(position).getId();
        firestore.collection("users").document(userId).get().addOnSuccessListener(snapshot -> {
            if(snapshot != null && snapshot.exists()) {
                String strUserPic = snapshot.getString("user_pic");
                if (!TextUtils.isEmpty(strUserPic)) holder.bindImage(Uri.parse(strUserPic));
            }
        }).addOnFailureListener(e -> {});

        holder.bindToComments(snapshotList.get(position));

        if(holder instanceof HeaderViewHolder) dispStationInfo();
        //else if(holder instanceof FooterViewHolder) dispStationInfo();
        else bindCommentToView(snapshotList.get(position - 1));

         */
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, position, payloads);

        /*
        if(holder instanceof HeaderViewHolder) {
            dispStationInfo();
        } else if(holder instanceof ItemViewHolder) {
            //super.onBindViewHolder(holder, position, payloads);
            if (payloads.isEmpty()) {
                super.onBindViewHolder(holder, position, payloads);
            } else {
                for (Object obj : payloads) {
                    //drawable = (RoundedBitmapDrawable)obj;
                    //holder.imgProfile.setImageDrawable((RoundedBitmapDrawable)obj);
                }
            }
        }

         */
    }

    @Override
    public int getItemCount() {

        return snapshotList.size() + 2;
    }

    @Override
    public int getItemViewType(int position) {
        if(position == 0) return ItemType.STATION_INFO.ordinal();
        else if(position == snapshotList.size() + 1) return ItemType.AD.ordinal();
        else return ItemType.COMMENT.ordinal();
    }

    private void setPostUserProfile(String userId, TextView textView, ImageView imageView) {
        firestore.collection("users").document(userId).get().addOnSuccessListener(user -> {
            List<?> names = (List<?>)user.get("user_names");
            if(names == null || names.size() == 0) {
                return;
            }

            textView.setText((String)names.get(names.size() - 1));

            String image = user.getString("user_pic");
            Uri uri = (!TextUtils.isEmpty(image))? Uri.parse(image) : null;
            Glide.with(context).load(uri).placeholder(R.drawable.ic_user_blank_white).fitCenter()
                    .circleCrop().into(imageView);
        });
    }

    // ViewHolder class
    /*
    class CommentListHolder extends RecyclerView.ViewHolder {
        TextView tvNickname, tvComments, tvTimestamp;
        ImageView imgProfile;
        RatingBar ratingBar;

        CommentListHolder(CardView cardView) {
            super(cardView);
            imgProfile = cardView.findViewById(R.id.img_userpic);
            tvNickname = cardView.findViewById(R.id.tv_nickname);
            tvComments = cardView.findViewById(R.id.tv_comments);
            tvTimestamp = cardView.findViewById(R.id.tv_comment_timestamp);
            ratingBar = cardView.findViewById(R.id.rb_comments_rating);
            log.i("viewholder");

        }

        @SuppressWarnings("ConstantConditions")
        void bindToComments(DocumentSnapshot snapshot) {
            log.i("document: %s", snapshot);
            tvNickname.setText(snapshot.getString("name"));
            tvComments.setText(snapshot.getString("comments"));
            tvTimestamp.setText(snapshot.getTimestamp("timestamp").toDate().toString());

            float rating = (float)snapshot.getLong("rating");
            ratingBar.setRating(rating);
        }

        // Required to make caching in Glide!!
        void bindImage(Uri uri) {
            // Apply Glide with options.
            RequestOptions myOptions = new RequestOptions().fitCenter().override(50, 50).circleCrop();
            Glide.with(context)
                    .asBitmap()
                    .load(uri)
                    .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                    .apply(myOptions)
                    .into(imgProfile);

        }
    }

     */
    /*
    @SuppressWarnings("ConstantConditions")
    private void bindCommentToView(DocumentSnapshot doc) {
        log.i("bind comment");
        commentBinding.tvNickname.setText(doc.getString("name"));
        commentBinding.tvComments.setText(doc.getString("comments"));
        commentBinding.tvCommentTimestamp.setText(doc.getTimestamp("timestamp").toDate().toString());
        float rating = (float)doc.getLong("rating");
        commentBinding.rbCommentsRating.setRating(rating);

        final String userId = snapshotList.get(position).getId();
        firestore.collection("users").document(userId).get().addOnSuccessListener(snapshot -> {
            if(snapshot != null && snapshot.exists()) {
                String strUserPic = snapshot.getString("user_pic");
                if (!TextUtils.isEmpty(strUserPic)) {
                    Uri imgUri = Uri.parse(strUserPic);
                    RequestOptions options = new RequestOptions().fitCenter().override(50, 50).circleCrop();
                    Glide.with(context)
                            .asBitmap()
                            .load(imgUri)
                            .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                            .apply(options)
                            .into(commentBinding.imgUserpic);
                }
            }
        }).addOnFailureListener(e -> {});
    }

     */

    //@SuppressWarnings("ConstantConditions")
    /*
    private void dispStationInfo() throws NullPointerException {
        docRef.get().addOnCompleteListener(task -> {
            if(task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult();
                stnBinding.tvStnName.setText(doc.get("stn_name", String.class));
                stnBinding.tvStnAddrs.setText(doc.get("new_addrs", String.class));
                boolean isWash = (boolean)doc.get("carwash");
                boolean isCvs = (boolean)doc.get("cvs");
                boolean isSvc = (boolean)doc.get("service");
                String wash = (isWash)?context.getString(R.string.map_value_ok):context.getString(R.string.map_value_not_ok);
                String cvs = (isCvs)?context.getString(R.string.map_value_yes):context.getString(R.string.map_value_no);
                String svc = (isSvc)?context.getString(R.string.map_value_yes):context.getString(R.string.map_value_no);
                stnBinding.tvWash.setText(wash);
                stnBinding.tvService.setText(cvs);
                stnBinding.tvCvs.setText(svc);
            }
        });
    }

     */
}
