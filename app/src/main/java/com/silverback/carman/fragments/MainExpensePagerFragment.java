package com.silverback.carman.fragments;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.silverback.carman.R;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.GasManagerDao;
import com.silverback.carman.databinding.MainContentPagerConfigBinding;
import com.silverback.carman.databinding.MainContentPagerTotalBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainExpensePagerFragment extends Fragment {
    private static final LoggingHelper log = LoggingHelperFactory.create(MainExpensePagerFragment.class);

    private static final int NumOfPrevMonths = 3;
    private enum ExpensePage { TotalExpense, ConfigExpense }

    private MainContentPagerTotalBinding totalBinding;
    private MainContentPagerConfigBinding expConfigBinding;
    private RecentMonthlyExpense monthlyExpense;
    private ExpensePage expensePage;
    private Calendar calendar;
    private DecimalFormat df;
    //private SimpleDateFormat sdf;
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentSharedModel;
    private int position;
    private int autoId;

    // LONG DISTANCE VOYAGER: MainActivity -> MainContentFragment -> MainContentFeedAdapter
    // -> MainExpensePagerAdapter -> MainExpensePagerFragment: REFACTOR REQUIRED !!!
    // The value is passed from MainContentFragment via FragmentViewModel.get
    private boolean isAnimated;

    private MainExpensePagerFragment() {
        // Required empty public constructor
    }

    public static MainExpensePagerFragment newInstance(int position, int autoId) {
        MainExpensePagerFragment fragment = new MainExpensePagerFragment();
        log.i("expense pager fragment : %s", fragment.hashCode());
        Bundle args = new Bundle();
        args.putInt("position", position);
        args.putInt("autoId", autoId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            position = getArguments().getInt("position");
            autoId = getArguments().getInt("autoId");
        }

        expensePage = ExpensePage.values()[position];
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity().getApplicationContext());
        calendar = Calendar.getInstance(Locale.getDefault());
        fragmentSharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        //sdf = new SimpleDateFormat(getString(R.string.date_format_1), Locale.getDefault());
        //SimpleDateFormat sdf2 = new SimpleDateFormat(getString(R.string.date_format_6), Locale.getDefault());
        //df = new DecimalFormat("#,###");
        df = (DecimalFormat) NumberFormat.getInstance();
        df.applyPattern("#,###");


    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        monthlyExpense = new RecentMonthlyExpense(getViewLifecycleOwner());
        switch(expensePage){
            case TotalExpense:
                totalBinding = MainContentPagerTotalBinding.inflate(inflater, container, false);
                String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
                totalBinding.tvSubtitleMonth.setText(month);
                monthlyExpense.queryThisMonthExpense();
                return totalBinding.getRoot();

            case ConfigExpense:
                expConfigBinding = MainContentPagerConfigBinding.inflate(inflater, container, false);
                monthlyExpense.setMonthlyExpenseConfig();
                return expConfigBinding.getRoot();
        }


        return null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Must instantiate the object here to have getViewLifecycleOwner();
        log.i("monthly expense initially");
        monthlyExpense = new RecentMonthlyExpense(getViewLifecycleOwner());
        switch(expensePage) {
            case TotalExpense:
                String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
                totalBinding.tvSubtitleMonth.setText(month);
                monthlyExpense.queryThisMonthExpense();
                break;
            case ConfigExpense:
                monthlyExpense.setMonthlyExpenseConfig();
                break;
        }

        // When the content fragment replaces the station fragment, the total number animation
        // does not work.
        fragmentSharedModel.getMainAnimActive().observe(getViewLifecycleOwner(), b -> isAnimated = b);

        // ExpenseActivity sends the expense back to MainActivity and the value should be shared
        // MainContentFragment and MainExpensePagerFragment.
        fragmentSharedModel.getTotalExpense().observe(getViewLifecycleOwner(), autoId -> {
            log.i("expense pager update: %s, %s", autoId, this.position);
            monthlyExpense = new RecentMonthlyExpense(getViewLifecycleOwner());
            this.autoId = autoId;
            updateExpense(position);
        });


    }

    public void updateExpense(int position) {
        log.i("update expense:%s", position);
        expensePage = ExpensePage.values()[position];
        switch(expensePage) {
            case TotalExpense:
                monthlyExpense.queryThisMonthExpense();
                break;
            case ConfigExpense:
                monthlyExpense.setMonthlyExpenseConfig();
                break;
        }
    }

    // Animate the number of total expense for this month.
    private void animateTotalExpense(int targetExpense) {
        ValueAnimator animator = ValueAnimator.ofInt(0, targetExpense);
        animator.setDuration(1000);
        animator.setInterpolator(new DecelerateInterpolator());

        if(isAnimated) {
            animator.addUpdateListener(animation -> {
                int currentNum = (int)animation.getAnimatedValue();
                String total = df.format(currentNum);
                totalBinding.tvTotalExpense.setText(total);
            });

        } else totalBinding.tvTotalExpense.setText(df.format(targetExpense));


        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                monthlyExpense.queryPrevMonthExpense();
                //totalBinding.recentGraphView.setExpenseData(totalExpense, getViewLifecycleOwner());
            }
        });

        animator.start();
    }




    // Class for setting a month and query the expenses
    private class RecentMonthlyExpense {
        LifecycleOwner lifeCycleOwner;
        int[] arrExpense;
        int[] arrConfig;
        int totalExpense, count;
        int gasTotal, svcTotal;

        RecentMonthlyExpense(LifecycleOwner lifeCyclerOvwner) {
            this.lifeCycleOwner = lifeCyclerOvwner;
            arrExpense = new int[NumOfPrevMonths];
            arrConfig = new int[4];
            totalExpense = 0;
            count = 1;
        }

        long setThisMonth() {
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            return calendar.getTimeInMillis();
        }

        long setPreviousMonth(boolean isStart) {
            if(isStart) {
                calendar.add(Calendar.MONTH, -1);
                calendar.set(Calendar.DAY_OF_MONTH, 1);
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
            } else {
                calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
            }

            return calendar.getTimeInMillis();
        }

        LiveData<List<ExpenseBaseDao.ExpenseByMonth>> queryMonthlyExpense(long start, long end) {
            return mRoom.expenseBaseModel().loadTotalExpenseByMonth(autoId, start, end);
        }

        // Retrieve the total expense of this month, putting it in the array for the graph and
        // animate the number.
        void queryThisMonthExpense() {
            //calendar.set(Calendar.DAY_OF_MONTH, 1);
            long start = setThisMonth();
            long end = System.currentTimeMillis();

            queryMonthlyExpense(start, end).observe(this.lifeCycleOwner, results -> {
                totalExpense = 0;
                for(ExpenseBaseDao.ExpenseByMonth expense : results) totalExpense += expense.totalExpense;
                arrExpense[0] = totalExpense;
                df.setDecimalSeparatorAlwaysShown(false);

                animateTotalExpense(totalExpense);
            });
        }

        // Query the expense data of previous months except the current one.
        // BUGS AROUND HERE WHEN GETTING RESULT FROM saveExpense()!!!
        // IllegalStateException: Can't access the Fragment View's LifecycleOwner when getView() is null.
        void queryPrevMonthExpense() {
            for(int i = 1; i < NumOfPrevMonths; i++) {
                final int index = i;
                long start = setPreviousMonth(true);
                long end = setPreviousMonth(false);
                queryMonthlyExpense(start, end).observe(getViewLifecycleOwner(), data -> {
                    //calcPrevExpense(index, data);
                    count++;
                    for(ExpenseBaseDao.ExpenseByMonth expense : data) {
                        switch(index) {
                            case 1: arrExpense[1] += expense.totalExpense;break; //last month
                            case 2: arrExpense[2] += expense.totalExpense;break; //two months ago
                            default: break;
                        }
                    }

                    if(count == NumOfPrevMonths) totalBinding.recentGraphView.setGraphData(arrExpense);
                });
            }
        }
//
//        // Calculate  the total expense of last 2 months consecutively, putting them in the array
//        // and animate the graph.
//        void calcPrevExpense(final int index, List<ExpenseBaseDao.ExpenseByMonth> data) {
//            count++;
//            for(ExpenseBaseDao.ExpenseByMonth expense : data) {
//                switch(index) {
//                    case 1: arrExpense[1] += expense.totalExpense;break; //last month
//                    case 2: arrExpense[2] += expense.totalExpense;break; //two months ago
//                    default: break;
//                }
//            }
//
//            if(count == NumOfPrevMonths) totalBinding.recentGraphView.setGraphData(arrExpense);
//        }

        void setMonthlyExpenseConfig() {
            long start = setThisMonth();
            long end = System.currentTimeMillis();

            // First, query the gas and serviee expense in the current month from ExpenseBaseEntity, then
            // retrieve the wash expense from GasManagerEntity.
            mRoom.expenseBaseModel().queryExpenseConfig(autoId, start, end).observe(getViewLifecycleOwner(), configs -> {
                gasTotal = 0;
                svcTotal = 0;
                for(ExpenseBaseDao.ExpenseConfig config : configs) {
                    if(config.category == Constants.GAS) gasTotal += config.totalExpense;
                    else if(config.category == Constants.SVC) svcTotal += config.totalExpense;
                }

                mRoom.gasManagerModel().queryMiscExpense(autoId, start, end).observe(getViewLifecycleOwner(), expenses -> {
                    int washTotal = 0;
                    int miscTotal = 0;
                    for(GasManagerDao.MiscExpense miscExpense : expenses) {
                        washTotal += miscExpense.washPayment;
                        miscTotal += miscExpense.extraPayment;
                    }

                    // Display this month's expense by Category only after querying gas, svc, and
                    // wash done.
                    log.i("config: %s, %s, %s", gasTotal, washTotal, miscTotal);
                    int gasOnly = gasTotal - washTotal - miscTotal;
                    expConfigBinding.tvExpenseGas.setText(df.format(gasOnly));
                    expConfigBinding.tvExpenseSvc.setText(df.format(svcTotal));
                    expConfigBinding.tvExpenseWash.setText(df.format(washTotal));
                    expConfigBinding.tvExpenseMisc.setText(df.format(miscTotal));

                    // Pass the data to the custom graph view.
                    int[] data = {gasOnly, svcTotal, washTotal, miscTotal};
                    expConfigBinding.expenseConfigView.setExpenseConfigData(data);
                });
            });
        }
    }
}