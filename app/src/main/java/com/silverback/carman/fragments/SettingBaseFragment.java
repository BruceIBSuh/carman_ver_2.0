package com.silverback.carman.fragments;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;

import androidx.annotation.Keep;
import androidx.core.content.ContextCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.silverback.carman.R;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class SettingBaseFragment extends PreferenceFragmentCompat {

    public enum AutoInfo { Maker, Model, Type, Engine, Year }

    public interface UpdateFieldListener {
        void updateRegNumDone();
    }

    public SharedPreferences mSettings;
    protected final FirebaseFirestore firestore;
    protected final CollectionReference autoRef;
    public List<String> autoInfoList;
    protected DocumentSnapshot makershot, modelshot;
    protected ObjectAutoMakerData oAutoMakerData;

    protected abstract void setAutoMakerSnapshot(DocumentSnapshot makershot);
    protected abstract void setAutoModelSnapshot(DocumentSnapshot modelshot);

    public SettingBaseFragment() {
        super();
        firestore = FirebaseFirestore.getInstance();
        autoRef = firestore.collection("admin_auto");
        autoInfoList = new ArrayList<>();

    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {

    }

    protected void queryAutoMaker(String automaker) {
        autoRef.whereEqualTo("maker_name", automaker).limit(1).get()
                .addOnSuccessListener(querySnapshot -> {
                    makershot = querySnapshot.getDocuments().get(0);
                    if(makershot.exists()) {
                        oAutoMakerData = makershot.toObject(ObjectAutoMakerData.class);
                        setAutoMakerSnapshot(makershot);
                    }
                }).addOnFailureListener(Throwable::printStackTrace);

//        autoRef.document(automaker).get()
//                .addOnSuccessListener(snapshot -> {
//                    if(snapshot.exists()) setAutoMakerSnapshot(snapshot);
//                }).addOnFailureListener(Throwable::printStackTrace);
    }

//    protected void queryAutoModel(String automaker, String modelName) {
    protected void queryAutoModel(String modelName) {
        makershot.getReference().collection("automodels")
                .whereEqualTo("model_name", modelName).limit(1).get()
                .addOnSuccessListener(queryModelShot -> {
                    modelshot = queryModelShot.getDocuments().get(0);
                    if(modelshot.exists()) setAutoModelSnapshot(modelshot);
                }).addOnFailureListener(Throwable::printStackTrace);

//        autoRef.document(automaker).collection("automodels").document(modelName).get()
//                .addOnSuccessListener(snapshot -> {
//                    if(snapshot.exists()) setAutoModelSnapshot(snapshot);
//                }).addOnFailureListener(Throwable::printStackTrace);
    }

    void setSpannedAutoSummary(Preference pref, String summary) {
        SpannableString sb = new SpannableString(summary);
        String reg = "\\[ \\d+ ]";
        Matcher m = Pattern.compile(reg).matcher(summary);
        while(m.find()) {
            int color = ContextCompat.getColor(requireContext(), R.color.regit_auto_num);
            sb.setSpan(new ForegroundColorSpan(color), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        pref.setSummaryProvider(preference -> sb);
    }

    protected void parseAutoData(String jsonString) {
        try {
            JSONArray jsonArray = new JSONArray(jsonString);
            for(int i = 0; i < jsonArray.length(); i++) {
                String value = jsonArray.isNull(i)? getString(R.string.pref_entry_void):jsonArray.optString(i);
                autoInfoList.add(i, value);
            }
        } catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    @Keep
    protected static class ObjectAutoMakerData {
        @PropertyName("maker_name")
        public String makerName;

        @PropertyName("auto_type")
        public Map<String, Integer> autoTypeMap;

        @PropertyName("engine_type")
        public Map<String, Integer> engineTypeMap;

        @PropertyName("reg_maker")
        public long regMaker;

        public ObjectAutoMakerData() {}
    }

    @Keep
    protected static class ArrayEngineTypes {
        @PropertyName("model_engine")
        public List<String> enginetypeList;
        public ArrayEngineTypes(){}
    }
}
