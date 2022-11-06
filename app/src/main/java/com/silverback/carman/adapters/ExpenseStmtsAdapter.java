package com.silverback.carman.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.silverback.carman.BaseActivity;
import com.silverback.carman.R;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.databinding.RecyclerExpenseStmtsBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;

public class ExpenseStmtsAdapter extends RecyclerView.Adapter<ExpenseStmtsAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsAdapter.class);

    // Objects
    private List<ExpenseBaseDao.ExpenseStatements> expList;
    private RecyclerExpenseStmtsBinding binding;
    private String dateFormat;

    public ExpenseStmtsAdapter(List<ExpenseBaseDao.ExpenseStatements> expList){
        super();
        this.expList = expList;

    }

    protected static class ViewHolder extends RecyclerView.ViewHolder {
        RecyclerExpenseStmtsBinding binding;
        public ViewHolder(View view) {
            super(view);
            binding = RecyclerExpenseStmtsBinding.bind(view);
        }

        TextView getStmtsDateView() { return binding.tvStmtsDate;}
        TextView getMileageView() { return binding.tvStmtsMileage; }
        TextView getStmtsExpenseView() { return binding.tvStmtsExpense; }
        TextView getProviderView() { return binding.tvStmtsProvider; }

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View view = inflater.inflate(R.layout.recycler_expense_stmts, parent, false);

        //binding = RecyclerExpenseStmtsBinding.inflate(inflater, parent, false);
        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(view.getLayoutParams());
        params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_EXPENSE);
        view.setLayoutParams(params);

        dateFormat = parent.getResources().getString(R.string.date_format_8);

        return new ViewHolder(view);
    }


    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String date = BaseActivity.formatMilliseconds(dateFormat, expList.get(position).dateTime);
        String mileage = BaseActivity.getDecimalFormatInstance().format(expList.get(position).mileage);
        String total = BaseActivity.getDecimalFormatInstance().format(expList.get(position).totalExpense);
        String name = (expList.get(position).stnName != null)?
                expList.get(position).stnName : expList.get(position).serviceCenter;

        holder.getStmtsDateView().setText(date);
        holder.getMileageView().setText(mileage);
        holder.getStmtsExpenseView().setText(total);
        holder.getProviderView().setText(name);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos, @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, pos, payloads);
        else {
            log.i("partial binding");
            holder.binding.tvStmtsDate.setText(BaseActivity.formatMilliseconds(dateFormat, expList.get(pos).dateTime));
            holder.binding.tvStmtsMileage.setText(BaseActivity.getDecimalFormatInstance().format(expList.get(pos).mileage));
            holder.binding.tvStmtsExpense.setText(BaseActivity.getDecimalFormatInstance().format(expList.get(pos).totalExpense));
            holder.binding.tvStmtsProvider.setText((expList.get(pos).stnName != null)?
                    expList.get(pos).stnName : expList.get(pos).serviceCenter);
        }

    }

    @Override
    public int getItemCount() {
        return expList.size();
    }

    public void setStatsStmtList(List<ExpenseBaseDao.ExpenseStatements> expList) {
        this.expList = expList;

    }


}
