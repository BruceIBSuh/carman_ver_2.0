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

    // Constants
    private static final String TAG = "NumberTextWatcher";
    private static final LoggingHelper log = LoggingHelperFactory.create(NumberTextWatcher.class);

    // Objects
    private final DecimalFormat df;
    private final EditText editText;

    /*
    static {
        df = BaseActivity.getDecimalFormatInstance();
    }
     */

    public NumberTextWatcher(EditText editText) {
        log.i("NumberTextWatcher:%s", editText.getText());
        this.editText = editText;
        df = (DecimalFormat) NumberFormat.getInstance(Locale.getDefault());
        //df.applyPattern("#,###");
        df.setDecimalSeparatorAlwaysShown(false);
    }

    @Override
    public void afterTextChanged(Editable editable) { // Editable edit = EditText.getText();
        editText.removeTextChangedListener(this);
        String text = editable.toString();
        if(TextUtils.isEmpty(text)) text = "";

        int firstLength, lastLength;
        try {
            firstLength = text.length();
            if(text.contains(",")) text = text.replaceAll(",", "");

            Number n = df.parse(text);
            int cursorPosition = editText.getSelectionStart();
            editText.setText(df.format(n));

            // Move the cursor at the end of number awaiting number input.
            lastLength = editText.getText().length();
            int selection = (cursorPosition + (lastLength - firstLength));
            //Log.d(TAG, "position: " + cursor + ", " + firstLength + ", " + lastLength + ", " + selection);

            if (selection > 0 && selection <= editText.getText().length()) {
                editText.setSelection(selection);
            } else {
                // place cursor at the end when the separator exists.
                editText.setSelection(editText.getText().length());
            }
        } catch (NumberFormatException | ParseException e) { e.printStackTrace(); }

        editText.addTextChangedListener(this);
    }

    @Override
    public void beforeTextChanged(CharSequence charSequence, int start, int count, int after) {}
    @Override
    public void onTextChanged(CharSequence s, int i, int i1, int i2) { log.i("onTextChanged");}
}