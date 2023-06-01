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

        log.i("onCreateView");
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
        log.i("onViewCreated");
        super.onViewCreated(view, savedInstanceState);
        // Must instantiate the object here to have getViewLifecycleOwner();
        /*
        switch(expensePage) {
            case TotalExpense: monthlyExpense.queryThisMonthExpense();break;
            case ConfigExpense: monthlyExpense.setMonthlyExpenseConfig();break;
        }

         */

        // When the content fragment replaces the station fragment, the total number animation
        // does not work.
        //fragmentSharedModel.getMainAnimActive().observe(getViewLifecycleOwner(), b -> isAnimated = b);

        // ExpenseActivity sends the expense back to MainActivity and the value should be shared
        // MainContentFragment and MainExpensePagerFragment.


        fragmentSharedModel.getTotalExpense().observe(getViewLifecycleOwner(), autoId -> {
            log.i("fragmentSharedModel");
            //monthlyExpense = new RecentMonthlyExpense(getViewLifecycleOwner());

            // Calendar must be re-initialized b/c this month has been set to the previous month
            // by setPreviousMonth().
            calendar = Calendar.getInstance();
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
                log.i("config expense");
                monthlyExpense.setMonthlyExpenseConfig();
                break;
        }
    }

    // Animate the number of total expense for this month.
    private void animateTotalExpense(int targetExpense) {
        //if(isAnimated) {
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
                    log.i("animation end");
                    super.onAnimationEnd(animation);
                    monthlyExpense.queryPrevMonthExpense();
                }
            });

            animator.start();

//        } else {
//            log.i("animation inactive");
//            totalBinding.tvTotalExpense.setText(df.format(targetExpense));
//            //monthlyExpense.queryPrevMonthExpense();
//        }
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
            //totalExpense = 0;
            count = 1;
        }

        long setThisMonth() {
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);

            return calendar.getTimeInMillis();
        }

        // @paramm isStart : true - first day, false last day of the previous month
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
                int index = i;
                arrExpense[i] = 0;
                long start = setPreviousMonth(true);
                long end = setPreviousMonth(false);
                queryMonthlyExpense(start, end).observe(getViewLifecycleOwner(), expenses -> {
                    count++;
                    for(ExpenseBaseDao.ExpenseByMonth expense : expenses) {
                        switch(index) {
                            case 1: arrExpense[1] += expense.totalExpense;break; //last month
                            case 2: arrExpense[2] += expense.totalExpense;break; //two months ago
                            default: break;
                        }
                    }

                    log.i("prev count: %s", count);
                    if(count == NumOfPrevMonths) {
                        log.i("redraw the grapph");
                        totalBinding.recentGraphView.setGraphData(arrExpense);
                        count = 1;
                    }
                });
            }
        }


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