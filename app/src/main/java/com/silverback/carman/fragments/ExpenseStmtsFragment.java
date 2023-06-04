package com.silverback.carman.fragments;


import android.content.Intent;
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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.silverback.carman.R;
import com.silverback.carman.adapters.ExpenseStmtsAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.databinding.FragmentExpenseStmtsBinding;
import com.silverback.carman.dialogs.ExpenseStmtsDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.util.ArrayList;
import java.util.List;

public class ExpenseStmtsFragment extends Fragment implements
        AdapterView.OnItemSelectedListener,
        ExpenseStmtsAdapter.ParentFragmentCallback {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsFragment.class);

    private static final int TotalExpense = 0;
    private static final int GasExpense = 1;
    private static final int SvcExpense = 2;


    // Objects
    private FragmentExpenseStmtsBinding binding;
    private CarmanDatabase mRoom;
    private List<ExpenseBaseDao.ExpenseStatement> expenseStatementList;
    private ExpenseStmtsAdapter mAdapter;
    private FragmentSharedModel fragmentModel;
    private ExpenseStmtsDialog expenseDialog;

    private String editMode;
    private int autoId;

    public ExpenseStmtsFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        expenseStatementList = new ArrayList<>();
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        expenseDialog = new ExpenseStmtsDialog();
        this.autoId = requireArguments().getInt("autoId", 0);
        log.i("autoId in ExpenseStmtsFragment: %s", autoId);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentExpenseStmtsBinding.inflate(inflater);

        // Create the recyclerview to show the expense list sorted by category
        binding.recyclerStats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerStats.setHasFixedSize(false);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_EXPENSE, 0,
                ContextCompat.getColor(requireContext(), R.color.recyclerDivider));
        binding.recyclerStats.addItemDecoration(divider);
        mAdapter = new ExpenseStmtsAdapter(this);
        binding.recyclerStats.setAdapter(mAdapter);

        // Create the spinner for selecting an expense category.
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.spinner_expense_stmts, R.layout.spinner_stat_stmts);
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_stat_dropdown);
        binding.spinnerExpense.setAdapter(spinnerAdapter);
        binding.spinnerExpense.setOnItemSelectedListener(this);
        binding.spinnerExpense.setSelection(TotalExpense);

        // Initial invoke: REFACTOR required!!!
        queryExpenseByCategory(autoId, Constants.GAS, Constants.SVC);
        fragmentModel.getExpenseCategory().setValue(TotalExpense);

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
                        log.i("edit mode: %s", editMode);
                        Intent resultIntent = new Intent();
                        resultIntent.putExtra("expense", 1);
                        requireActivity().setResult(Constants.REQUEST_MAIN_EXPENSE_TOTAL, resultIntent);
                        requireActivity().finish();
                    } else requireActivity().finish();
                }

                return true;
            }
        });
    }

    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        //expenseStatementList.clear();
        switch(position) {
            case TotalExpense: queryExpenseByCategory(autoId, Constants.GAS, Constants.SVC); break;
            case GasExpense: queryExpenseByCategory(autoId, Constants.GAS, -1); break;
            case SvcExpense: queryExpenseByCategory(autoId, -1,  Constants.SVC); break;
        }

        // A spinner-selected category should be shared with StatGraphFragmeht to redraw the graph
        // when any expense change is made.
        fragmentModel.getExpenseCategory().setValue(position);

    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {}

    @Override
    public void onExpenseStmtClcked(int position, ExpenseBaseDao.ExpenseStatement stmts) {
        if(expenseDialog == null) expenseDialog = new ExpenseStmtsDialog();
        else if(expenseDialog.isAdded()) return;

        Bundle args = new Bundle();
        args.putInt("position", position);
        args.putParcelable("stmts", stmts);
        expenseDialog.setArguments(args);
        expenseDialog.show(getChildFragmentManager(), expenseDialog.getTag());

        getChildFragmentManager().setFragmentResultListener("requestExpense", this, (req, res) ->{
            editMode = res.getString("mode");
            assert editMode != null;

            switch(editMode){
                case "delete":
                    mRoom.expenseBaseModel().deleteExpenseStmts(stmts.category, stmts.rowId);
                    expenseStatementList.remove(position);
                    break;

                case "update":
                    log.i("category: %s", stmts.category);
                    ExpenseBaseDao.ExpenseStatement result = res.getParcelable("parcelable");
                    assert result != null;
                    expenseStatementList.set(position, result);
                    break;

                default:break;
            }

            mAdapter.submitList(expenseStatementList);
        });


    }

    public void queryExpenseByCategory(int autoId, int category1, int category2) {
        mRoom.expenseBaseModel().loadExpenseByCategory(autoId, category1, category2).observe (
                getViewLifecycleOwner(), data -> {
                    log.i("queryExpenseByCategory: %s", data.size());
                    expenseStatementList.addAll(data);
                    mAdapter.submitList(data);
                });

    }
}
