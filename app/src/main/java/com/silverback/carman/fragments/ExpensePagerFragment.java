package com.silverback.carman.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.GasManagerDao;
import com.silverback.carman.database.ServiceManagerDao;
import com.silverback.carman.databinding.FragmentPagerExpenseBinding;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;

public class ExpensePagerFragment extends Fragment {

    private FragmentPagerExpenseBinding binding;
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentModel;
    private List<GasManagerDao.RecentGasData> gasDataList;
    private List<ServiceManagerDao.RecentServiceData> serviceList;
    private DecimalFormat df;

    private int autoId;
    private int page, category;
    private String lastInfo;

    @Keep
    private ExpensePagerFragment(){}

    public static ExpensePagerFragment getInstance(int pageNumber, int autoId) {
        ExpensePagerFragment instance = new ExpensePagerFragment();
        Bundle args = new Bundle();
        args.putInt("page", pageNumber);
        args.putInt("autoId", autoId);
        instance.setArguments(args);
        return instance;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.page = getArguments().getInt("page");
            this.autoId = getArguments().getInt("autoId");
        }

        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        df = (DecimalFormat) NumberFormat.getInstance();
        df.applyPattern("#,###");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentPagerExpenseBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fragmentModel.getCurrentFragment().observe(getViewLifecycleOwner(), category -> {
            this.category = category;
            dispRecentExpensePager(category, page);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    public void dispRecentExpensePager(int category, int page) {
        this.category = category;
        if(category == Constants.GAS) {
            mRoom.gasManagerModel().loadRecentGasData(autoId).observe(getViewLifecycleOwner(), data -> {
                gasDataList = data;
                lastInfo = (data.size() > page)? displayLastInfo(page): getString(R.string.toast_expense_no_data);
                binding.tvLastInfo.setText(lastInfo);
            });
        } else if(category == Constants.SVC) {
            mRoom.serviceManagerModel().loadRecentServiceData(autoId).observe(getViewLifecycleOwner(), data -> {
                serviceList = data;
                lastInfo = (data.size() > page)?displayLastInfo(page):getString(R.string.toast_expense_no_data);
                binding.tvLastInfo.setText(lastInfo);
            });
        }
    }

    private String displayLastInfo(int page) {
        String format = requireContext().getResources().getString(R.string.date_format_1);
        String won = getString(R.string.unit_won);
        String liter = getString(R.string.unit_liter);

        if(category == Constants.GAS) {
            String date = BaseActivity.formatMilliseconds(format, gasDataList.get(page).dateTime);
            String a = String.format("%-10s%s%s", getString(R.string.gas_label_date), date, "\n");
            String b = String.format("%-10s%s%s%s", getString(R.string.exp_label_odometer), df.format(gasDataList.get(page).mileage), "km", "\n");
            String c = String.format("%-12s%s%s", getString(R.string.gas_label_station), gasDataList.get(page).stnName, "\n");
            String d = String.format("%-12s%s%s%s", getString(R.string.gas_label_expense), df.format(gasDataList.get(page).gasPayment), won, "\n");
            String e = String.format("%-12s%s%s", getString(R.string.gas_label_amount),df.format(gasDataList.get(page).gasAmount), liter);
            return a + b + c + d + e;

        } else if(category == Constants.SVC) {
            if(serviceList == null || serviceList.size() == 0) return null;
            String date = BaseActivity.formatMilliseconds(format, serviceList.get(page).dateTime);
            String a = String.format("%-8s%s%s", getString(R.string.svc_label_date), date,"\n");
            String b = String.format("%-8s%s%s", getString(R.string.svc_label_provider), serviceList.get(page).svcName, "\n");
            String c = String.format("%-8s%s%1s%s", getString(R.string.exp_label_odometer), df.format(serviceList.get(page).mileage), "km", "\n");
            String d = String.format("%-8s%s%1s%s", getString(R.string.svc_label_payment), df.format(serviceList.get(page).totalExpense), won, "\n");

            return a + b + c + d;
        }

        return null;
    }
}
