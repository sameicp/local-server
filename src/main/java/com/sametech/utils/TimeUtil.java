package com.sametech.utils;

import com.sametech.models.TimeOfDay;

import java.time.LocalDateTime;
import java.time.LocalTime;

public class TimeUtil {
    public static TimeOfDay getTimeOfDay(LocalDateTime now) {
        LocalTime nowTime = now.toLocalTime();

        if (nowTime.isAfter(LocalTime.of(4, 59)) &&
                nowTime.isBefore(LocalTime.of(12, 0))) {
            return TimeOfDay.MORNING;
        }
        if (nowTime.isAfter(LocalTime.of(11, 59)) &&
                nowTime.isBefore(LocalTime.of(17, 0))) {
            return TimeOfDay.AFTERNOON;
        }
        if (nowTime.isAfter(LocalTime.of(16, 59)) &&
                nowTime.isBefore(LocalTime.of(21, 0))) {
            return TimeOfDay.EVENING;
        }
        return TimeOfDay.NIGHT;
    }
}
