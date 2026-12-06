---
name: "xianyum-datetime"
description: "Enforces java.time LocalDateTime instead of java.util.Date and centralizes all time formatting/parsing/calculation in DateUtils. Invoke when writing or reviewing Java code that handles dates or times."
---

# 时间类型规范（XianYumApi）

本项目已全量迁移到 `java.time`。任何新增或修改的 Java 代码都必须遵守以下规则。

## 强制规则

### 1. 禁止使用 java.util.Date

- 实体、DTO、VO、请求/响应对象的时间字段一律使用 `java.time.LocalDateTime`。
- 仅日期语义（如 `driveDate`）使用 `java.time.LocalDate`。
- 禁止 `new Date()`、`Date.from(...)`、`java.sql.Timestamp`。
- 禁止 `org.joda.time.*`（项目已移除 Joda-Time 依赖）。

### 2. 时间操作统一走 DateUtils

所有格式化、解析、加减、比较、月初月末等操作，统一调用
`cn.xianyum.common.utils.DateUtils`，禁止在业务代码中直接使用
`SimpleDateFormat`、`DateTimeFormatter`、`DateTimeFormat`、Hutool `DateUtil.parse/format`。

`DateUtils` 主要 API：

| 用途 | 方法 |
|---|---|
| 格式化 | `format(LocalDateTime)`、`format(LocalDateTime, pattern)`、`format(LocalDate, pattern)` |
| 解析 | `parseDateTime(String)`、`parseDateTime(String, pattern)`、`parseDate(String)`、`parseFlexible(String)` |
| 通用解析（推荐用于外部入参） | `parseFlexible(String)`，兼容 `yyyy-MM-dd HH:mm:ss`、ISO、带时区偏移、秒/毫秒时间戳 |
| 时间加减 | `addDateSeconds/Minutes/Hours/Days/Weeks/Months/Years(LocalDateTime, int)` |
| 时间差 | `getDatePoor(LocalDateTime, LocalDateTime)`、`getDatePoor(Long)` |
| 区间判断 | `checkNowBetweenTime(LocalDateTime, LocalDateTime)` |
| 月初/月末/去年 | `getMonthStartTime()`、`getMonthEndTime()`、`getLastMonthStartTime()`、`getLastMonthEndTime()`、`getLastYearStartTime()`、`getLastYearEndTime()` |
| 其他 | `getLast24Hours()`、`isWeek()`、`getServerStartDate()`、`utcSecondToCnLdt(Long)`、`formatExpire(LocalDateTime)` |

需要毫秒时间戳时使用 `LocalDateTimeUtil.toEpochMilli(time)`，不要调用 `getTime()`。

## 允许的例外（仅限边界层）

以下场景可以出现 `java.util.Date`，但必须在边界处立即转换为 `LocalDateTime`，不得传入业务层：

- Quartz `CronExpression.getNextValidTimeAfter(Date)`：只在 `CronUtils` 内部使用。
- 第三方 SDK 签名强制要求 `Date`：在调用处用 `DateUtil.date(localDateTime)` 或 `LocalDateTimeUtil.of(date)` 做一次转换。
- Mapper XML 中 `DATE_FORMAT(...)` 的结果：保持 `String` / `Map`，不要声明为时间类型。

## 写法对照

| 禁止 | 正确写法 |
|---|---|
| `new Date()` | `LocalDateTime.now()` |
| `date.getTime()` | `LocalDateTimeUtil.toEpochMilli(date)` |
| `a.before(b)` / `a.after(b)` | `a.isBefore(b)` / `a.isAfter(b)` |
| `new SimpleDateFormat("yyyy-MM-dd").format(date)` | `DateUtils.format(time, DateUtils.DATE_PATTERN)` |
| `DateTimeUtil.parse(str)` | `DateUtils.parseDateTime(str)` 或 `DateUtils.parseFlexible(str)` |
| `DateTime.now().minusDays(1)` | `LocalDateTime.now().minusDays(1)` |
| `LocalDateTimeUtil.parse(str)`（默认只认 ISO） | `DateUtils.parseFlexible(str)` 或 `DateUtils.parseDateTime(str, pattern)` |
| `Duration` 手算毫秒差 | `Duration.between(start, end).toMillis()` 或 `DateUtils.getDatePoor(...)` |

## 落地注意事项

1. **MyBatis-Plus**：`LocalDateTime` 有内置 TypeHandler，不需要自定义；自动填充使用 `LocalDateTime.now()`。
2. **Redis 缓存**：缓存对象的时间字段变更后，旧缓存可能无法反序列化，必须清理对应 key。
3. **序列化配置**：不要给单个字段加 `@JsonFormat`，保持全局配置统一。
4. **数据库列**：不改 `DATETIME/DATE` 列类型；纯日期字段映射 `LocalDate` 即可。
5. **外部时间**：带时区偏移的字符串（如 Grafana 的 `Z` 时间）使用 `OffsetDateTime` 接收，再转换为 `Asia/Shanghai` 的 `LocalDateTime`。

## 提交前自检

使用 IDE 全局搜索（或 Grep 工具）以下模式，结果应只包含“允许的例外”：

| 搜索内容 | 正则 |
|---|---|
| 是否还有 Date 类型 | `java\.util\.Date\|new Date\(` |
| 是否还在用 SimpleDateFormat / Joda | `SimpleDateFormat\|org\.joda` |
| 是否绕过 DateUtils 直接解析/格式化 | `DateUtil\.(parse\|format)\(\|DateTimeFormatter\.ofPattern` |
| 是否还在调 getTime | `\.getTime\(\)` |

发现违规时：改为 `LocalDateTime` / `LocalDate`，并把时间操作收敛到 `DateUtils`。
