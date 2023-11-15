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
import com.silverback.carman.databinding.GridviewBoardImagesBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.List;

public class BoardImageAdapter extends RecyclerView.Adapter<BoardImageAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(BoardImageAdapter.class);
    private final List<Uri> uriImageList;
    private final OnBoardAttachImageListener mListener;
    private final Context context;


    public interface OnBoardAttachImageListener {
        void removeImage(int position);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final Button btnDelImage;
        private final ImageView thumbnail;
        private final ImageView youtube;
        public ViewHolder(GridviewBoardImagesBinding binding){
            super(binding.getRoot());
            btnDelImage = binding.btnDelImage;
            thumbnail = binding.imgThumbnail;
            youtube = binding.imgviewYoutube;
        }

        public ImageView getThumbnail() {
            return thumbnail;
        }
        public ImageView getYoutubeLogo() { return youtube; }
        public Button getDelButton() {
            return btnDelImage;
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
        GridviewBoardImagesBinding binding = GridviewBoardImagesBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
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
        log.i("uri in BoardImageAdapter: %s", uri);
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
