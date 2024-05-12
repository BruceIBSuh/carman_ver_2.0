package com.silverback.carman.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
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

import java.util.List;

public class BoardImageAdapter extends RecyclerView.Adapter<BoardImageAdapter.ViewHolder> {

    private final List<Uri> uriImageList;
    private final OnBoardAttachImageListener mListener;
    private final Context context;

    public interface OnBoardAttachImageListener {
        void removeImage(int position);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        GridviewBoardImagesBinding binding;
        public ViewHolder(View gridView){
            super(gridView);
            binding = GridviewBoardImagesBinding.bind(gridView);
        }

        public ImageView getThumbnail() {
            return binding.imgThumbnail;
        }
        public ImageView getYoutubeLogo() { return binding.imgviewYoutube; }
        public Button getDelButton() {
            return binding.btnDelImage;
        }
    }

    public BoardImageAdapter(Context context, List<Uri> uriList, OnBoardAttachImageListener listener){
        this.context = context;
        uriImageList = uriList;
        mListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.gridview_board_images, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Uri uri = uriImageList.get(position);
        bindImageToHolder(holder, uri);
        holder.getDelButton().setOnClickListener(view -> mListener.removeImage(position));
    }

    @Override
    public int getItemCount() {
        return uriImageList.size();
    }

    private void bindImageToHolder(ViewHolder holder, Uri uri) {
        if(uri.toString().contains("youtube")) holder.getYoutubeLogo().setVisibility(View.VISIBLE);
        else holder.getYoutubeLogo().setVisibility(View.GONE);
        Glide.with(context).asBitmap().load(uri).override(100).into(new CustomTarget<Bitmap>(){
            @Override
            public void onResourceReady(@NonNull Bitmap resource,
                                        @Nullable Transition<? super Bitmap> transition) {
                holder.getThumbnail().setImageBitmap(resource);
            }
            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {}
        });
    }
}
