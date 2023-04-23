package com.silverback.carman.adapters;

import android.content.Context;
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
import com.silverback.carman.databinding.ItemviewExpenseStmtsBinding;
import com.silverback.carman.dialogs.ExpenseStmtsDialog;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;

import java.util.List;
import java.util.Objects;

public class ExpenseStmtsAdapter extends RecyclerView.Adapter<ExpenseStmtsAdapter.ViewHolder> {

    private static final LoggingHelper log = LoggingHelperFactory.create(ExpenseStmtsAdapter.class);

    public interface ParentFragmentCallback {
        void onExpenseStmtClcked(int position, ExpenseBaseDao.ExpenseStatement stmts);
    }

    //private final Context context;
    private final ParentFragmentCallback callback;
    private final AsyncListDiffer<ExpenseBaseDao.ExpenseStatement> mDiffer;
    private List<ExpenseBaseDao.ExpenseStatement> stmtList;
    private String dateFormat;

    /*
    public ExpenseStmtsAdapter(Context context, List<ExpenseBaseDao.ExpenseStatement> stmtList) {
        this.context = context;
        this.stmtList = stmtList;
        dateFormat = context.getResources().getString(R.string.date_format_8);
    }

     */

    public ExpenseStmtsAdapter(ParentFragmentCallback callback){
        super();
        //this.context = context;
        this.callback = callback;
        mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK_POST);

    }


    public void submitList(List<ExpenseBaseDao.ExpenseStatement> stmtList) {
        mDiffer.submitList(Lists.newArrayList(stmtList));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ItemviewExpenseStmtsBinding binding;
        public ViewHolder(View view) {
            super(view);
            binding = ItemviewExpenseStmtsBinding.bind(view);
        }

        TextView getStmtsDateView() { return binding.tvStmtsDate;}
        TextView getMileageView() { return binding.tvStmtsMileage; }
        TextView getStmtsExpenseView() { return binding.tvStmtsExpense; }
        TextView getProviderView() { return binding.tvStmtsProvider; }

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        //LayoutInflater inflater = LayoutInflater.from(context);
        LayoutInflater inflater = (LayoutInflater)parent.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View view = inflater.inflate(R.layout.itemview_expense_stmts, parent, false);

        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(view.getLayoutParams());
        params.setMargins(0, 0, 0, Constants.DIV_HEIGHT_EXPENSE);
        view.setLayoutParams(params);

        dateFormat = parent.getContext().getResources().getString(R.string.date_format_8);


        return new ViewHolder(view);
    }


    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ExpenseBaseDao.ExpenseStatement stmt = mDiffer.getCurrentList().get(position);
        //ExpenseBaseDao.ExpenseStatement stmt = stmtList.get(position);
        String date = BaseActivity.formatMilliseconds(dateFormat, stmt.dateTime);
        String mileage = BaseActivity.getDecimalFormatInstance().format(stmt.mileage);
        String total = BaseActivity.getDecimalFormatInstance().format(stmt.totalExpense);
        String name = (stmt.stnName != null)? stmt.stnName : stmt.serviceCenter;

        holder.getStmtsDateView().setText(date);
        holder.getMileageView().setText(mileage);
        holder.getStmtsExpenseView().setText(total);
        holder.getProviderView().setText(name);

        holder.binding.getRoot().setOnClickListener(view -> {
            log.i("stmt: %s, %s", stmt.category, stmt.rowId);
            callback.onExpenseStmtClcked(position, stmt);
        });


    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos, @NonNull List<Object> payloads) {
        if(payloads.isEmpty()) super.onBindViewHolder(holder, pos, payloads);
    }

    @Override
    public int getItemCount() {
        //return stmtList.size();
        return mDiffer.getCurrentList().size();
    }


    private static final DiffUtil.ItemCallback<ExpenseBaseDao.ExpenseStatement> DIFF_CALLBACK_POST =
            new DiffUtil.ItemCallback<ExpenseBaseDao.ExpenseStatement>() {
                @Override
                public boolean areItemsTheSame(@NonNull ExpenseBaseDao.ExpenseStatement oldItem,
                                               @NonNull ExpenseBaseDao.ExpenseStatement newItem) {
                    return oldItem.rowId ==  newItem.rowId;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ExpenseBaseDao.ExpenseStatement oldItem,
                                                  @NonNull ExpenseBaseDao.ExpenseStatement newItem) {
                    //return false; //oldItem.dateTime ==  newItem.dateTime;
                    return Objects.equals(oldItem, newItem);
                }
            };


}
