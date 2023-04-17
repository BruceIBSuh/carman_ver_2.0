package com.silverback.carman.fragments;


import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.silverback.carman.ExpenseActivity;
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
    private CarmanDatabase mRoom;
    private List<ExpenseBaseDao.ExpenseStatement> expenseStatementList;
    private ExpenseStmtsAdapter mAdapter;
    private FragmentSharedModel fragmentModel;
    private ExpenseStmtsDialog expenseDialog;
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
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        FragmentExpenseStmtsBinding binding = FragmentExpenseStmtsBinding.inflate(inflater);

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
        // if any change is made.
        fragmentModel.getExpenseCategory().setValue(position);

    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {}

    @Override
    public void onExpenseStmtClcked(int position, ExpenseBaseDao.ExpenseStatement stmts) {
        log.i("expense statement clicked: %s", stmts.rowId);
        if(expenseDialog == null)  expenseDialog = new ExpenseStmtsDialog();
        //else return;

        Bundle args = new Bundle();
        args.putInt("position", position);
        args.putParcelable("stmts", stmts);
        expenseDialog.setArguments(args);
        getChildFragmentManager().setFragmentResultListener("requestExpense", this, (req, res) ->{
            log.i("result: %s", res.getString("mode"));
            //mAdapter.notifyItemRemoved(res.getInt("position"));
            String result = res.getString("mode");
            assert result != null;
            switch(result){
                case "delete":
                    expenseStatementList.remove(position);
                    mAdapter.submitList(expenseStatementList);
                    mRoom.expenseBaseModel().deleteExpense(stmts.category, stmts.rowId);
                    break;
                case "update":
                    log.i("update mode: %s", stmts.category);
                    ExpenseBaseDao.ExpenseStatement data = res.getParcelable("data");
                    assert data != null;
                    if(stmts.category == 0) {
                        expenseStatementList.set(position, data);
                        //mAdapter.submitList(expenseStatementList);
                        mAdapter.notifyItemChanged(position);

                    } else if(stmts.category == 1) {

                    }
                    break;

                default:break;
            }

        });
        expenseDialog.show(getChildFragmentManager(), expenseDialog.getTag());
    }

    public void queryExpenseByCategory(int autoId, int category1, int category2) {
        mRoom.expenseBaseModel().loadExpenseByCategory(autoId, category1, category2).observe(
                getViewLifecycleOwner(), data -> {
                    expenseStatementList.addAll(data);
                    mAdapter.submitList(data);
                });
    }
}
