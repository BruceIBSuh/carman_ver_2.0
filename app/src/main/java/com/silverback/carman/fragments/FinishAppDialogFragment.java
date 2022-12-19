package com.silverback.carman.fragments;


import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.silverback.carman.R;
import com.silverback.carman.databinding.FragmentFinishappDialogBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

/**
 * A simple {@link DialogFragment} subclass.
 */
public class FinishAppDialogFragment extends DialogFragment {
    // Logging
    private static final LoggingHelper log = LoggingHelperFactory.create(FinishAppDialogFragment.class);
    private FragmentFinishappDialogBinding binding;

    // Object
    //private NoticeDialogListener mListener;

    /* The activity that creates an instance of this dialog fragment must
     * implement this interface in order to receive event callbacks.
     * Each method passes the DialogFragment in case the host needs to query it. */
    /*
    public interface NoticeDialogListener {
        void onDialogPositiveClick(DialogFragment dialog);
        void onDialogNegativeClick(DialogFragment dialog);
    }

     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentFinishappDialogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }


    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        Bundle result = new Bundle();

        ImageView imgView = new ImageView(this.getContext());
        imgView.setImageResource(R.drawable.ad_ioniq5);
        builder.setView(imgView);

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
