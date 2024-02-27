package com.silverback.carman.threads;

import com.silverback.carman.viewmodels.StationViewModel;

public class TodayIsHolidayTask extends ThreadTask implements TodayIsHolidayRunnable.HolidayCallback {

    protected static final int HOLIDAY_TASK_SUCCESS = 1;
    protected static final int HOLIDAY_TASK_FAIL = -1;

    private final Runnable todayIsHolidayRunnable;
    private final StationViewModel model;

    public TodayIsHolidayTask(StationViewModel model) {
        todayIsHolidayRunnable = new TodayIsHolidayRunnable(this);
        this.model = model;
    }

    public Runnable getTodayIsHolidayRunnable() {
        return todayIsHolidayRunnable;
    }

    @Override
    public void setHolidayTaskThread(Thread thread) {
        super.setCurrentThread(thread);
    }

    @Override
    public void notifyTodayIsHoliday(String holiday) {
        model.notifyHoliday().postValue(holiday);
    }

    @Override
    public void handleTaskState(int state) {
        int outstate = 0;
        switch(state) {
            case HOLIDAY_TASK_SUCCESS -> outstate = sThreadManager.TASK_COMPLETE;
            case HOLIDAY_TASK_FAIL -> outstate = sThreadManager.TASK_FAIL;
        }
        sThreadManager.handleState(this, outstate);
    }
}
