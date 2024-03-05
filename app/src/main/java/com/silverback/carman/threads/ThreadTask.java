package com.silverback.carman.threads;

public class ThreadTask {

    protected ThreadManager sThreadManager;
    private Thread mCurrentThread;

    public ThreadTask(){
        sThreadManager = ThreadManager.getInstance();
    }

    public Thread getCurrentThread() {
        return mCurrentThread;
    }

    protected void setCurrentThread(Thread thread) {
        mCurrentThread = thread;
    }

    public void handleTaskState(ThreadTask task, int state) {
        sThreadManager.handleState(task, state);
    }
}