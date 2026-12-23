package cn.xianyum.common.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;

import java.lang.management.ManagementFactory;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 时间工具类
 * 统一使用 java.time 与 Hutool LocalDateTimeUtil，禁止在业务代码中直接使用 SimpleDateFormat
 *
 * @author zhangwei
 * @date 2019-01-31
 */
public class DateUtils {
    /** 时间格式(yyyyMMddHH)，DatePattern 未提供该格式 */
    public static final String YYYY_MM_DD_HH_STR = "yyyyMMddHH";
    /** 时间格式(yyyy-MM-dd HH)，DatePattern 未提供该格式 */
    public static final String YYYY_MM_DD_HH = "yyyy-MM-dd HH";

    /** 每秒毫秒数 */
    private static final long MILLIS_PER_SECOND = 1000L;
    /** 每分钟秒数 */
    private static final long SECONDS_PER_MINUTE = 60L;
    /** 每小时秒数 */
    private static final long SECONDS_PER_HOUR = 3600L;
    /** 每天秒数 */
    private static final long SECONDS_PER_DAY = 86400L;
    /** 北京时间时区 */
    private static final ZoneId ZONE_ID_CN = ZoneId.of("Asia/Shanghai");
    /** 毫秒时间戳正则（13位） */
    private static final String TIMESTAMP_MILLIS_REGEX = "\\d{13}";
    /** 秒时间戳正则（10位） */
    private static final String TIMESTAMP_SECONDS_REGEX = "\\d{10}";

    /**
     * 日期格式化 日期格式为：yyyy-MM-dd HH:mm:ss
     *
     * @param date 日期
     * @return 返回yyyy-MM-dd HH:mm:ss格式日期
     */
    public static String format(LocalDateTime date) {
        return format(date, DatePattern.NORM_DATETIME_PATTERN);
    }

    /**
     * 日期格式化
     *
     * @param date    日期
     * @param pattern 格式，如：DatePattern.NORM_DATETIME_PATTERN
     * @return 返回指定格式日期
     */
    public static String format(LocalDateTime date, String pattern) {
        if (Objects.isNull(date)) {
            return null;
        }
        return LocalDateTimeUtil.format(date, pattern);
    }

    /**
     * 日期格式化（仅日期）
     *
     * @param date    日期
     * @param pattern 格式
     * @return 返回指定格式日期字符串
     */
    public static String format(LocalDate date, String pattern) {
        if (Objects.isNull(date)) {
            return null;
        }
        return LocalDateTimeUtil.format(date, pattern);
    }

    /**
     * 字符串转换成日期时间
     *
     * @param strDate 日期字符串
     * @param pattern 日期的格式，如：DatePattern.NORM_DATETIME_PATTERN
     * @return 解析后的日期时间，入参为空时返回 null
     */
    public static LocalDateTime parseDateTime(String strDate, String pattern) {
        if (StrUtil.isBlank(strDate)) {
            return null;
        }
        return LocalDateTimeUtil.parse(strDate.trim(), pattern);
    }

    /**
     * 字符串转换成日期时间，默认 yyyy-MM-dd HH:mm:ss
     *
     * @param strDate 日期字符串
     * @return 解析后的日期时间
     */
    public static LocalDateTime parseDateTime(String strDate) {
        return parseDateTime(strDate, DatePattern.NORM_DATETIME_PATTERN);
    }

    /**
     * 字符串转换成日期
     *
     * @param strDate 日期字符串
     * @return 解析后的日期
     */
    public static LocalDate parseDate(String strDate) {
        return parseDate(strDate, DatePattern.NORM_DATE_PATTERN);
    }

    /**
     * 字符串转换成日期
     *
     * @param strDate 日期字符串
     * @param pattern 日期格式
     * @return 解析后的日期
     */
    public static LocalDate parseDate(String strDate, String pattern) {
        if (StrUtil.isBlank(strDate)) {
            return null;
        }
        return LocalDateTimeUtil.parseDate(strDate.trim(), pattern);
    }

    /**
     * 通用时间解析：兼容 yyyy-MM-dd HH:mm:ss、ISO-8601（含时区偏移）、毫秒/秒时间戳
     *
     * @param strDate 日期字符串
     * @return 解析后的日期时间，无法解析时抛出 IllegalArgumentException
     */
    public static LocalDateTime parseFlexible(String strDate) {
        if (StrUtil.isBlank(strDate)) {
            return null;
        }
        String value = strDate.trim();
        if (value.matches(TIMESTAMP_MILLIS_REGEX)) {
            return LocalDateTimeUtil.of(Long.parseLong(value));
        }
        if (value.matches(TIMESTAMP_SECONDS_REGEX)) {
            return LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong(value)), ZONE_ID_CN);
        }
        try {
            return OffsetDateTime.parse(value).atZoneSameInstant(ZONE_ID_CN).toLocalDateTime();
        } catch (Exception ignored) {
            // 继续尝试其他格式
        }
        try {
            return LocalDateTimeUtil.parse(value);
        } catch (Exception ignored) {
            // 继续尝试其他格式
        }
        try {
            return DateUtil.parse(value).toLocalDateTime();
        } catch (Exception ignored) {
            // 继续尝试其他格式
        }
        throw new IllegalArgumentException("无法解析时间字符串：" + strDate);
    }

    /**
     * 根据周数，获取开始日期、结束日期
     *
     * @param week 周期  0本周，-1上周，-2上上周，1下周，2下下周
     * @return 返回date[0]开始日期、date[1]结束日期
     */
    public static LocalDate[] getWeekStartAndEnd(int week) {
        LocalDate monday = LocalDate.now().plusWeeks(week).with(DayOfWeek.MONDAY);
        return new LocalDate[]{monday, monday.plusDays(6)};
    }

    /**
     * 对日期的【秒】进行加/减
     *
     * @param date    日期
     * @param seconds 秒数，负数为减
     * @return 加/减几秒后的日期
     */
    public static LocalDateTime addDateSeconds(LocalDateTime date, int seconds) {
        return LocalDateTimeUtil.offset(date, seconds, ChronoUnit.SECONDS);
    }

    /**
     * 对日期的【分钟】进行加/减
     *
     * @param date    日期
     * @param minutes 分钟数，负数为减
     * @return 加/减几分钟后的日期
     */
    public static LocalDateTime addDateMinutes(LocalDateTime date, int minutes) {
        return LocalDateTimeUtil.offset(date, minutes, ChronoUnit.MINUTES);
    }

    /**
     * 对日期的【小时】进行加/减
     *
     * @param date  日期
     * @param hours 小时数，负数为减
     * @return 加/减几小时后的日期
     */
    public static LocalDateTime addDateHours(LocalDateTime date, int hours) {
        return LocalDateTimeUtil.offset(date, hours, ChronoUnit.HOURS);
    }

    /**
     * 对日期的【天】进行加/减
     *
     * @param date 日期
     * @param days 天数，负数为减
     * @return 加/减几天后的日期
     */
    public static LocalDateTime addDateDays(LocalDateTime date, int days) {
        return LocalDateTimeUtil.offset(date, days, ChronoUnit.DAYS);
    }

    /**
     * 对日期的【周】进行加/减
     *
     * @param date  日期
     * @param weeks 周数，负数为减
     * @return 加/减几周后的日期
     */
    public static LocalDateTime addDateWeeks(LocalDateTime date, int weeks) {
        return LocalDateTimeUtil.offset(date, weeks, ChronoUnit.WEEKS);
    }

    /**
     * 对日期的【月】进行加/减
     *
     * @param date   日期
     * @param months 月数，负数为减
     * @return 加/减几月后的日期
     */
    public static LocalDateTime addDateMonths(LocalDateTime date, int months) {
        return LocalDateTimeUtil.offset(date, months, ChronoUnit.MONTHS);
    }

    /**
     * 对日期的【年】进行加/减
     *
     * @param date  日期
     * @param years 年数，负数为减
     * @return 加/减几年后的日期
     */
    public static LocalDateTime addDateYears(LocalDateTime date, int years) {
        return LocalDateTimeUtil.offset(date, years, ChronoUnit.YEARS);
    }

    /**
     * 获取服务器启动时间
     *
     * @return 服务器启动时间
     */
    public static LocalDateTime getServerStartDate() {
        long time = ManagementFactory.getRuntimeMXBean().getStartTime();
        return LocalDateTimeUtil.of(time);
    }

    /**
     * 计算两个时间差
     *
     * @param endDate 结束时间
     * @param nowDate 当前时间
     * @return 相差的天、小时、分钟描述，入参为空时返回 null
     */
    public static String getDatePoor(LocalDateTime endDate, LocalDateTime nowDate) {
        if (Objects.isNull(endDate) || Objects.isNull(nowDate)) {
            return null;
        }
        long millisPerDay = MILLIS_PER_SECOND * SECONDS_PER_DAY;
        long millisPerHour = MILLIS_PER_SECOND * SECONDS_PER_HOUR;
        long millisPerMinute = MILLIS_PER_SECOND * SECONDS_PER_MINUTE;
        // 获得两个时间的毫秒时间差异
        long diff = LocalDateTimeUtil.toEpochMilli(endDate) - LocalDateTimeUtil.toEpochMilli(nowDate);
        // 计算差多少天
        long day = diff / millisPerDay;
        // 计算差多少小时
        long hour = diff % millisPerDay / millisPerHour;
        // 计算差多少分钟
        long min = diff % millisPerDay % millisPerHour / millisPerMinute;
        return day + "天" + hour + "小时" + min + "分钟";
    }

    /**
     * 将秒数转为 天小时分秒 格式的字符串
     * 规则：
     * - 超过24小时（86400秒）时，显示 天+小时+分+秒
     * - 不足24小时但超过1小时，显示 小时+分+秒
     * - 不足1小时但超过1分钟，显示 分+秒
     * - 不足1分钟，仅显示 秒
     * @param second 待转换的秒数（可为null）
     * @return 格式化后的时间字符串，null入参返回null
     */
    public static String getDatePoor(Long second) {
        // 处理null入参
        if (Objects.isNull(second)) {
            return null;
        }
        // 处理负数秒数（容错，转为0）
        long totalSeconds = second < 0 ? 0L : second;

        // 1天 = 24小时 = 86400秒；1小时 = 3600秒；1分钟 = 60秒
        long days = totalSeconds / SECONDS_PER_DAY;
        long remainingSecondsAfterDays = totalSeconds % SECONDS_PER_DAY; // 扣除天数后剩余的秒数

        long hours = remainingSecondsAfterDays / SECONDS_PER_HOUR;
        long remainingSecondsAfterHours = remainingSecondsAfterDays % SECONDS_PER_HOUR; // 扣除小时后剩余的秒数

        long minutes = remainingSecondsAfterHours / SECONDS_PER_MINUTE;
        long remainingSeconds = remainingSecondsAfterHours % SECONDS_PER_MINUTE;

        // 拼接结果字符串（按需显示对应单位，避免多余的0单位）
        StringBuilder result = new StringBuilder();
        if (days > 0) {
            result.append(days).append("天");
        }
        if (hours > 0 || (days > 0 && hours == 0)) { // 有天数时，小时即使为0也显示（可选：去掉&&条件则不显示0小时）
            result.append(hours).append("小时");
        }
        if (minutes > 0 || (hours > 0 && minutes == 0)) { // 有小时时，分钟即使为0也显示（可选：去掉&&条件则不显示0分钟）
            result.append(minutes).append("分");
        }
        // 始终显示秒数（即使为0）
        result.append(remainingSeconds).append("秒");

        return result.toString();
    }

    /**
     * 获取过去的时间字符串
     *
     * @param date    日期
     * @param pattern 格式
     * @param day     过去天数
     */
    public static List<String> minusDate(LocalDateTime date, String pattern, int day) {
        List<String> dateStrs = new ArrayList<>();
        for (int i = 1; i <= day; i++) {
            dateStrs.add(format(date.minusDays(i), pattern));
        }
        return dateStrs;
    }

    /**
     * 判断当前时间是否在两个时间之内（以HH:mm:ss为准）
     *
     * @param limitSendStartTime 开始时间
     * @param limitSendEndTime   结束时间
     * @return 当前时间是否在区间内
     */
    public static boolean checkNowBetweenTime(LocalDateTime limitSendStartTime, LocalDateTime limitSendEndTime) {
        if (Objects.isNull(limitSendStartTime) || Objects.isNull(limitSendEndTime)) {
            return false;
        }
        LocalTime nowTime = LocalTime.now();
        return nowTime.isAfter(limitSendStartTime.toLocalTime()) && nowTime.isBefore(limitSendEndTime.toLocalTime());
    }

    /**
     * 判断是否周末
     *
     * @return 是否周末
     */
    public static boolean isWeek() {
        DayOfWeek dayOfWeek = LocalDate.now().getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    /**
     * 获取本月的开始时间（第一天的 00:00:00）
     *
     * @return 本月开始时间
     */
    public static LocalDateTime getMonthStartTime() {
        return LocalDateTimeUtil.beginOfDay(LocalDateTime.now().withDayOfMonth(1));
    }

    /**
     * 获取本月的结束时间（最后一天的 23:59:59）
     *
     * @return 本月结束时间
     */
    public static LocalDateTime getMonthEndTime() {
        LocalDateTime now = LocalDateTime.now();
        return LocalDateTimeUtil.endOfDay(now.withDayOfMonth(now.toLocalDate().lengthOfMonth()));
    }

    /**
     * 获取上个月的开始时间：上个月1号 00:00:00
     *
     * @return 上个月开始时间
     */
    public static LocalDateTime getLastMonthStartTime() {
        LocalDateTime lastMonth = LocalDateTime.now().minusMonths(1);
        return LocalDateTimeUtil.beginOfDay(lastMonth.withDayOfMonth(1));
    }

    /**
     * 获取上个月的结束时间：上个月最后1天 23:59:59
     *
     * @return 上个月结束时间
     */
    public static LocalDateTime getLastMonthEndTime() {
        LocalDateTime lastMonth = LocalDateTime.now().minusMonths(1);
        return LocalDateTimeUtil.endOfDay(lastMonth.withDayOfMonth(lastMonth.toLocalDate().lengthOfMonth()));
    }

    /**
     * 获取近一年的开始日期（当前日期往前推12个月的日期，时间为00:00:00）
     *
     * @return 近一年开始时间
     */
    public static LocalDateTime getLastYearStartTime() {
        return LocalDateTimeUtil.beginOfDay(LocalDateTime.now().minusYears(1));
    }

    /**
     * 获取近一年的结束日期（当前日期，时间为23:59:59）
     *
     * @return 近一年结束时间
     */
    public static LocalDateTime getLastYearEndTime() {
        return LocalDateTimeUtil.endOfDay(LocalDateTime.now());
    }

    /**
     * 获取近24小时的时间列表（格式：yyyy-MM-dd HH）
     *
     * @return 按时间升序排列的列表（23小时前 → 当前小时）
     */
    public static List<String> getLast24Hours() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        List<String> timeList = new ArrayList<>();
        for (int hourDelta = 23; hourDelta >= 0; hourDelta--) {
            timeList.add(format(now.minusHours(hourDelta), YYYY_MM_DD_HH));
        }
        return timeList;
    }

    /**
     * utc秒 → 北京时间 LocalDateTime
     *
     * @param utcSecond UTC秒级时间戳
     * @return 北京时间日期时间
     */
    public static LocalDateTime utcSecondToCnLdt(Long utcSecond) {
        if (Objects.isNull(utcSecond)) {
            return null;
        }
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(utcSecond), ZONE_ID_CN);
    }

    /**
     * 将过期时间点格式化为可读的剩余时长字符串（从当前时间算起）
     * 例如：5分30秒 / 2小时15分 / 3天4小时
     *
     * @param expireTime 过期时间点（null 表示永不过期）
     * @return 可读的剩余时长字符串
     */
    public static String formatExpire(LocalDateTime expireTime) {
        if (Objects.isNull(expireTime)) {
            return "永久";
        }
        long diffMs = LocalDateTimeUtil.toEpochMilli(expireTime) - System.currentTimeMillis();
        if (diffMs <= 0) {
            return "已过期";
        }
        long seconds = diffMs / MILLIS_PER_SECOND;
        long days = seconds / SECONDS_PER_DAY;
        long hours = (seconds % SECONDS_PER_DAY) / SECONDS_PER_HOUR;
        long minutes = (seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
        long secs = seconds % SECONDS_PER_MINUTE;

        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("天");
        }
        if (hours > 0) {
            sb.append(hours).append("小时");
        }
        if (minutes > 0) {
            sb.append(minutes).append("分");
        }
        if (secs > 0 && days == 0 && hours == 0) {
            sb.append(secs).append("秒");
        }
        return sb.length() == 0 ? "已过期" : sb.toString();
    }

    /**
     * 获取当前毫秒级时间戳
     *
     * @return 当前毫秒时间戳
     */
    public static long currentTimeMillis() {
        return System.currentTimeMillis();
    }

    /**
     * 获取当前秒级时间戳
     *
     * @return 当前秒时间戳
     */
    public static long currentEpochSecond() {
        return currentTimeMillis() / MILLIS_PER_SECOND;
    }
}
