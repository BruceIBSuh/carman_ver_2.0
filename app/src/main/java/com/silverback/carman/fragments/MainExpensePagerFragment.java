package com.silverback.carman.fragments;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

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
    private CarmanDatabase mRoom;
    private FragmentSharedModel fragmentSharedModel;
    private int position;
    private int autoId;
    private boolean isAnimated;

    @Keep
    private MainExpensePagerFragment() {}

    public static MainExpensePagerFragment newInstance(int position, int autoId) {
        MainExpensePagerFragment fragment = new MainExpensePagerFragment();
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
        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity());
        calendar = Calendar.getInstance(Locale.getDefault());
        fragmentSharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        df = (DecimalFormat) NumberFormat.getInstance();
        df.applyPattern("#,###");


    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        monthlyExpense = new RecentMonthlyExpense(getViewLifecycleOwner());
        switch (expensePage) {
            case TotalExpense -> {
                totalBinding = MainContentPagerTotalBinding.inflate(inflater, container, false);
                String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
                totalBinding.tvSubtitleMonth.setText(month);
                monthlyExpense.queryThisMonthExpense();
                return totalBinding.getRoot();
            }

            case ConfigExpense -> {
                log.i("ConfigExpense");
                expConfigBinding = MainContentPagerConfigBinding.inflate(inflater, container, false);
                monthlyExpense.setMonthlyExpenseConfig();
                expConfigBinding.expenseConfigView.invalidate();
                return expConfigBinding.getRoot();
            }

            default -> {
                return null;
            }

        }
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        fragmentSharedModel.isMainNumAnimated().observe(getViewLifecycleOwner(), b -> isAnimated = b);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    private void animateTotalExpense(int targetExpense) {
        if(isAnimated) {
            ValueAnimator animator = ValueAnimator.ofInt(0, targetExpense);
            animator.setDuration(1000);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(animation -> {
                int currentNum = (int)animation.getAnimatedValue();
                String total = df.format(currentNum);
                totalBinding.tvTotalExpense.setText(total);
            });

            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    super.onAnimationEnd(animation);
                    monthlyExpense.queryPrevMonthExpense();
                }
            });

            animator.start();

        } else {
            totalBinding.tvTotalExpense.setText(df.format(targetExpense));
            monthlyExpense.queryPrevMonthExpense();
        }
    }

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

        void queryThisMonthExpense() {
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

        void queryPrevMonthExpense() {
            for(int i = 1; i < NumOfPrevMonths; i++) {
                int index = i;
                long start = setPreviousMonth(true);
                long end = setPreviousMonth(false);
                queryMonthlyExpense(start, end).observe(lifeCycleOwner, expenses -> {
                    count++;
                    for(ExpenseBaseDao.ExpenseByMonth expense : expenses) {
                        switch (index) {
                            case 1 -> arrExpense[1] += expense.totalExpense;
                            case 2 -> arrExpense[2] += expense.totalExpense;
                            default -> {}
                        }
                    }

                    if(count == NumOfPrevMonths) {
                        totalBinding.recentGraphView.setGraphData(arrExpense);
                    }
                });
            }
        }

        void setMonthlyExpenseConfig() {
            long start = setThisMonth();
            long end = System.currentTimeMillis();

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

                    int gasOnly = gasTotal - washTotal - miscTotal;
                    expConfigBinding.tvExpenseGas.setText(df.format(gasOnly));
                    expConfigBinding.tvExpenseSvc.setText(df.format(svcTotal));
                    expConfigBinding.tvExpenseWash.setText(df.format(washTotal));
                    expConfigBinding.tvExpenseMisc.setText(df.format(miscTotal));

                    int[] data = {gasOnly, svcTotal, washTotal, miscTotal};
                    expConfigBinding.expenseConfigView.setExpenseConfigData(data);
                    expConfigBinding.expenseConfigView.invalidate();
                });
            });
        }
    }
}