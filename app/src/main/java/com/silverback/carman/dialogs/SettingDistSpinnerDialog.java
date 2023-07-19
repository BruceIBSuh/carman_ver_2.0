package com.silverback.carman.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.silverback.carman.R;
import com.silverback.carman.adapters.SigunSpinnerAdapter;
import com.silverback.carman.databinding.DialogSettingSpinnerBinding;
import com.silverback.carman.threads.DistSpinnerTask;
import com.silverback.carman.threads.DistrictDownloadRunnable;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.OpinetViewModel;

import java.util.ArrayList;
import java.util.List;

public class SettingDistSpinnerDialog extends DialogFragment implements
        AdapterView.OnItemSelectedListener {

    private DialogSettingSpinnerBinding binding;
    private OpinetViewModel opinetModel;
    private DistSpinnerTask spinnerTask;
    private ArrayAdapter<CharSequence> sidoAdapter;
    private SigunSpinnerAdapter sigunAdapter;
    private FragmentSharedModel fragmentModel;
    private int mSidoItemPos, mSigunItemPos, tmpSidoPos, tmpSigunPos;
    private final String distCode;

    public SettingDistSpinnerDialog(String distCode) {
        this.distCode = distCode;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        opinetModel = new ViewModelProvider(this).get(OpinetViewModel.class);
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        binding = DialogSettingSpinnerBinding.inflate(getLayoutInflater());
        binding.spinnerSido.setOnItemSelectedListener(this);
        binding.spinnerSigun.setOnItemSelectedListener(this);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog dialog = builder.setView(binding.getRoot())
                .setTitle(R.string.pref_dialog_district_title)
                .setPositiveButton(getString(R.string.dialog_btn_confirm), (v,which) -> setSigunSpinnerList())
                .setNegativeButton(getString(R.string.dialog_btn_cancel), (v, which) -> dismiss())
                .create();
        dialog.show();

        if(!TextUtils.isEmpty(distCode)){
            int sidoCode = Integer.parseInt(distCode.substring(0, 2));
            mSidoItemPos = (sidoCode < 14) ? sidoCode - 1 : sidoCode - 3;
        }

        sidoAdapter = ArrayAdapter.createFromResource(requireContext(),
                R.array.sido_name, R.layout.spinner_settings_entry
        );

        sidoAdapter.setDropDownViewResource(R.layout.spinner_settings_dropdown);
        binding.spinnerSido.setAdapter(sidoAdapter);
        binding.spinnerSido.setSelection(mSidoItemPos, true);
        sigunAdapter = new SigunSpinnerAdapter(getContext());

        opinetModel.getSpinnerDataList().observe(this, sigunList -> {
            if(sigunAdapter.getCount() > 0) sigunAdapter.removeAll();
            sigunAdapter.addSigunList(sigunList);
            if(mSidoItemPos != tmpSidoPos) mSigunItemPos = 0;
            else {
                int position = 0;
                for(DistrictDownloadRunnable.Area code :  sigunList) {
                    if (code.getAreaCd().equals(distCode)) mSigunItemPos = position;
                    position++;
                }
            }
            binding.spinnerSigun.setAdapter(sigunAdapter);
            binding.spinnerSigun.setSelection(mSigunItemPos, true);
        });

        return dialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if(spinnerTask != null) spinnerTask = null;
    }



    @Override
    public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {
        if(adapterView == binding.spinnerSido) {
            spinnerTask = ThreadManager.loadDistSpinnerTask(getContext(), opinetModel, pos);
            if(mSidoItemPos != pos) mSigunItemPos = 0;
            tmpSidoPos = pos;
        } else tmpSigunPos = pos;
    }

    @Override
    public void onNothingSelected(AdapterView<?> adapterView) {}

    private void setSigunSpinnerList() {
        mSidoItemPos = tmpSidoPos;
        mSigunItemPos = tmpSigunPos;

        List<String> defaults = new ArrayList<>();
        defaults.add((String)sidoAdapter.getItem(mSidoItemPos));
        defaults.add(sigunAdapter.getItem(mSigunItemPos).getAreaName());
        defaults.add(sigunAdapter.getItem(mSigunItemPos).getAreaCd());

        fragmentModel.getDefaultDistrict().setValue(defaults);
    }
}
