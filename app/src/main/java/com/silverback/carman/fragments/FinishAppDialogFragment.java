package com.silverback.carman.fragments;


import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.silverback.carman.R;
import com.silverback.carman.adapters.BoardPostingAdapter;
import com.silverback.carman.databinding.FragmentFinishappDialogBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

/**
 * A simple {@link DialogFragment} subclass.
 */
public class FinishAppDialogFragment extends DialogFragment implements View.OnClickListener{
    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(FinishAppDialogFragment.class);
    private static final String AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111";

    private Context context;
    private FragmentFinishappDialogBinding binding;
    private FrameLayout adContainer;
    private AdView adView;
    private boolean initialLayoutComplete = false;

    private AdSize adSize;


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();

    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentFinishappDialogBinding.inflate(inflater, container, false);

        adContainer = binding.frameAd;
        adView = new AdView(context);
        adContainer.addView(adView);

        adContainer.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if(!initialLayoutComplete) {
                initialLayoutComplete = true;
                loadBanner();
            }
        });

        binding.btnExit.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(this);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        //binding.frameAd.addView(advertiseView);

        WindowManager wm = (WindowManager)requireContext().getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        DisplayMetrics outMetrics = new DisplayMetrics();
        display.getMetrics(outMetrics);
        float pxWidth = outMetrics.widthPixels;
        float density = outMetrics.density;

        int adWidth = (int) (pxWidth / density);
        //AdSize adSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context,adWidth);

        AdRequest adRequest = new AdRequest.Builder().build();
        //advertiseView.setAdSize(adSize);
        //advertiseView.loadAd(adRequest);
    }


    @Override
    public void onClick(View view) {
        if(view.getId() == R.id.btn_exit) {
            Bundle bundle = new Bundle();
            bundle.putInt("resultKey", 0);
            getParentFragmentManager().setFragmentResult("reqFinish", bundle);
        }

        this.dismiss();
    }

    private void loadBanner() {
        adView.setAdUnitId(AD_UNIT_ID);
        AdSize adSize = getAdSize();
        adView.setAdSize(adSize);

        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    private AdSize getAdSize() {
        DisplayMetrics displayMetrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);

        float adWidthPixels = adContainer.getWidth();

        // If the ad hasn't been laid out, default to the full screen width.
        if (adWidthPixels == 0f) {
            adWidthPixels = displayMetrics.widthPixels;
        }

        float density = getResources().getDisplayMetrics().density;
        int adWidth = (int) (adWidthPixels / density);

        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth);
    }

    /*
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        Bundle result = new Bundle();

        builder.setMessage(R.string.msg_finish_app)
                .setPositiveButton(R.string.dialog_btn_confirm, new DialogInterface.OnClickListener(){
                    public void onClick(DialogInterface dialog, int id){
                        //mListener.onDialogPositiveClick(FinishAppDialogFragment.this);
                        result.putInt("bundle", 0);
                        getParentFragmentManager().setFragmentResult("reqFinish", result);
                    }
                })
                .setNegativeButton(R.string.dialog_btn_cancel, new DialogInterface.OnClickListener(){
                    public void onClick(DialogInterface dialog, int id){
                        //mListener.onDialogNegativeClick(FinishAppDialogFragment.this);
                        result.putInt("bundle", 1);
                        getParentFragmentManager().setFragmentResult("reqFinish", result);
                    }
                });

        return builder.create();
    }
    */
    // Override the Fragment.onAttach() method to instantiate the NoticeDialogListener
    /*
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // Verify that the host activity implements the callback interface
        try {
            // Instantiate the NoticeDialogListener so we can send events to the host
            mListener = (NoticeDialogListener) context;
        } catch (ClassCastException e) {
            // The activity doesn't implement the interface, throw exception
            throw new ClassCastException(context.toString()
                    + " must implement NoticeDialogListener");
        }
    }
     */

}
