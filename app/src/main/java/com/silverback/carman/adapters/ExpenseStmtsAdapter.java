package com.silverback.carman.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.collect.Lists;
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
    //private final AsyncListDiffer<ExpenseBaseDao.ExpenseStatement> mDiffer;
    private List<ExpenseBaseDao.ExpenseStatement> stmtList;
    private String dateFormat;

    public ExpenseStmtsAdapter(){
        super();
        //mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);
    }

    public ExpenseStmtsAdapter(List<ExpenseBaseDao.ExpenseStatement> stmtList) {
        super();
        this.stmtList = stmtList;
    }

    public void submitList(List<ExpenseBaseDao.ExpenseStatement> stmtList) {
        //mDiffer.submitList(Lists.newArrayList(stmtList));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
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
        //ExpenseBaseDao.ExpenseStatement stmt = mDiffer.getCurrentList().get(position);
        ExpenseBaseDao.ExpenseStatement stmt = stmtList.get(position);


        String date = BaseActivity.formatMilliseconds(dateFormat, stmt.dateTime);
        String mileage = BaseActivity.getDecimalFormatInstance().format(stmt.mileage);
        String total = BaseActivity.getDecimalFormatInstance().format(stmt.totalExpense);
        String name = (stmt.stnName != null)? stmt.stnName : stmt.serviceCenter;

        log.i("statments: %s, %s, %s, %s:", date, mileage, total, name);
        holder.getStmtsDateView().setText(date);
        holder.getMileageView().setText(mileage);
        holder.getStmtsExpenseView().setText(total);
        holder.getProviderView().setText(name);

    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos, @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, pos, payloads);
        else {
            /*
            ExpenseBaseDao.ExpenseStatement stmt = mDiffer.getCurrentList().get(pos);
            holder.binding.tvStmtsDate.setText(BaseActivity.formatMilliseconds(dateFormat, stmt.dateTime));
            holder.binding.tvStmtsMileage.setText(BaseActivity.getDecimalFormatInstance().format(stmt.mileage));
            holder.binding.tvStmtsExpense.setText(BaseActivity.getDecimalFormatInstance().format(stmt.totalExpense));
            holder.binding.tvStmtsProvider.setText((stmt.stnName != null)? stmt.stnName : stmt.serviceCenter);
            */

        }

    }

    @Override
    public int getItemCount() {
        return stmtList.size();
       //return mDiffer.getCurrentList().size();
    }


    private static final DiffUtil.ItemCallback<ExpenseBaseDao.ExpenseStatement> DIFF_CALLBACK_POST =
            new DiffUtil.ItemCallback<ExpenseBaseDao.ExpenseStatement>() {
                @Override
                public boolean areItemsTheSame(@NonNull ExpenseBaseDao.ExpenseStatement oldItem,
                                               @NonNull ExpenseBaseDao.ExpenseStatement newItem) {
                    return oldItem._id ==  newItem._id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ExpenseBaseDao.ExpenseStatement oldItem,
                                                  @NonNull ExpenseBaseDao.ExpenseStatement newItem) {
                    return oldItem._id ==  newItem._id;
                }
            };


}
