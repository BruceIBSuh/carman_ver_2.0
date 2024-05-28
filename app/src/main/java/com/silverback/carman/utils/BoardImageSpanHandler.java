package com.silverback.carman.utils;

import android.text.Editable;
import android.text.InputFilter;
import android.text.Selection;
import android.text.SpanWatcher;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.util.Log;
import android.view.View;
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
    private boolean isSurroundedText;
    private final int flag;

    private final String prefix;

    public interface OnImageSpanListener {
        void notifyAddImageSpan(ImageSpan imgSpan, int position);
        void notifyRemovedImageSpan(int position);
    }

    public BoardImageSpanHandler(EditText editText, OnImageSpanListener listener) {
        this.editable = editText.getText();
        this.editText = editText;
        this.mListener = listener;

        spanList = new ArrayList<>();
        prefix = "[image_0]";
        flag = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        isSurroundedText = false;

        editText.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after){}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Log.d("TextWacher_on", "start:" + start + "," + "before:" + before + "," + "count:" + count);
                if(count == 0 && before == 1) {
                    isSurroundedText = false;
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

        editText.setOnClickListener(v -> {
            int start = Selection.getSelectionStart(editable);
            int end = Selection.getSelectionEnd(editable);
            for(ImageSpan span : spanList) {
                if(start == editable.getSpanStart(span) || end == editable.getSpanEnd(span)) {
                    Log.d("Click the Span", start + "," + end);
                    editable.insert(editable.getSpanEnd(span), "\n");
                    editText.requestFocus();
                    break;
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
    public void onSpanChanged(final Spannable text, final Object what,
                              final int ostart, final int oend,
                              final int nstart, final int nend) {

        Log.d("onSpanChanged", text + "," + what + "," + ostart + "," + oend + "," + nstart + "," + nend);

        if(what == Selection.SELECTION_START) {
//            if(nstart < prefix.length()) {
//                final int end = Math.max(prefix.length(), Selection.getSelectionEnd(text));
//                Selection.setSelection(text, prefix.length(), end);
//            }

        } else if(what == Selection.SELECTION_END) {
//            final int start = Math.max(prefix.length(), Selection.getSelectionEnd(text));
//            final int end = Math.max(start, nstart);
//            if (end != nstart) {
//                Selection.setSelection(text, start, end);
//            }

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
            editable.setSpan(spanList.get(index), m.start(), m.end(), flag);
            editable.setSpan(this, m.start(), m.end(), flag);
            index++;
        }
    }

    public void setImageSpan(ImageSpan span) {
        int curpos = editText.getSelectionStart();
        int imgTag = (spanList.isEmpty())? 0 : getSpanTag(curpos);
        String markup = "[image_" + imgTag + "]\n";

        editable.insert(curpos, markup);
        editable.setSpan(this, curpos, curpos + markup.length(), flag);
        editable.setSpan(span, curpos, curpos + markup.length(), flag);

        if(curpos + markup.length() < editable.length()) {
            editable.replace(curpos + markup.length(), curpos + markup.length() + 1, "");
        }

//        editText.setFilters(new InputFilter[] { (src, start, end, spanned, dstart, dend) -> {
//            Log.d("InputFilter", src + "start:" + "," + "end: " + end + "," + spanned);
//            final int newStart = Math.max(src.length(), dstart);
//            final int newEnd = Math.max(src.length(), dend);
//            if(newStart != dstart || newEnd != dend) {
//                final SpannableStringBuilder ssb = new SpannableStringBuilder(spanned);
//                ssb.replace(newStart, newEnd, src);
//
//                if(src instanceof Spanned) {
//                    TextUtils.copySpansFrom((Spanned)src, 0, src.length(), null, ssb, newStart);
//                }
//
//                Selection.setSelection(ssb, newStart + src.length());
//                return ssb;
//
//            } else  return null;
//        }});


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