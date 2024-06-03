package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.common.collect.Lists;
import com.silverback.carman.R;
import com.silverback.carman.databinding.GridviewBoardImagesBinding;

import java.util.List;

public class BoardImageAdapter extends RecyclerView.Adapter<BoardImageAdapter.ViewHolder> {

    private List<Uri> uriImageList;
    private final OnBoardAttachImageListener mListener;
    private Context context;
    private final AsyncListDiffer<Uri> mDiffer;

    public interface OnBoardAttachImageListener {
        void removeImage(int position);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        GridviewBoardImagesBinding binding;
        public ViewHolder(View gridView){
            super(gridView);
            binding = GridviewBoardImagesBinding.bind(gridView);
        }
    }

    public BoardImageAdapter(/*final List<Uri> uriList,*/ OnBoardAttachImageListener listener){
        //uriImageList = uriList;
        mListener = listener;
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);
    }

    public void submitImageList(List<Uri> uriImageList) {
        this.uriImageList = uriImageList;
        mDiffer.submitList(Lists.newArrayList(uriImageList));
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View itemView = inflater.inflate(R.layout.gridview_board_images, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        bindImageToHolder(holder, uriImageList.get(holder.getBindingAdapterPosition()));
        holder.binding.btnDelImage.setOnClickListener(view ->
                mListener.removeImage(holder.getBindingAdapterPosition())
        );
    }

    @Override
    public int getItemCount() {
        return mDiffer.getCurrentList().size();
    }

    private void bindImageToHolder(ViewHolder holder, Uri uri) {
        if(uri.toString().contains("youtube") || uri.toString().contains("youto.be")) {
            holder.binding.imgviewYoutube.setVisibility(View.VISIBLE);
        } else holder.binding.imgviewYoutube.setVisibility(View.GONE);

        Glide.with(context).asBitmap().load(uri).override(100).into(new CustomTarget<Bitmap>(){
            @Override
            public void onResourceReady(@NonNull Bitmap resource,
                                        @Nullable Transition<? super Bitmap> transition) {
                holder.binding.imgThumbnail.setImageBitmap(resource);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {}
        });
    }

    private static final DiffUtil.ItemCallback<Uri> DIFF_CALLBACK_POST =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull Uri oldItem, @NonNull Uri newItem) {
                    return oldItem == newItem;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Uri oldItem, @NonNull Uri newItem) {
                    return oldItem.hashCode() == newItem.hashCode();
                }

                public Object getChangePayload(@NonNull Uri oldItem, @NonNull Uri newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };
}
