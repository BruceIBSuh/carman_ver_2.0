package com.silverback.carman.utils;

import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.EditText;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;

public class NumberTextWatcher implements TextWatcher {
    private static final LoggingHelper log = LoggingHelperFactory.create(NumberTextWatcher.class);

    private final DecimalFormat df;
    private final EditText editText;
    private CharSequence number;

    public NumberTextWatcher(EditText editText) {
        this.editText = editText;
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
    }

    @Override
    public void afterTextChanged(Editable editable) {
        editText.removeTextChangedListener(this);
        String text = editable.toString();
        log.i("liter price: %s", text);
        //if(TextUtils.isEmpty(text)) text = "";
        if(TextUtils.isEmpty(editable)) {
            editText.addTextChangedListener(this);
            return;
        }

        int firstLength, lastLength;
        try {
            firstLength = text.length();
            //if(text.contains(",")) text = text.replaceAll(",", "");
            Number n = df.parse(text);
            int cursorPosition = editText.getSelectionStart();
            editText.setText(df.format(n));

            // Move the cursor at the end of number awaiting number input.
            lastLength = editText.getText().length();
            int selection = (cursorPosition + (lastLength - firstLength));

            if (selection > 0 && selection <= editText.getText().length()) {
                editText.setSelection(selection);
            } else {
                editText.setSelection(editText.getText().length());
            }

        } catch (NumberFormatException | ParseException e) {
            e.printStackTrace();
        }

        editText.addTextChangedListener(this);
    }

    @Override
    public void beforeTextChanged(CharSequence charSequence, int start, int count, int after) {}
    @Override
    public void onTextChanged(CharSequence s, int i, int i1, int i2) {}
}