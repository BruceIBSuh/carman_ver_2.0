package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.silverback.carman.R;
import com.silverback.carman.databinding.GridviewBoardImagesBinding;

import java.util.ArrayList;
import java.util.List;

public class BoardImageAdapter extends RecyclerView.Adapter<BoardImageAdapter.ViewHolder> {

    private final List<Uri> uriImageList;
    private final OnBoardAttachImageListener mListener;
    private Context context;
    private int count;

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

    public BoardImageAdapter(final List<Uri> uriList, OnBoardAttachImageListener listener){
        count = uriList.size();
        uriImageList = uriList;
        mListener = listener;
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
        bindImageToHolder(holder, uriImageList.get(position));
        holder.binding.btnDelImage.setOnClickListener(view -> mListener.removeImage(position));
    }

    @Override
    public int getItemCount() {
        return uriImageList.size();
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
}
