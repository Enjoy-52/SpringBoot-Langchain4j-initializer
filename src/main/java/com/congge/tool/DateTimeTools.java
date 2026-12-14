package com.congge.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.i18n.LocaleContextHolder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Spring AI 工具：获取当前时间 / 设置闹钟。
 */
public class DateTimeTools {

    @Tool(description = "获取用户时区下的当前日期和时间")
    public String getCurrentDateTime() {
        return LocalDateTime.now()
                .atZone(LocaleContextHolder.getTimeZone().toZoneId())
                .toString();
    }

    @Tool(description = "为用户设置闹钟，时间需为 ISO-8601 格式")
    public void setAlarm(@ToolParam(description = "ISO-8601 格式的时间，例如 2026-09-18T10:30:00") String time) {
        LocalDateTime alarmTime = LocalDateTime.parse(time, DateTimeFormatter.ISO_DATE_TIME);
        System.out.println("Alarm set for " + alarmTime);
    }
}
