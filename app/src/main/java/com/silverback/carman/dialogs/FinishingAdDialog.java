package com.silverback.carman.dialogs;


import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogAdFinishAppBinding;


public class FinishingAdDialog extends DialogFragment implements View.OnClickListener {

    private final Context context;
    private DialogAdFinishAppBinding binding;
    private String imgUrl, adLink;
    private boolean isLinkClicked;

    public FinishingAdDialog(Context context) {
        this.context = context;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            imgUrl = getArguments().getString("adImage");
            adLink = getArguments().getString("adLink");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = DialogAdFinishAppBinding.inflate(inflater, container, false);
        binding.btnExit.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(this);
        binding.imgviewFinishAds.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(adLink)) {
                isLinkClicked = true;
                Intent adIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(adLink));
                context.startActivity(adIntent);
            }
        });

        Glide.with(this).load(imgUrl)
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .into(binding.imgviewFinishAds);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onClick(View view) {
        Bundle bundle = new Bundle();

        if(view.getId() == R.id.btn_exit) bundle.putInt("resultKey", 0);
        else if(view.getId() == R.id.btn_cancel) bundle.putInt("resultKey", -1);

        bundle.putBoolean("isLinkClicked", isLinkClicked);
        getParentFragmentManager().setFragmentResult("finish", bundle);

        this.dismiss();
    }
}
