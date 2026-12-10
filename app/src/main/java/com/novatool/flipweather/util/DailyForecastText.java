package com.novatool.flipweather.util;

import com.novatool.flipweather.model.DayForecast;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure text and time maths for the opt-in "Daily forecast" notification. No Android classes,
 * so it is unit tested.
 */
public final class DailyForecastText {
    private DailyForecastText() {}

    /** 7:00 AM. */
    public static final int DEFAULT_MINUTE = 7 * 60;
    /** Times offered in Menu: every 30 minutes from 5:00 AM to 11:00 PM. */
    public static final int FIRST_MINUTE = 5 * 60;
    public static final int LAST_MINUTE = 23 * 60;
    public static final int STEP_MINUTES = 30;

    /** Any saved value outside 0..1439 becomes the default. */
    public static int normalizeMinute(int minuteOfDay) {
        return minuteOfDay < 0 || minuteOfDay >= 24 * 60 ? DEFAULT_MINUTE : minuteOfDay;
    }

    /** "7:00 AM", "12:30 PM", "12:00 AM". */
    public static String timeLabel(int minuteOfDay) {
        int m = normalizeMinute(minuteOfDay);
        int h = m / 60;
        int mm = m % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format(Locale.US, "%d:%02d %s", h12, mm, h < 12 ? "AM" : "PM");
    }

    /** The next time after {@code nowMs} that the clock in {@code tz} reads {@code minuteOfDay}. */
    public static long nextTriggerMs(long nowMs, int minuteOfDay, TimeZone tz) {
        int m = normalizeMinute(minuteOfDay);
        Calendar c = Calendar.getInstance(tz, Locale.US);
        c.setTimeInMillis(nowMs);
        c.set(Calendar.HOUR_OF_DAY, m / 60);
        c.set(Calendar.MINUTE, m % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= nowMs) c.add(Calendar.DAY_OF_YEAR, 1);
        return c.getTimeInMillis();
    }

    /** Index of the day dated {@code todayIso} ("yyyy-MM-dd"), else the first day, else -1. */
    public static int pickToday(List<DayForecast> days, String todayIso) {
        if (days == null || days.isEmpty()) return -1;
        if (todayIso != null) {
            for (int i = 0; i < days.size(); i++) {
                if (todayIso.equals(days.get(i).date)) return i;
            }
        }
        return 0;
    }

    /** Short condition in lower case: "Snow Likely" gives "snow likely"; cut at "then" / "and". */
    public static String shortCondition(String summary) {
        if (summary == null) return "";
        String s = summary.trim();
        String low = s.toLowerCase(Locale.US);
        int cut = low.length();
        for (String sep : new String[] {" then ", " and ", " / ", ", "}) {
            int i = low.indexOf(sep);
            if (i > 0 && i < cut) cut = i;
        }
        low = low.substring(0, cut).trim();
        if (low.length() > 28) low = low.substring(0, 28).trim();
        return low;
    }

    /** "Today: 34°/21°, snow likely, 70%" (units follow {@code celsius}); " · saved forecast" when old. */
    public static String collapsed(DayForecast d, boolean celsius, boolean saved) {
        StringBuilder sb = new StringBuilder("Today: ");
        Long hi = StatusTempText.whole(d.highF, celsius);
        Long lo = StatusTempText.whole(d.lowF, celsius);
        sb.append(hi == null ? "--" : hi.toString()).append("°/")
                .append(lo == null ? "--" : lo.toString()).append("°");
        String cond = shortCondition(d.summary);
        if (cond.length() > 0) sb.append(", ").append(cond);
        if (d.precipChance >= 0) sb.append(", ").append(d.precipChance).append("%");
        if (saved) sb.append(" · saved forecast");
        return sb.toString();
    }

    /** Expanded text: the collapsed line, then one line per active alert (nothing when none). */
    public static String expanded(String collapsed, List<String> alertLines) {
        StringBuilder sb = new StringBuilder(collapsed);
        if (alertLines != null && !alertLines.isEmpty()) {
            sb.append("\n\nActive alerts:");
            for (String a : alertLines) sb.append("\n• ").append(a);
        }
        return sb.toString();
    }
}
