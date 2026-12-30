package com.mowtiie.keyheimer.data;

import android.content.Context;

import com.mowtiie.keyheimer.scheduling.NotificationHelper;
import com.mowtiie.keyheimer.scheduling.ReminderScheduler;
import com.mowtiie.keyheimer.util.Growth;
import com.mowtiie.keyheimer.util.IntervalConverter;

import java.util.List;

/**
 * Every change to a secret that also affects its alarm goes through here, so the two can't drift apart.
 * All methods touch the database: call them on {@code AppExecutors.diskIO()}.
 */
public final class SecretActions {

    private final Context context;
    private final SecretDao dao;

    public SecretActions(Context context) {
        this.context = context.getApplicationContext();
        this.dao = new SecretDao(this.context);
    }

    public boolean save(Secret secret, boolean isNew) {
        boolean saved = isNew ? dao.insert(secret) : dao.update(secret);
        if (saved) {
            syncAlarm(secret);
            if (secret.getDueAt() == null) {
                NotificationHelper.cancelReminder(context, secret.getId());
            }
        }
        return saved;
    }

    public void delete(String id) {
        dao.delete(id);
        ReminderScheduler.cancelReminder(context, id);
    }

    /**
     * Returns the secret as stored, with its history, for {@link #restore}. The list's copy may be
     * older than the last reminder or check.
     */
    public Secret deleteForUndo(String id) {
        Secret current = dao.getById(id);
        if (current != null) {
            current.setHistory(dao.getHistory(id));
        }
        delete(id);
        return current;
    }

    public boolean restore(Secret secret) {
        if (secret.isActive() && secret.getNextTriggerAt() < System.currentTimeMillis()) {
            secret.setNextTriggerAt(nextFromNow(secret));
        }
        boolean restored = dao.restore(secret);
        if (restored) {
            syncAlarm(secret);
        }
        return restored;
    }

    public void pause(String id) {
        dao.setActive(id, false);
        ReminderScheduler.cancelReminder(context, id);
    }

    public void resume(String id) {
        Secret secret = dao.getById(id);
        if (secret == null) {
            return;
        }
        // Resuming restarts the schedule, so growth starts over too.
        secret.setMultiplier(1);
        dao.activate(id, nextFromNow(secret));
        syncAlarm(dao.getById(id));
    }

    public void recordPass(String id) {
        Secret secret = dao.getById(id);
        if (secret == null) {
            return;
        }
        Long dueAt = secret.getDueAt();
        secret.setMultiplier(Growth.multiplierAfterPass(secret.isGrowInterval(), secret.getMultiplier(),
                dueAt != null, dueAt != null && dao.hasMissSince(id, dueAt)));
        dao.recordSuccess(id, nextFromNow(secret), secret.getMultiplier());
        NotificationHelper.cancelReminder(context, id);
        syncAlarm(dao.getById(id));
    }

    /** A miss takes a grown interval back to the chosen one, and never moves the next check later. */
    public void recordMiss(String id) {
        dao.recordFailure(id);
        Secret secret = dao.getById(id);
        if (secret == null || secret.getMultiplier() == 1) {
            return;
        }
        secret.setMultiplier(1);
        secret.setNextTriggerAt(Math.min(secret.getNextTriggerAt(), nextFromNow(secret)));
        dao.resetGrowth(id, secret.getNextTriggerAt());
        syncAlarm(secret);
    }

    /** Called when a secret's alarm goes off. */
    public void fire(String id) {
        Secret secret = dao.getById(id);
        if (secret == null || !secret.isActive()) {
            return;
        }
        long next = IntervalConverter.computeNextAfterFire(
                secret.getNextTriggerAt(), System.currentTimeMillis(),
                secret.getEffectiveInterval(), secret.getIntervalUnit(),
                secret.getReminderHour(), secret.getReminderMinute());
        secret.setNextTriggerAt(next);
        dao.updateNextTrigger(id, next);
        dao.markDue(id, System.currentTimeMillis());
        ReminderScheduler.scheduleReminder(context, secret);
        NotificationHelper.showReminder(context, secret);
    }

    public void importAll(List<Secret> secrets) {
        dao.insertAll(secrets);
        for (Secret secret : secrets) {
            syncAlarm(secret);
        }
    }

    public void rescheduleAll(boolean timeZoneChanged) {
        for (Secret secret : dao.getAll()) {
            if (!secret.isActive()) {
                continue;
            }
            if (timeZoneChanged) {
                long aligned = IntervalConverter.alignToReminderTime(
                        secret.getNextTriggerAt(), secret.getReminderHour(), secret.getReminderMinute());
                if (aligned != secret.getNextTriggerAt()) {
                    secret.setNextTriggerAt(aligned);
                    dao.updateNextTrigger(secret.getId(), aligned);
                }
            }
            ReminderScheduler.scheduleReminder(context, secret);
        }
    }

    public void repairIntervals() {
        for (Secret secret : dao.repairIntervals()) {
            syncAlarm(secret);
        }
    }

    private void syncAlarm(Secret secret) {
        if (secret.isActive()) {
            ReminderScheduler.scheduleReminder(context, secret);
        } else {
            ReminderScheduler.cancelReminder(context, secret.getId());
        }
    }

    private static long nextFromNow(Secret secret) {
        return IntervalConverter.computeNextTriggerAt(
                secret.getEffectiveInterval(), secret.getIntervalUnit(),
                secret.getReminderHour(), secret.getReminderMinute());
    }
}
