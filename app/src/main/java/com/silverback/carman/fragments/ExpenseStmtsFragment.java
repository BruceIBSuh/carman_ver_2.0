package com.silverback.carman.fragments;


import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.silverback.carman.R;
import com.silverback.carman.adapters.ExpenseStmtsAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.databinding.FragmentExpenseStmtsBinding;
import com.silverback.carman.dialogs.ExpenseStmtsDialog;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.util.ArrayList;
import java.util.List;

public class ExpenseStmtsFragment extends Fragment implements
        AdapterView.OnItemSelectedListener,
        ExpenseStmtsAdapter.ParentFragmentCallback {

    private static final String ExpenseStmtAdUnit = "ca-app-pub-3940256099942544/6300978111";

    private static final int TotalExpense = 0;
    private static final int GasExpense = 1;
    private static final int SvcExpense = 2;

    private FragmentExpenseStmtsBinding binding;
    private CarmanDatabase mRoom;
    private List<ExpenseBaseDao.ExpenseStatement> expenseStatementList;
    private ExpenseStmtsAdapter mAdapter;
    private FragmentSharedModel fragmentModel;
    private ExpenseStmtsDialog expenseDialog;
    private AdView adView;

    private String editMode;
    private int autoId;

    @Keep
    public ExpenseStmtsFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        expenseStatementList = new ArrayList<>();
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);

        this.autoId = requireArguments().getInt("autoId", 0);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentExpenseStmtsBinding.inflate(inflater);
        binding.recyclerStats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerStats.setHasFixedSize(false);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_EXPENSE, 0,
                ContextCompat.getColor(requireContext(), R.color.bgDivider));
        binding.recyclerStats.addItemDecoration(divider);
        mAdapter = new ExpenseStmtsAdapter(this);
        binding.recyclerStats.setAdapter(mAdapter);

        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.spinner_expense_stmts, R.layout.spinner_stat_stmts);
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_stat_dropdown);
        binding.spinnerExpense.setAdapter(spinnerAdapter);
        binding.spinnerExpense.setOnItemSelectedListener(this);
        binding.spinnerExpense.setSelection(TotalExpense);

        queryExpenseByCategory(autoId, Constants.GAS, Constants.SVC);
        fragmentModel.getExpenseCategory().setValue(TotalExpense);

        adView = new AdView(requireContext());
        adView.setAdUnitId(ExpenseStmtAdUnit);
        adView.setAdSize(AdSize.BANNER);
        binding.layoutAdStmts.removeAllViews();
        binding.layoutAdStmts.addView(adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstancestate) {
        super.onViewCreated(view, savedInstancestate);

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {}
            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if(menuItem.getItemId() == android.R.id.home) {
                    if (!TextUtils.isEmpty(editMode)) {
                        Intent resultIntent = new Intent();
                        resultIntent.putExtra("expense", 1);
                        requireActivity().setResult(Constants.REQ_MAIN_EXPENSE_TOTAL, resultIntent);
                        requireActivity().finish();
                    } else requireActivity().finish();
                }

                return true;
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        switch (position) {
            case TotalExpense -> queryExpenseByCategory(autoId, Constants.GAS, Constants.SVC);
            case GasExpense -> queryExpenseByCategory(autoId, Constants.GAS, -1);
            case SvcExpense -> queryExpenseByCategory(autoId, -1, Constants.SVC);
        }

        fragmentModel.getExpenseCategory().setValue(position);
    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {}

    @Override
    public void onExpenseStmtClicked(int position, ExpenseBaseDao.ExpenseStatement stmts) {
        if(expenseDialog == null) expenseDialog = ExpenseStmtsDialog.newInstance();
        else if(expenseDialog.isAdded()) return;

        Bundle args = new Bundle();
        args.putInt("position", position);
        args.putParcelable("stmts", stmts);
        expenseDialog.setArguments(args);
        expenseDialog.show(getChildFragmentManager(), expenseDialog.getTag());

        getChildFragmentManager().setFragmentResultListener("stmts", this, (req, res) -> {
            editMode = res.getString("mode");
            assert editMode != null;

            switch(editMode){
                case "delete" -> {
                    mRoom.expenseBaseModel().deleteExpenseStmts(stmts.category, stmts.rowId);
                    expenseStatementList.remove(position);
                }

                case "update" -> {
                    ExpenseBaseDao.ExpenseStatement result;
                    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        result = requireArguments().getParcelable("parcelable", ExpenseBaseDao.ExpenseStatement.class);
                    } else result = requireArguments().getParcelable("parcelable");

                    assert result != null;
                    expenseStatementList.set(position, result);
                }
            }

            mAdapter.submitList(expenseStatementList);
        });


    }

    public void queryExpenseByCategory(int autoId, int category1, int category2) {
        mRoom.expenseBaseModel().loadExpenseByCategory(autoId, category1, category2).observe (
                getViewLifecycleOwner(), data -> {
                    expenseStatementList.addAll(data);
                    mAdapter.submitList(data);
                });

    }
}
