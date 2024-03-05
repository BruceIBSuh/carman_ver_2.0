package com.silverback.carman.utils;

import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.EditText;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;
import java.util.Objects;

public class NumberTextWatcher implements TextWatcher {

    private final DecimalFormat df;
    private final EditText editText;

    public NumberTextWatcher(EditText editText) {
        this.editText = editText;
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
    }

    @Override
    public void afterTextChanged(Editable editable) {
        editText.removeTextChangedListener(this);
        String text = editable.toString();

        if(TextUtils.isEmpty(editable)) {
            editText.addTextChangedListener(this);
            return;
        }

        int firstLength, lastLength;
        try {
            firstLength = text.length();
            Number n = df.parse(text);

            int cursorPosition = editText.getSelectionStart();
            editText.setText(df.format(n));

            lastLength = editText.getText().length();
            int selection = (cursorPosition + (lastLength - firstLength));

            if (selection > 0 && selection <= editText.getText().length()) {
                editText.setSelection(selection);
            } else {
                editText.setSelection(editText.getText().length());
            }

        } catch (NumberFormatException | ParseException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        editText.addTextChangedListener(this);
    }

    @Override
    public void beforeTextChanged(CharSequence charSequence, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int i, int i1, int i2) {}
}