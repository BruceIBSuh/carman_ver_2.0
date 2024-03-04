package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogNumberPadBinding;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Objects;

public class NumberPadDialog extends DialogFragment implements View.OnClickListener{

    private final String[] arrNumber = { "100", "50", "10", "1"};
    private final String[] arrCurrency = { "5만", "1만", "5천", "1천" };

    private DialogNumberPadBinding binding;
    private DecimalFormat df;
    private int viewId;
    private int value;
    private String initValue, itemLabel, numberType;
    private boolean isCurrency;
    private boolean isPlus;

    public NumberPadDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            viewId = getArguments().getInt("viewId");
            initValue = getArguments().getString("initValue");
            itemLabel = getArguments().getString("title");
            numberType = getArguments().getString("type");
        }

        df = (DecimalFormat) NumberFormat.getNumberInstance();
        df.applyPattern("#,###");
        value = 0;
        isPlus = true;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {

        binding = DialogNumberPadBinding.inflate(getLayoutInflater());
        binding.tvNumpadDefault.setText(initValue);

        binding.tvNumpadDefault.addTextChangedListener(new TextWatcher() {
           @Override
           public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
           @Override
           public void onTextChanged(CharSequence s, int start, int before, int count) {}
           @Override
           public void afterTextChanged(Editable editable){
               binding.tvNumpadDefault.removeTextChangedListener(this);
               try {
                   value = Integer.parseInt(editable.toString().replaceAll(",", ""));
                   String formatted = df.format(value);
                   binding.tvNumpadDefault.setText(formatted);
                   binding.tvNumpadDefault.setSelection(formatted.length());
               } catch(NumberFormatException e) {
                   StackTraceElement[] elements = e.getStackTrace();
                   for(StackTraceElement element : elements) {
                       Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                   }
               }

               binding.tvNumpadDefault.addTextChangedListener(this);

           }
        });

        binding.imgbtnSign.setOnClickListener(this);
        binding.btnNumpadBtn1.setOnClickListener(this);
        binding.btnNumpadBtn2.setOnClickListener(this);
        binding.btnNumpadBtn3.setOnClickListener(this);
        binding.btnNumpadBtn4.setOnClickListener(this);
        binding.btnDirectInput.setOnClickListener(this);

        switch(numberType) {
            case "distance":
                isCurrency = setInputNumberPad(arrNumber, getString(R.string.unit_km));
                binding.btnDirectInput.setVisibility(View.GONE);
                break;

            case "payment":
                isCurrency = setInputNumberPad(arrCurrency, getString(R.string.unit_won));
                binding.btnDirectInput.setVisibility(View.GONE);
                break;
        }

        binding.tvNumpadTitle.setText(itemLabel);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setView(binding.getRoot())
                .setPositiveButton(getString(R.string.btn_confirm), (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putInt("viewId", viewId);
                    result.putInt("number", value);
                    getParentFragmentManager().setFragmentResult("numpad", result);
                }).setNegativeButton(getString(R.string.btn_cancel), (dialog, which) -> {});

        return builder.create();

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onClick(View v) {
        int number = 0;
        try {
            value = Integer.parseInt(binding.tvNumpadDefault.getText().toString().replace(",", ""));
        } catch (NumberFormatException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        if(v.getId() == R.id.imgbtn_sign) {
            isPlus = !isPlus;
            int sign = (isPlus)? R.drawable.ic_plus : R.drawable.ic_minus;
            binding.imgbtnSign.setImageResource(sign);
        } else if(v.getId() == R.id.btn_numpad_btn1) {
            number = (isCurrency) ? 50000 : 100;
        } else if(v.getId() == R.id.btn_numpad_btn2) {
            number = (isCurrency) ? 10000 : 50;
        } else if(v.getId() == R.id.btn_numpad_btn3) {
            number = (isCurrency) ? 5000 : 10;
        } else if(v.getId() == R.id.btn_numpad_btn4) {
            number = (isCurrency) ? 1000 : 1;
        }

        if((value = (isPlus)? value + number : value - number) < 0) {
            value = 0;
            isPlus = !isPlus;
            int sign = (isPlus)? R.drawable.ic_plus : R.drawable.ic_minus;
            binding.imgbtnSign.setImageResource(sign);
        }

        binding.tvNumpadDefault.setText(df.format(value));

    }

    private boolean setInputNumberPad(String[] name, String unit) {
        binding.btnNumpadBtn1.setText(name[0]);
        binding.btnNumpadBtn2.setText(name[1]);
        binding.btnNumpadBtn3.setText(name[2]);
        binding.btnNumpadBtn4.setText(name[3]);
        binding.tvNumpadUnit.setText(unit);
        return unit.equals(getString(R.string.unit_won));
    }
}
