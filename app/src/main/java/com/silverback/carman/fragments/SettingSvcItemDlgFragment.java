package com.silverback.carman.fragments;


import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingServiceBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.utils.Constants;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * This fragment is to create a service item which requires the values of item name, mileage, and
 * month to input. The values will be passed back to SettingSvcItemFragment using FragmentModel.
 * getJsonServicItemObj() as JSONObject type.
 */
public class SettingSvcItemDlgFragment extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingSvcItemDlgFragment.class);

    // Objects
    private DialogSettingServiceBinding binding;
    private SharedPreferences mSettings;

    //private FragmentSharedModel fragmentModel;

    public SettingSvcItemDlgFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSettings = PreferenceManager.getDefaultSharedPreferences(requireContext());
        assert mSettings != null;
        //fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }


    //@SuppressWarnings("ConstantConditions")
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        //LayoutInflater inflater = requireActivity().getLayoutInflater();
        //View localView = inflater.inflate(R.layout.dialog_setting_service, null);
        //View localView = View.inflate(getContext(), R.layout.dialog_setting_service, null);
        //EditText etItemName = localView.findViewById(R.id.et_item_name);
        //EditText etMileage = localView.findViewById(R.id.et_mileage);
        //EditText etMonth = localView.findViewById(R.id.et_month);
        //LayoutInflater inflater = requireActivity().getLayoutInflater();
        binding = DialogSettingServiceBinding.inflate(requireActivity().getLayoutInflater());
        String avg = mSettings.getString(Constants.AVERAGE, "5000");

        binding.etMileage.setOnFocusChangeListener((v, hasFocus) -> {
            if(!TextUtils.isEmpty(binding.etMileage.getText()) && !hasFocus) {
                String mileage = binding.etMileage.getText().toString();
                assert avg != null;

                int average = 5000; // Temp code
                int period = Integer.parseInt(mileage);
                int month = (period / average) * 12;
                binding.etMonth.setText(String.valueOf(month))  ;
            }
        });
        /*
        binding.etMonth.setOnFocusChangeListener((v, hasFocus) -> {
            if(!TextUtils.isEmpty(binding.etMileage.getText()) && !hasFocus) {
                int average = Integer.parseInt(mSettings.getString(Constants.AVERAGE, "5000"));
                int calcMileage = (Integer.parseInt(binding.etMileage.getText().toString()) / average) * 12;
                binding.etMonth.setText(String.valueOf(calcMileage));
            }
        });
        */

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        String confirm = getString(R.string.dialog_btn_confirm);
        String cancel = getString(R.string.dialog_btn_cancel);
        builder.setView(binding.getRoot()).setPositiveButton(confirm, (dialog, which) -> {
            Bundle result = new Bundle();
            JSONObject jsonObject = new JSONObject();
            try {
                jsonObject.put("name", binding.etItemName.getText().toString());
                jsonObject.put("mileage", binding.etMileage.getText().toString());
                jsonObject.put("month", binding.etMonth.getText().toString());
                //fragmentModel.getJsonServiceItemObj().setValue(jsonObject);
                result.putString("name", binding.etItemName.getText().toString());
                result.putString("json", jsonObject.toString());
                getParentFragmentManager().setFragmentResult("item", result);

            } catch(JSONException e) { e.printStackTrace();}

        }).setNegativeButton(cancel, (dialog, which) -> dismiss());

        return builder.create();
    }

}
