package com.silverback.carman.utils;

import android.text.Editable;
import android.text.Selection;
import android.text.SpanWatcher;
import android.text.Spannable;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.util.Log;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoardImageSpanHandler implements SpanWatcher {

    private Matcher m;
    private final EditText editText;
    private final OnImageSpanListener mListener;
    private final Editable editable;
    private List<ImageSpan> spanList;

    public interface OnImageSpanListener {
        void notifyAddImageSpan(ImageSpan imgSpan, int position);
        void notifyRemovedImageSpan(int position);
    }

    public BoardImageSpanHandler(EditText editText, OnImageSpanListener listener) {
        this.editable = editText.getText();
        this.editText = editText;
        mListener = listener;
        spanList = new ArrayList<>();

        editText.addTextChangedListener(new TextWatcher() {
            boolean isSurroundedText = false;
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after){
                //Log.d("beforeTextChanged", "start:" + start + "," + "count:" + count + "," + "after:" + after);
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                //Log.d("onTextChanged", "start:" + start + "," + "before:" + before + "," + "count:" + count);
                if(count == 0 && before == 1) {
                    for(ImageSpan span : spanList) {
                        if(start == editable.getSpanEnd(span)) {
                            Selection.setSelection(editable, editable.getSpanEnd(span));
                            editText.post(() -> Selection.setSelection(editable, editable.getSpanStart(span) - 1));
                            break;
                        }
                    }

                } else if(count == 0 && before > 1) isSurroundedText = true;
            }

            @Override
            public void afterTextChanged(Editable s){
                //Log.d("afterTextChanged", s + "," + "isSurrounded:" + isSurroundedText);
                if(!isSurroundedText) return;
                int size = spanList.size();

                for(int i = 0; i < size; i++) {
                    if(s.getSpanStart(spanList.get(i)) == -1) {
                        mListener.notifyRemovedImageSpan(i);
                        spanList.remove(spanList.get(i));
                        size--;
                        i--;
                    }
                }
            }

        });
    }

    @Override
    public void onSpanAdded(Spannable text, Object what, int start, int end) {
        if(what instanceof ImageSpan) {
            String tag = text.toString().substring(start, end);
            m = Pattern.compile("\\d").matcher(tag);
            while(m.find()) {
                int position = Integer.parseInt(m.group());
                spanList.add(position, (ImageSpan)what);
                mListener.notifyAddImageSpan((ImageSpan)what, position);
            }

            resetImageSpanTag(text);
            editText.requestFocus();
        }
    }

    @Override
    public void onSpanRemoved(Spannable text, Object what, int start, int end) {
        if(what instanceof ImageSpan) {
            resetImageSpanTag(text);
            String tag = text.toString().substring(start, end);
            m = Pattern.compile("\\d").matcher(tag);
            while(m.find()) {
                int position = Integer.parseInt(m.group());
                spanList.remove(what);
                mListener.notifyRemovedImageSpan(position);
            }
        }
    }

    @Override
    public void onSpanChanged(Spannable text, Object what, int ostart, int oend, int nstart, int nend) {
        if(what == Selection.SELECTION_END) {
            for(ImageSpan span : spanList) {
                if(text.getSpanStart(span) == nstart) {
                    editText.post(() -> Selection.setSelection(text, text.getSpanStart(span) - 1));
                    break;
                }
            }
        }
    }

    public void setImageSpanList(List<ImageSpan> spans) {
        spanList = spans;
        m = Pattern.compile("\\[image_\\d+]\\n").matcher(editable);
        int index = 0;
        while(m.find()) {
            editable.setSpan(spanList.get(index), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            editable.setSpan(this, m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            index++;
        }
    }

    public void setImageSpan(ImageSpan span) {
        int curpos = editText.getSelectionStart();
        int imgTag = (spanList.isEmpty())? 0 : getSpanTag(curpos);
        String markup = "[image_" + imgTag + "]\n";
        editable.insert(curpos, markup);
        editable.setSpan(this, curpos, curpos + markup.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        editable.setSpan(span, curpos, curpos + markup.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        if(curpos + markup.length() < editable.length()) {
            editable.replace(curpos + markup.length(), curpos + markup.length() + 1, "");
        }
    }

    public void removeImageSpan(int position) {
        if(spanList.isEmpty()) return;
        int start = editable.getSpanStart(spanList.get(position));
        int end = editable.getSpanEnd(spanList.get(position));

        try { editable.replace(start, end, ""); }
        catch(IndexOutOfBoundsException e) {
            resetImageSpanTag(editable);
            editable.removeSpan(spanList.get(position));
            mListener.notifyRemovedImageSpan(position);
        }
    }

    private int getSpanTag(int cursor) {
        int index = 0;
        for(ImageSpan span : spanList) {
            if(cursor > editable.getSpanStart(span)) index++;
            else break;
        }

        return index;
    }

    private void resetImageSpanTag(Spannable text) {
        m = Pattern.compile("\\[image_\\d]\\n").matcher(text);
        int tag = 0;
        while(m.find()) {
            editable.replace(m.start(), m.end(), "[image_" + tag + "]\n");
            tag++;
        }
    }
}