package com.silverback.carman.dialogs;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.OnBackPressedDispatcher;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogImageChooserBinding;

import java.util.Objects;


public class ImageChooserFragment extends DialogFragment {

    private final int MEDIA_GALLERY = 0;
    private final int MEDIA_CAMERA = 1;
    private final int NO_IMAGE = 2;
    private final int YOUTUBE = 3;

    private DialogImageChooserBinding binding;

    @Keep
    private ImageChooserFragment() {}

    public static ImageChooserFragment getInstance() {
        return new ImageChooserFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        setCancelable(true);


        LayoutInflater inflater = getLayoutInflater();
        binding = DialogImageChooserBinding.inflate(inflater);

        boolean isYoutubeVisible = requireArguments().getBoolean("isYoutubeVisible", true);
        if(!isYoutubeVisible) {
            binding.tvYoutube.setVisibility(View.GONE);
            binding.imgYoutube.setVisibility(View.GONE);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot())
                .setTitle(getString(R.string.pref_userpic_title));

        Bundle result = new Bundle();
        binding.tvGallery.setOnClickListener(view -> {
            result.putInt("mediaType", MEDIA_GALLERY);
            getParentFragmentManager().setFragmentResult("requestMedia", result);
            dismiss();
        });

        binding.tvCamera.setOnClickListener(view -> {
            result.putInt("mediaType", MEDIA_CAMERA);
            getParentFragmentManager().setFragmentResult("requestMedia", result);
            dismiss();
        });

        binding.tvYoutube.setOnClickListener(v -> {
            result.putInt("mediaType", YOUTUBE);
            getParentFragmentManager().setFragmentResult("requestMedia", result);
            dismiss();
        });

        binding.tvNoImg.setOnClickListener(view -> {
            result.putInt("mediaType", NO_IMAGE);
            getParentFragmentManager().setFragmentResult("requestMedia", result);
            dismiss();
        });






//        new Dialog(requireActivity(), getTheme()) {
//            @Override
//            public void onBackPressed() {
//                dismiss();
//            }
//        };


        return builder.create();
    }


    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            new OnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    dismiss();
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
