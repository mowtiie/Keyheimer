package com.mowtiie.keyheimer.ui;

import android.content.Context;
import android.text.format.DateFormat;
import android.text.format.DateUtils;

import com.mowtiie.keyheimer.R;

public final class DateText {

    private DateText() {
    }

    public static String nextCheck(Context context, long millis) {
        String date = DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_WEEKDAY
                | DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_ALL);
        String time = DateFormat.getTimeFormat(context).format(millis);
        return context.getString(R.string.next_check, date, time);
    }
}
