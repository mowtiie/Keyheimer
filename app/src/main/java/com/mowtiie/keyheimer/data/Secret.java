package com.mowtiie.keyheimer.data;

import com.mowtiie.keyheimer.util.Growth;

import java.util.ArrayList;
import java.util.List;

public class Secret {

    public enum IntervalUnit {
        DAY,
        WEEK,
        MONTH
    }

    private String id;
    private String name;
    private byte[] salt;
    private String hash;
    private int iterations;
    private String hint;
    private int intervalValue;
    private IntervalUnit intervalUnit;
    private long nextTriggerAt;
    private Long lastVerifiedAt;
    private int successCount;
    private int failCount;
    private boolean active;
    private long createdAt;
    private long updatedAt;
    private int reminderHour;
    private int reminderMinute;
    private boolean growInterval;
    private int multiplier = 1;
    private Long dueAt;
    // Only filled where the history travels with the secret: backups, and undoing a delete.
    private List<Check> history = new ArrayList<>();

    public Secret() {
    }

    /** So a screen can edit a secret without changing the loaded one until the save succeeds. */
    public Secret copy() {
        Secret copy = new Secret(id, name, salt, hash, iterations, hint, intervalValue, intervalUnit,
                nextTriggerAt, lastVerifiedAt, successCount, failCount, active,
                createdAt, updatedAt, reminderHour, reminderMinute);
        copy.growInterval = growInterval;
        copy.multiplier = multiplier;
        copy.dueAt = dueAt;
        copy.history = new ArrayList<>(history);
        return copy;
    }

    public boolean isGrowInterval() {
        return growInterval;
    }

    public void setGrowInterval(boolean growInterval) {
        this.growInterval = growInterval;
    }

    public int getMultiplier() {
        return multiplier;
    }

    public void setMultiplier(int multiplier) {
        this.multiplier = multiplier;
    }

    /** When the unanswered reminder fired, or null if nothing is waiting. */
    public Long getDueAt() {
        return dueAt;
    }

    public void setDueAt(Long dueAt) {
        this.dueAt = dueAt;
    }

    /** The interval reminders are actually spaced by: the chosen one, grown if growth is on. */
    public int getEffectiveInterval() {
        return Growth.effectiveInterval(intervalValue, intervalUnit, growInterval ? multiplier : 1);
    }

    /** A reminder went off and hasn't been answered with a passed check. */
    public boolean isDue() {
        return active && dueAt != null;
    }

    /** Oldest first. */
    public List<Check> getHistory() {
        return history;
    }

    public void setHistory(List<Check> history) {
        this.history = history;
    }

    public Secret(String id, String name, byte[] salt, String hash, int iterations,
                  String hint, int intervalValue, IntervalUnit intervalUnit,
                  long nextTriggerAt, Long lastVerifiedAt,
                  int successCount, int failCount, boolean active,
                  long createdAt, long updatedAt, int reminderHour, int reminderMinute) {
        this.id = id;
        this.name = name;
        this.salt = salt;
        this.hash = hash;
        this.iterations = iterations;
        this.hint = hint;
        this.intervalValue = intervalValue;
        this.intervalUnit = intervalUnit;
        this.nextTriggerAt = nextTriggerAt;
        this.lastVerifiedAt = lastVerifiedAt;
        this.successCount = successCount;
        this.failCount = failCount;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.reminderHour = reminderHour;
        this.reminderMinute = reminderMinute;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public byte[] getSalt() {
        return salt;
    }

    public void setSalt(byte[] salt) {
        this.salt = salt;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public int getIterations() {
        return iterations;
    }

    public void setIterations(int iterations) {
        this.iterations = iterations;
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint;
    }

    public int getIntervalValue() {
        return intervalValue;
    }

    public void setIntervalValue(int intervalValue) {
        this.intervalValue = intervalValue;
    }

    public IntervalUnit getIntervalUnit() {
        return intervalUnit;
    }

    public void setIntervalUnit(IntervalUnit intervalUnit) {
        this.intervalUnit = intervalUnit;
    }

    public long getNextTriggerAt() {
        return nextTriggerAt;
    }

    public void setNextTriggerAt(long nextTriggerAt) {
        this.nextTriggerAt = nextTriggerAt;
    }

    public Long getLastVerifiedAt() {
        return lastVerifiedAt;
    }

    public void setLastVerifiedAt(Long lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getReminderHour() {
        return reminderHour;
    }

    public void setReminderHour(int reminderHour) {
        this.reminderHour = reminderHour;
    }

    public int getReminderMinute() {
        return reminderMinute;
    }

    public void setReminderMinute(int reminderMinute) {
        this.reminderMinute = reminderMinute;
    }
}