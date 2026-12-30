package com.mowtiie.keyheimer;

import android.app.Application;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.AppLockManager;
import com.mowtiie.keyheimer.util.CrashHandler;
import com.mowtiie.keyheimer.util.LockMigration;

public class KeyheimerApp extends Application implements DefaultLifecycleObserver {

    @Override
    public void onCreate() {
        super.onCreate();
        CrashHandler.install(this);
        LockMigration.run(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
        repairStoredIntervals();
    }

    private void repairStoredIntervals() {
        AppExecutors.getInstance().diskIO().execute(() -> new SecretActions(this).repairIntervals());
    }

    @Override
    public void onStop(LifecycleOwner owner) {
        AppLockManager.getInstance().markLocked();
    }
}