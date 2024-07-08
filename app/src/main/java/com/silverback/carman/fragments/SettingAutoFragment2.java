package com.silverback.carman.fragments;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
//import android.util.Log;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.views.AutoMakerPreference;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SettingAutoFragment2 extends SettingBaseFragment implements
        Preference.OnPreferenceChangeListener {
    private Context context;
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentModel;
    private AutoMakerPreference autoMaker;
    private ListPreference autoModel, autoType, engineType, autoYear;
    private ListPreference[] arrPrefs;
    private DocumentSnapshot makershot, modelshot;
    private JSONArray jsonAutoArray;
    private AutoModelDialogFragment modelDialog;

    private boolean isMakerChanged, isModelChanged, isYearChanged;
    private int autoId;
    private int numMaker, numModel;
    private boolean isFilterOn;

    @Keep
    public SettingAutoFragment2() {}

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        this.context = context;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.autopreference, rootKey);

        autoMaker = findPreference("automaker");
        autoType = findPreference("autotype");
        engineType = findPreference("enginetype");
        autoModel = findPreference("automodel");
        autoYear = findPreference("autoyear");
        arrPrefs = new ListPreference[] { autoMaker, autoModel, autoType, engineType, autoYear };

        mRoom = CarmanDatabase.getDatabaseInstance(context);
        String autoInfo = requireArguments().getString("autoInfo");
        autoId = requireArguments().getInt("autoId");
        jsonAutoArray = new JSONArray();

        if(!TextUtils.isEmpty(autoInfo)){
            parseAutoData(autoInfo);
            for(int i = 0; i < arrPrefs.length; i++) {
                arrPrefs[i].setValue(autoInfoList.get(i));
            }
        } else {
            for(ListPreference pref : arrPrefs) {
                pref.setValue(getString(R.string.pref_entry_void));
            }
        }

        setAutoMakerEntries();
        setAutoYearEntries();

        autoMaker.setOnPreferenceChangeListener(this);
        autoType.setOnPreferenceChangeListener(this);
        autoModel.setOnPreferenceChangeListener(this);
        engineType.setOnPreferenceChangeListener(this);
        autoYear.setOnPreferenceChangeListener(this);

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {}

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                Log.i("isPrefChanged:", isMakerChanged + "," + isModelChanged);
                if(menuItem.getItemId() == android.R.id.home) {
                    if(!isMakerChanged && !isModelChanged && !isYearChanged) return false;
                    else {
                        final int index = autoMaker.findIndexOfValue(autoMaker.getValue());
                        Log.i("automaker index:", index + "," + jsonAutoArray);
                        if(index > 0) fragmentModel.getAutoData().setValue(jsonAutoArray);
                        else fragmentModel.getAutoData().setValue(null);
                    }
                }
                return false;
            }
        }, this.getViewLifecycleOwner());

    }

    @Override
    public boolean onPreferenceChange(@NonNull Preference preference, Object value) {



        final String newValue = (String) value;
        final String oldValue = ((ListPreference)preference).getValue();
        if(Objects.equals(newValue, oldValue)) return false;

        switch (preference.getKey()) {
            case "automaker" -> {
                isMakerChanged = true;
                if (autoMaker.findIndexOfValue(oldValue) > 0) {
                    updateRegField(autoMaker, false, () -> {
                        for (int i = 1; i < arrPrefs.length; i++) {
                            arrPrefs[i].setEnabled(false);
                            arrPrefs[i].setValueIndex(0);
                            setAutoPreferenceSummary(arrPrefs[i], 0);
                        }

                        if (autoMaker.findIndexOfValue(newValue) > 0) queryAutoMaker(newValue);
                        else {
                            setAutoPreferenceSummary(autoMaker, 0);
                            updateSettingAutoPreference();
                        }
                    });

                } else queryAutoMaker(newValue);

                return true;
            }

            case "autotype" -> {
                isFilterOn = true;
                engineType.setValueIndex(0);
                setAutoModelEntries(newValue, engineType.getValue());
                return true;
            }

            case "enginetype" -> {
                isFilterOn = true;
                autoType.setValueIndex(0);
                setAutoModelEntries(autoType.getValue(), newValue);
                return true;
            }

            case "automodel" -> {
                isModelChanged = true;
                if (autoModel.findIndexOfValue(oldValue) > 0) {
                    updateRegField(autoModel, false, () -> {
                        if (autoModel.findIndexOfValue(newValue) > 0) {
                            queryAutoModel(makershot, newValue);
                        } else {
                            for (int i = 1; i < arrPrefs.length; i++) {
                                arrPrefs[i].setEnabled(true);
                                arrPrefs[i].setValueIndex(0);
                                setAutoPreferenceSummary(arrPrefs[i], 0);
                            }

                            setAutoModelEntries(autoType.getValue(), engineType.getValue());
                            updateSettingAutoPreference();
                        }
                    });

                } else queryAutoModel(makershot, newValue);

                return true;
            }

            case "autoyear" -> {
                isYearChanged = true;
                if (autoYear.findIndexOfValue(newValue) > 0) {
                    autoYear.setValue(newValue);
                    setAutoPreferenceSummary(autoYear, 0);
                    autoYear.setEnabled(false);

                    updateSettingAutoPreference();
                }

                return true;
            }

            default -> { return false; }
        }
    }

    public void setAutoMakerSnapshot(DocumentSnapshot makershot) {
        this.makershot = makershot;
        autoMaker.showProgressBar(false);
        autoMaker.setEnabled(true);

        if(oAutoMakerData.autoTypeMap != null) {
            Map<String, Integer> autoTypeMap = oAutoMakerData.autoTypeMap;
            List<String> autoTypeList = new ArrayList<>(autoTypeMap.keySet());
            autoTypeList.add(0, getString(R.string.pref_entry_void));
            String[] arrAutotype = autoTypeList.toArray(new String[0]);

            if(!autoType.isEnabled()) autoType.setEnabled(true);
            autoType.setEntries(arrAutotype);
            autoType.setEntryValues(arrAutotype);
        }

        if(oAutoMakerData.engineTypeMap != null) {
            Map<String, Integer> engineTypeMap = oAutoMakerData.engineTypeMap;
            List<String> engineTypeList = new ArrayList<>(engineTypeMap.keySet());
            engineTypeList.add(0, getString(R.string.pref_entry_void));
            String[] arrEngineType = engineTypeList.toArray(new String[0]);

            if(!engineType.isEnabled()) engineType.setEnabled(true);
            engineType.setEntries(arrEngineType);
            engineType.setEntryValues(arrEngineType);
        }

        if(!autoYear.isEnabled()) autoYear.setEnabled(true);
        setAutoPreferenceSummary(autoYear, 0);

        if(!autoModel.isEnabled()) autoModel.setEnabled(true);
        isFilterOn = false;
        setAutoModelEntries(autoType.getValue(), engineType.getValue());

        if(isMakerChanged) {
            autoMaker.setValue(oAutoMakerData.autoMaker.get(0));
            updateRegField(autoMaker, true, () -> {
                final int index = autoMaker.findIndexOfValue(autoMaker.getValue());
                if(index > 0) {
                    updateSettingAutoPreference();
                    setAutoPreferenceSummary(autoMaker, numMaker);
                } else setAutoPreferenceSummary(autoMaker, 0);
            });

        } else {
            autoMaker.setValue(oAutoMakerData.autoMaker.get(0));
            int regnum = (int) oAutoMakerData.regMaker;
            setAutoPreferenceSummary(autoMaker, regnum);

            // TEST CODE
            updateSettingAutoPreference();
        }
    }

    public void setAutoModelSnapshot(@NonNull DocumentSnapshot modelshot) {
        this.modelshot = modelshot;
        if(isModelChanged) {
            autoModel.setValue(oAutoModelData.autoModel.get(0));
            autoYear.setValueIndex(0);

            final String type = getString(R.string.setting_dialog_autotype);
            final String engine = getString(R.string.setting_dialog_enginetype);
            List<String> typeList = oAutoModelData.modelTypeList;
            List<String> engineList = oAutoModelData.modelEngine;

            if(typeList.size() > 1 && engineList.size() > 1) {
                String[] arrType = typeList.toArray(new String[0]);
                modelDialog = new AutoModelDialogFragment(type, arrType);
                modelDialog.show(getChildFragmentManager(), getTag());

                getChildFragmentManager().setFragmentResultListener("automodel", this, (req, res) -> {
                    String result = res.getString("autospec");
                    setModelSpec(autoType, result);
                    showTypeSelectDialog(engineType, engineList, engine);
                });

            } else if(typeList.size() > 1 && engineList.size() == 1) {
                setModelSpec(engineType, engineList.get(0));
                showTypeSelectDialog(autoType, typeList, type);

            } else if(typeList.size() == 1 && engineList.size() > 1) {
                setModelSpec(autoType, typeList.get(0));
                showTypeSelectDialog(engineType, engineList, engine);

            } else {
                setModelSpec(autoType, typeList.get(0));
                setModelSpec(engineType, engineList.get(0));

                updateRegField(autoModel, true, () -> {
                    autoModel.setEnabled(true);
                    final int index = autoModel.findIndexOfValue(autoModel.getValue());
                    if(index > 0) updateSettingAutoPreference();
                });
            }

        } else {
            Log.i("model unchanged", autoMaker.getValue());
            autoModel.setValue(oAutoModelData.autoModel.get(0));
            int regModel = (int)oAutoModelData.regModel;
            setAutoPreferenceSummary(autoModel, regModel);

            for(int i = 2; i < arrPrefs.length; i++) {
                setAutoPreferenceSummary(arrPrefs[i], 0);
                if(arrPrefs[i].findIndexOfValue(arrPrefs[i].getValue()) > 0) {
                    arrPrefs[i].setEnabled(false);
                }
            }
        }
    }

    private void showTypeSelectDialog(ListPreference pref, List<String> typeList, String title) {
        String[] arrType = typeList.toArray(new String[0]);
        modelDialog = new AutoModelDialogFragment(title, arrType);
        modelDialog.show(getChildFragmentManager(), getTag());

        getChildFragmentManager().setFragmentResultListener("automodel", this, (req, res) -> {
            String result = res.getString("autospec");
            setModelSpec(pref, result);

            updateRegField(autoModel, true, () -> {
                autoModel.setEnabled(true);
                final int index = autoModel.findIndexOfValue(autoModel.getValue());
                if(index > 0) updateSettingAutoPreference();
            });
        });
    }

    private void setModelSpec(ListPreference pref, String type) {
        pref.setValue(type);
        setAutoPreferenceSummary(pref, 0);
        pref.setEnabled(false);
    }

    private void setAutoMakerEntries() {
        autoRef.orderBy("auto_maker").get().addOnSuccessListener(queries -> {
            List<String> autoMakerList = new ArrayList<>();
            autoMakerList.add(0, getString(R.string.pref_entry_void));
            for(QueryDocumentSnapshot snapshot : queries) {
                oAutoMakerData = snapshot.toObject(SettingBaseFragment.AutoMakerDataObject.class);
                String maker = oAutoMakerData.autoMaker.get(0);
                autoMakerList.add(maker);
            }

            autoMaker.setEntries(autoMakerList.toArray(new CharSequence[0]));
            autoMaker.setEntryValues(autoMakerList.toArray(new CharSequence[0]));

            if(autoMaker.findIndexOfValue(autoMaker.getValue()) != 0) {
                autoMaker.showProgressBar(true);
                autoMaker.setEnabled(false);
                queryAutoMaker(autoMaker.getValue());
            } else {
                for (ListPreference listPreference : arrPrefs) {
                    setAutoPreferenceSummary(listPreference, 0);
                    listPreference.setEnabled(false);
                }
                autoMaker.setEnabled(true);
            }
        });
    }

    private void setAutoModelEntries(String modeltype, String enginetype) {
        List<String> autoModelList = new ArrayList<>();
        autoModelList.add(0, getString(R.string.pref_entry_void));
        Query query = makershot.getReference().collection("automodels");

        if(isFilterOn && autoType.findIndexOfValue(modeltype) > 0) {
            query = query.whereArrayContains("model_type", modeltype);
            autoType.setValue(modeltype);
        } else if(isFilterOn && engineType.findIndexOfValue(enginetype) > 0) {
            query = query.whereArrayContains("model_engine", enginetype);
            engineType.setValue(enginetype);
        }


        setAutoPreferenceSummary(autoType, 0);
        setAutoPreferenceSummary(engineType, 0);

        query.orderBy("auto_model").get().addOnSuccessListener(queries -> {
            for(QueryDocumentSnapshot modelshot : queries) {
                oAutoModelData = modelshot.toObject(SettingBaseFragment.AutoModelDataObject.class);
                autoModelList.add(oAutoModelData.autoModel.get(0));
            }

            autoModel.setEntries(autoModelList.toArray(new String[0]));
            autoModel.setEntryValues(autoModelList.toArray(new String[0]));
            isFilterOn = false;

            if(autoModel.findIndexOfValue(autoModel.getValue()) > 0) {
                queryAutoModel(makershot, autoModel.getValue());
            } else setAutoPreferenceSummary(autoModel, 0);

        }).addOnFailureListener(Throwable::printStackTrace);
    }

    private void setAutoYearEntries() {
        List<String> yearList = new ArrayList<>();
        yearList.add(0, getString(R.string.pref_entry_void));
        int year = Calendar.getInstance().get(Calendar.YEAR);
        for (int i = year + 1; i >= ((year + 1) - Constants.SETTING_SINCE_YEAR); i--) {
            yearList.add(String.valueOf(i));
        }
        CharSequence[] years = yearList.toArray(new CharSequence[0]);

        autoYear.setEntries(years);
        autoYear.setEntryValues(years);
    }

    private void updateRegField(ListPreference pref, boolean isIncrement,
                                SettingBaseFragment.UpdateFieldListener callback) {
        int inc = (isIncrement) ? 1 : -1;
        if(pref.equals(autoMaker)) {
            firestore.runTransaction(transaction -> {
                DocumentSnapshot snapshot = transaction.get(makershot.getReference());
                if(snapshot.getLong("reg_maker") < 0) {
                    if(isIncrement) transaction.update(makershot.getReference(), "reg_maker", 1);
                    else transaction.update(makershot.getReference(), "reg_maker", 0);
                } else transaction.update(makershot.getReference(), "reg_maker", FieldValue.increment(inc));

                final String model = autoModel.getValue();
                if (autoModel.findIndexOfValue(model) > 0) {
                    transaction.update(modelshot.getReference(), "reg_model", FieldValue.increment(inc));
                    if(engineType.findIndexOfValue(engineType.getValue()) > 0) {
                        FieldPath regEnginePath = FieldPath.of("reg_engine", engineType.getValue());
                        transaction.update(modelshot.getReference(), regEnginePath, FieldValue.increment(inc));

                        FieldPath engineTypePath = FieldPath.of("engine_type", engineType.getValue());
                        transaction.update(makershot.getReference(), engineTypePath, FieldValue.increment(inc));
                    }

                    if(autoType.findIndexOfValue(autoType.getValue()) > 0) {
                        FieldPath regTypePath = FieldPath.of("reg_type", autoType.getValue());
                        transaction.update(modelshot.getReference(), regTypePath, FieldValue.increment(inc));

                        FieldPath autoTypePath = FieldPath.of("auto_type", autoType.getValue());
                        transaction.update(makershot.getReference(), autoTypePath, FieldValue.increment(inc));
                    }
                }

                return null;

            }).addOnSuccessListener(aVoid -> {
                if(isIncrement) {
                    makershot.getReference().get().addOnSuccessListener(doc -> {
                        numMaker = Objects.requireNonNull(doc.getLong("reg_maker")).intValue();
                        setAutoPreferenceSummary(autoMaker, (int)oAutoMakerData.regMaker);

                        for(int i = 1; i < arrPrefs.length; i++) {
                            arrPrefs[i].setValueIndex(0);
                            arrPrefs[i].setSummaryProvider(summary -> getString(R.string.pref_entry_void));
                        }
                        callback.updateRegNumDone();
                    });

                } else callback.updateRegNumDone();

            }).addOnFailureListener(Throwable::printStackTrace);

        } else if(pref.equals(autoModel)) {
            firestore.runTransaction(transaction -> {
                if(transaction.get(modelshot.getReference()).getLong("reg_model") < 0) {
                    if(isIncrement) transaction.update(modelshot.getReference(), "reg_model", 1);
                    else transaction.update(modelshot.getReference(), "reg_model", 0);
                } else transaction.update(modelshot.getReference(), "reg_model", FieldValue.increment(inc));

                if(engineType.findIndexOfValue(engineType.getValue()) > 0) {
                    FieldPath engineTypePath = FieldPath.of("engine_type", engineType.getValue());
                    FieldPath regEnginePath = FieldPath.of("reg_engine", engineType.getValue());
                    transaction.update(makershot.getReference(), engineTypePath, FieldValue.increment(inc));
                    transaction.update(modelshot.getReference(), regEnginePath, FieldValue.increment(inc));
                }

                if(autoType.findIndexOfValue(autoType.getValue()) > 0) {
                    FieldPath autoTypePath = FieldPath.of("auto_type", autoType.getValue());
                    FieldPath regModelType = FieldPath.of("reg_type", autoType.getValue());
                    transaction.update(makershot.getReference(), autoTypePath, FieldValue.increment(inc));
                    transaction.update(modelshot.getReference(), regModelType, FieldValue.increment(inc));
                }

                return null;

            }).addOnSuccessListener(aVoid -> {
                if(isIncrement) {
                    modelshot.getReference().get().addOnSuccessListener(doc -> {
                        numModel = Objects.requireNonNull(doc.getLong("reg_model")).intValue();
                        setAutoPreferenceSummary(autoModel, numModel);
                        callback.updateRegNumDone();
                    });
                } else callback.updateRegNumDone();

            }).addOnFailureListener(Throwable::printStackTrace);
        }
    }

    private void updateSettingAutoPreference()  {
        for (int i = 0; i < arrPrefs.length; i++) {
            String value = arrPrefs[i].getValue();
            Log.i("automaker", arrPrefs[i] + "," + value);
            if (arrPrefs[i].findIndexOfValue(value) == 0) value = null;

            try {jsonAutoArray.put(i, value); }
            catch(JSONException ignore) {}
        }

        String autoData = (jsonAutoArray.isNull(0))? null : jsonAutoArray.toString();
        mRoom.settingPreferenceModel().updateAutoInfo(autoId, autoData);
    }

    private void setAutoPreferenceSummary(ListPreference preference, int num) {
        if(num > 0) {
            String output =  String.format("%s [ %s ]", preference.getValue(), num);
            setSpannedAutoSummary(preference, output);

        } else preference.setSummaryProvider(pref -> preference.getValue());

    }

    public static class AutoModelDialogFragment extends DialogFragment {
        private final String[] types;
        private final String category;

        public AutoModelDialogFragment(String category, String[] types) {
            this.category = category;
            this.types = types;
        }

        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle savedInstanceState) {
            AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
            builder.setTitle(category)
                    .setItems(types, (dialogInterface, i) -> {
                        Bundle result = new Bundle();
                        result.putString("autospec", types[i]);
                        getParentFragmentManager().setFragmentResult("automodel", result);
                    });
            return builder.create();
        }


    }
}
