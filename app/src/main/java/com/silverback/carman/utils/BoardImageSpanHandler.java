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

public class BoardImageSpanHandler  {
    private Matcher m;
    private final EditText editText;
    private final OnImageSpanListener mListener;
    private final Editable editable;
    private List<ImageSpan> spanList;

    private final String Markup;
    private boolean isSurroundedText;
    private final int flag;


    public interface OnImageSpanListener {
        void notifyAddImageSpan(ImageSpan imgSpan, int position);
        void notifyRemovedImageSpan(int position);
    }

    public BoardImageSpanHandler(EditText editText, OnImageSpanListener listener) {
        this.editable = editText.getText();
        this.editText = editText;
        this.mListener = listener;

        Markup = "\\[image_\\d+]";
        spanList = new ArrayList<>();
        flag = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        isSurroundedText = false;

        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after){}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Log.d("onTextChanged", start + "," + before + "," + count);
                if(count == 0 && before == 1) {
                    isSurroundedText = false;
                    for(ImageSpan span : spanList) {
                        if(start == editable.getSpanEnd(span)) {
                            Selection.setSelection(editable, editable.getSpanEnd(span));
                            editText.post(() -> {
                                Selection.setSelection(editable, editable.getSpanStart(span) - 1);
                                editable.insert(start, "\n");
                            });
                            break;
                        }
                    }
                } else if(count == 0 && before > 1) isSurroundedText = true;
            }

            @Override
            public void afterTextChanged(Editable s){
                m = Pattern.compile(Markup).matcher(editable);
                while(m.find()) {
                    Log.d("Image markup found", m.group());
                }
                if(!isSurroundedText) return;
//                int size = spanList.size();
//                for(int i = 0; i < size; i++) {
//                    if(s.getSpanStart(spanList.get(i)) == -1) {
//                        Log.d("afterTextChanged", String.valueOf(i));
//                        mListener.notifyRemovedImageSpan(i);
//                        spanList.remove(spanList.get(i));
//                        size--;
//                        i--;
//                    }
//                }
            }

        });

        editText.setOnClickListener(v -> {
            if(isSurroundedText) return;

            int start = Selection.getSelectionStart(editable);
            int end = Selection.getSelectionEnd(editable);

            for(ImageSpan span : spanList) {
                if(start == editable.getSpanStart(span)) {
                    Selection.setSelection(editable, start - 1);
                    break;
                } else if(end == editable.getSpanEnd(span)) {
                    Selection.setSelection(editable, end + 1);
                    break;
                }
            }

            editText.requestFocus();
        });
    }

    /*
    @Override
    public void onSpanAdded(Spannable text, Object what, int start, int end) {
//        Log.d("onSpanAdded", what + "," + (what instanceof ImageSpan));
//        if(what instanceof ImageSpan) {
//            String tag = text.toString().substring(start, end);
//            m = Pattern.compile("\\d").matcher(tag);
//            while(m.find()) {
//                int position = Integer.parseInt(m.group());
//                spanList.add(position, (ImageSpan)what);
//                mListener.notifyAddImageSpan((ImageSpan)what, position);
//            }
//
//            resetImageSpanTag(text);
//
//        }
    }

    @Override
    public void onSpanRemoved(Spannable text, Object what, int start, int end) {
//        if(what instanceof ImageSpan) {
//            resetImageSpanTag(text);
//            String tag = text.toString().substring(start, end);
//            m = Pattern.compile("\\d").matcher(tag);
//            while(m.find()) {
//                int position = Integer.parseInt(m.group());
//                spanList.remove(what);
//                mListener.notifyRemovedImageSpan(position);
//            }
//        }
    }

    @Override
    public void onSpanChanged(final Spannable text, final Object what,
                              final int ostart, final int oend,
                              final int nstart, final int nend) {


//        if(what == Selection.SELECTION_END) {
//            for(ImageSpan span : spanList) {
//                if(text.getSpanStart(span) == nstart) {
//                    editText.post(() -> Selection.setSelection(text, text.getSpanStart(span) - 1));
//                    break;
//                }
//            }
//        }
    }

     */

    public void setImageSpanList(List<ImageSpan> spans) {
        spanList = spans;
        m = Pattern.compile(Markup).matcher(editable);
        int index = 0;
        while(m.find()) {
            int num = Integer.parseInt(m.group().replaceAll("[^0-9]", ""));
            Log.d("Matcher:", m.group() + "," + num);

            editable.setSpan(spanList.get(index), m.start(), m.end(), flag);
            editable.setSpan(this, m.start(), m.end(), flag);
            //mListener.notifyAddImageSpan(spanList.get(num), num);
            index++;
        }
    }

    public void setImageSpan(ImageSpan span) {
        int curpos = editText.getSelectionStart();
        int imgTag = (spanList.isEmpty())? 0 : getSpanTag(curpos);

        String markup = "[image_" + imgTag + "]";
        Log.d("markup added:", markup + "," +imgTag);

        editable.insert(curpos, markup);
        editable.setSpan(this, curpos, curpos + markup.length(), flag);
        editable.setSpan(span, curpos, curpos + markup.length(), flag);
        spanList.add(imgTag, span);

        editable.insert(editable.getSpanEnd(span), "\n");
        mListener.notifyAddImageSpan(span, imgTag);

        resetImageSpanTag(editable);
        editText.requestFocus();
    }

    public void removeImageSpan(int position) {
        Log.d("removeImageSpan", spanList.size() + "," + position);
        if(spanList.isEmpty()) return;

        int start = editable.getSpanStart(spanList.get(position));
        int end = editable.getSpanEnd(spanList.get(position));
        editable.replace(start, end, "");

        editable.removeSpan(spanList.get(position));
        spanList.remove(spanList.get(position));
        mListener.notifyRemovedImageSpan(position);

        Selection.setSelection(editable, start);
        editText.requestFocus();
        resetImageSpanTag(editable);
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
        m = Pattern.compile(Markup).matcher(text);
        int tag = 0;
        while(m.find()) {
            Log.d("reset Tag:", m.group());
            editable.replace(m.start(), m.end(), "[image_" + tag + "]");
            tag++;
        }

        Log.d("reset spannable:", text.toString());
    }
}