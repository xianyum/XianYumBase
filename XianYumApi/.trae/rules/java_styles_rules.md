# XianYumApi Java 后端开发规范（项目级 Rules）

> 适用范围：XianYumApi 多模块工程（`xianyum-common`、`xianyum-framework`、`xianyum-system`、`xianyum-extension`、`xianyum-message`、`xianyum-proxy`、`xianyum-sheduler`、`xianyum-mqtt`、`xianyum-starter`）的 Java 代码编写、修改与审查。
> 技术基线：Spring Boot 3.5.16、Java 21、Maven 多模块、包名 `cn.xianyum.*`、MyBatis-Plus 3.5.19、Hutool 5.8.48、Sa-Token、Redisson。
> 本地构建环境：JDK 21 位于 `C:\xianyum\software\jdk-21.0.2`；Maven 位于 `C:\xianyum\software\apache-maven-3.9.11`（settings：`C:\xianyum\software\apache-maven-3.9.11\conf\settings.xml`，本地仓库 `C:\xianyum\software\apache-maven-3.9.11\myRepo`，离线模式）。编译验证时若环境变量未配置，先设置 `JAVA_HOME=C:\xianyum\software\jdk-21.0.2` 或使用 Maven 完整路径执行。
> 本文件是编码规范的唯一权威标准；与其他记忆/文档冲突时以本文件为准。

## 1. 禁止魔法值与状态枚举规范
- 业务代码中禁止出现未定义含义的字面量（字符串、数字、状态码、Key 前缀、URL 前缀、正则、默认优先级等，0、-1 等通用边界值除外）。有业务含义、多处复用或可配置的值必须提取为常量（`private static final` 或模块 `constant` 包下的常量类，如 `Constants`、`MsgConstants`），命名使用全大写下划线格式；禁止在业务类内定义仅被自身使用的静态常量。
- 配置白名单、开关、多值配置项禁止硬编码为魔法值，必须通过 `SystemConstantUtils.getValueByKey` 从系统常量表读取，未配置时提供合理默认值兜底。
- **数字/编码状态字段必须枚举化**：用 1 代表 xxx、2 代表 xx 等离散编码表达业务含义的字段，必须用枚举表达和判断，禁止散落 `== 1`、`if (type == 3)` 等裸数字判断。
- **枚举复用优先、先查后建**：
  - 公共通用含义（是非、作用域、删除标识等），先查并复用 `cn.xianyum.common.enums` 已有枚举（如 `YesOrNoEnum`，注意本项目 YES=0、NO=1），禁止为每个业务各建重复的 `XxxYesOrNoEnum`。
  - 业务专属含义（消息状态、渠道类型等），在对应模块 `enums` 包下新建语义清晰的枚举类（含 `code`、`desc`/`description`、`getCode()`，必要时 `getByCode()`），不要把不同含义硬塞进公共枚举。
  - 枚举的 code 解析、非空校验、合法性校验逻辑必须收敛到枚举自身，禁止在业务服务层编写枚举遍历、校验逻辑。
- Redis key 统一收敛到 `RedisKeyEnum`，get 与 evict 操作共用统一 buildKey 入口，禁止在业务代码中直接拼接 key。

## 2. 遵循阿里巴巴 Java 开发规范
- 命名：类名 UpperCamelCase；方法名、变量名 lowerCamelCase；常量 UPPER_SNAKE_CASE；包名全小写；严禁拼音英文混用。
- 修饰符顺序遵循 JLS 规范：`public static final`（禁止 `public final static`）；常量字段推荐使用单行 `/** 说明 */` 注释，与 Hutool 风格保持一致。
- POJO/Entity 中布尔属性不加 `is` 前缀（如 `deleted` 映射数据库 `is_deleted`）。
- Integer/Long 等包装类判等用 `equals` 或 `Objects.equals()`，禁止用 `==` 比较包装对象。
- 判断对象是否为 null **优先**使用 `Objects.isNull()` / `Objects.nonNull()`，避免使用 `== null` / `!= null`；例外：常量 `.equals(x)` 判等、存量代码不强制改造；空值处理优先用工具类判空，避免 NPE。
- 日志使用占位符 `{}`（`log.info("处理完成, id={}", id)`），禁止用 `+` 拼接日志字符串；异常日志将异常对象作为最后一个参数传入（`log.error("处理失败, id={}", id, e)`）。
- 日志禁止打印明文密钥、渠道账号配置、完整响应体等敏感信息，只打印脱敏值。
- 方法定义与调用的参数列表，在单行长度不超过 200 字符时必须写在一行（如 `public Results<MsgCursorPage<MsgInboxItemResponse>> inbox(@RequestParam(required = false) String cursor, @RequestParam int size, @RequestParam(required = false) Integer readFlag) {`），禁止为每个参数单独换行；仅当单行超过 200 字符时才换行，换行时每个参数单独一行并保持缩进对齐。

## 3. Entity 注解规范（基础注解 @Data + @TableName，注解最小化）
- 普通表实体类注解只保留 `@Data` 和 `@TableName("table_name")`（继承 `BaseEntity` 基类的也无需叠加其他 Lombok 注解）。
- **禁止叠加多余 Lombok 注解**：不加 `@NoArgsConstructor`、`@AllArgsConstructor`、`@ToString(callSuper = true)`、`@Accessors(chain = true)`、`@EqualsAndHashCode(callSuper = true)`、`@Builder` 等；Entity 严禁使用 `@Builder`。
- 项目已开启下划线转驼峰，字段无需加 `@TableField`（尤其禁止 `@TableField(value = "xxx", condition = EQUAL)`）。仅列名与属性名不一致或需特殊类型处理器时才单独加 `@TableField("xxx_col")`。
- 主键按表结构标注 `@TableId`（如雪花字符串主键 `@TableId(type = IdType.INPUT)`）。
- 全局 field-strategy 为 NOT_EMPTY，需要支持"清空"的可选字段必须标注 `@TableField(updateStrategy = FieldStrategy.ALWAYS)`。
- 逻辑删除（`@TableLogic`）、非表字段（`@TableField(exist = false)`）按实际表结构需要标注。
- DTO/Request/Response 默认不依赖 `@Builder`，统一使用无参构造 + setter + `BeanUtil.copyProperties`；如确需链式构建，仅允许在纯内存 DTO 中使用 `@Builder`，且必须同时保留无参构造以保证 Jackson 反序列化可用。

## 4. entity/po 包只放数据库表映射实体
- `entity/po` 包下每个类必须严格对应一张已存在的数据库表，字段与表列一致。
- Request、Response、VO、DTO、纯内存聚合对象、GROUP BY 聚合行载体等严禁放入 `entity/po`，按职责放到 `entity/request`、`entity/response`、`entity/vo`、`entity/dto` 包下：数据库表对应实体放 `po`，请求体放 `request`，响应体放 `response`。
- 新增 Entity 前必须先确认表已建好（或表结构已评审确认），不允许凭空造非表实体。

## 5. 类、字段与方法注释规范
- 新建类必须写多行 Javadoc 简述职责，并标注作者和创建日期（日期取创建当天真实当前日期，格式 `yyyy-MM-dd`，不要照抄示例日期）；`@author`、`@date` 后均不加冒号；修改已有类时保留其真实创建日期，占位作者改为上述作者：
  ```java
  /**
   * 类职责说明
   *
   * @author xianyum
   * @date 2026-12-23
   */
  ```
- **Java Bean 的数据字段注释必须是一行** `/** 字段说明 */` 紧贴字段上方，禁止使用 `//`，禁止使用多行块注释（如 `/**\n * 说明\n */`），无例外：
  ```java
  /** 用户ID列表 */
  private List<String> userIds;
  ```
  适用范围仅限 Entity、Request、Response、VO、DTO 等 Java Bean 的实例字段；工具类、常量类的静态常量字段不强制单行格式，可写 `/** xxx */` 或行尾 `//` 注释，也不强制必须写注释。
- 新建类与方法必须编写简要中文 Javadoc 注释（参数不直观标 `@param`，有返回值标 `@return`）；简单 getter/setter、`@Override` 方法、一行委托方法及明显自解释方法除外；注释简洁达意，改动逻辑导致原注释过时时同步更新：
  ```java
  /**
   * 分页查询定向消息列表
   *
   * @param cursor 游标
   * @param size 每页条数
   * @return 定向消息游标分页数据
   */
  ```

## 6. MyBatis-Plus 优先，连表查询再写 XML
- 单表增删改查必须使用 MP 方式构造：`Wrappers.<Entity>lambdaQuery()`、`lambdaUpdate()`、`QueryWrapper`、`UpdateWrapper`、`saveBatch()`、`updateBatchById()`、`remove()` 等，禁止为单表操作写 XML。
- 查询统一使用 LambdaQueryWrapper 风格配合方法引用，禁止使用字符串列名的 QueryWrapper（包括 `selectMaps` 中手写字符串列名）。
- 简单排序、分页优先用 MP Wrapper（`.orderByDesc()`、`Page`）；分组聚合统计统一写在 XML 中，不在 Wrapper 中拼接聚合 SQL。
- 自定义 SQL 必须写在 `src/main/resources/mapper/*Mapper.xml`，禁止使用 `@Select`、`@Insert`、`@Update`、`@Delete` 注解写 SQL；仅批量 `INSERT IGNORE`、`UPSERT`、聚合函数等 Wrapper 难以表达的语句才写 XML。
- XML 统一用 `#{}` 预编译参数绑定，禁止 `${}` 拼接外部参数。
- 自定义 XML 的 `INSERT` 不走 MP 主键自动生成，需在 Java 代码中先 `entity.setId(IdWorker.getId())`（表为自增主键且 XML 省略 id 列除外）。
- Mapper 方法参数尽量只传一个对象：参数达到 3 个及以上时必须封装为 Request 对象（放 `entity/request`）传入，禁止逐个 `@Param` 堆砌；仅 1–2 个简单参数（如 id、flag）时可直接使用 `@Param`。XML 中通过对象属性引用参数（如 `#{delta}`、`#{userIds}`），`foreach` 使用 `collection="userIds"` 等属性名。
- 批量删除统一使用 `Mapper.deleteByIds(集合)`，禁止写逐条 deleteById 循环；需要按记录做引用校验或缓存失效时，先 `selectBatchIds` 查出再批删。
- 批量写入/更新需分批执行（默认每批 500 条，分批大小提取为模块常量类中的常量）。

## 7. 优先使用 Hutool 工具类
- 空集合用 `CollUtil.isEmpty()` / `CollUtil.isNotEmpty()`；字符串用 `StrUtil.isBlank()` / `StrUtil.isNotBlank()` / `StrUtil.format()`。
- 属性拷贝用 `BeanUtil.copyProperties()`，已有 Hutool 等价能力不手写重复工具方法，也不随意引入新的第三方工具包。
- AES 加解密统一使用 `AesUtils`（基于 Hutool 实现，AES-256-GCM）。

## 8. 时间规范：LocalDateTime + DateUtils
- 项目内时间字段强制使用 `java.time.LocalDateTime`，仅日期语义使用 `LocalDate`；禁止使用 `Date`、`Timestamp`、`SimpleDateFormat`、`org.joda.time.*` 等旧版时间类型，禁止 `new Date()`、`Date.from(...)`。
- 所有时间格式化、解析、加减、比较、月初月末等操作统一使用 `DateUtils`（`cn.xianyum.common.utils.DateUtils`）；业务代码禁止直接使用 `SimpleDateFormat`、`DateTimeFormatter`、`@DateTimeFormat`、Hutool `DateUtil.parse/format`（`DateUtils` 等工具类内部封装除外）。
- `DateUtils` 常用 API：格式化 `format(...)`；解析 `parseDateTime(...)`、`parseDate(...)`、`parseFlexible(String)`（外部入参推荐，兼容 `yyyy-MM-dd HH:mm:ss`、ISO、时区偏移、秒/毫秒时间戳）；加减 `addDateSeconds/Minutes/Hours/Days/Weeks/Months/Years(...)`；时间差 `getDatePoor(...)`；区间判断 `checkNowBetweenTime(...)`；月初/月末/去年 `getMonthStartTime()`、`getMonthEndTime()`、`getLastMonthStartTime()`、`getLastMonthEndTime()`、`getLastYearStartTime()`、`getLastYearEndTime()`；其他 `getLast24Hours()`、`isWeek()`、`getServerStartDate()`、`utcSecondToCnLdt(Long)`、`formatExpire(LocalDateTime)`。
- 日期/时间格式必须统一引用 Hutool 的 `cn.hutool.core.date.DatePattern` 常量（如 `DatePattern.NORM_DATE_PATTERN`、`DatePattern.NORM_DATETIME_PATTERN`、`DatePattern.NORM_TIME_PATTERN`、`DatePattern.NORM_MONTH_PATTERN`、`DatePattern.NORM_YEAR_PATTERN`、`DatePattern.NORM_DATETIME_MS_PATTERN` 等），禁止在项目中自建 `DATE_PATTERN`、`DATE_TIME_PATTERN` 等与 `DatePattern` 重复的格式常量，禁止手写 `"yyyy-MM-dd"`、`"yyyy-MM-dd HH:mm:ss"` 等格式字面量；`DatePattern` 未覆盖的特殊格式（如 `yyyyMMddHH`）需在模块常量类中统一定义并注释说明。
- 毫秒时间戳使用 `LocalDateTimeUtil.toEpochMilli(time)`，禁止调用 `Date.getTime()`；禁止使用 `a.before(b)`/`a.after(b)`，改用 `a.isBefore(b)`/`a.isAfter(b)`；禁止 `new SimpleDateFormat("yyyy-MM-dd").format(date)`，改用 `DateUtils.format(time, DatePattern.NORM_DATE_PATTERN)`。
- 固定业务时区统一通过 `DateUtils` 提供的转换方法处理（如 `utcSecondToCnLdt`），不在各 Job/业务类中重复定义私有 `ZoneId`；带时区偏移的外部时间字符串（如 Grafana 的 `Z` 时间）使用 `OffsetDateTime` 接收后再转换为 `Asia/Shanghai` 的 `LocalDateTime`。
- 允许的例外（仅限边界层，必须在边界处立即转换为 `LocalDateTime`，不得传入业务层）：Quartz `CronExpression.getNextValidTimeAfter(Date)`（仅在 `CronUtils` 内部使用）；第三方 SDK 签名强制要求 `Date`（用 `DateUtil.date(localDateTime)` 或 `LocalDateTimeUtil.of(date)` 做一次转换）；Mapper XML 中 `DATE_FORMAT(...)` 的结果保持 `String`/`Map`，不声明为时间类型。
- MyBatis-Plus 的 `LocalDateTime` 有内置 TypeHandler，无需自定义；自动填充使用 `LocalDateTime.now()`；不给单个字段加 `@JsonFormat`，保持全局序列化配置统一；不改数据库 `DATETIME`/`DATE` 列类型。
- 提交前自检：全局搜索 `java\.util\.Date|new Date\(`、`SimpleDateFormat|org\.joda`、`DateUtil\.(parse|format)\(|DateTimeFormatter\.ofPattern`、`\.getTime\(\)`，结果应仅包含上述允许的例外。

## 9. Controller 层极薄、出入参隔离与接口路径命名
- Controller 只做参数接收与基础校验、调用 Service、包装项目统一响应结果（`Results`）；禁止在 Controller 写业务逻辑或直接注入/调用 Mapper、Manager（TestController 测试触发接口除外，但从简调用）。
- 对外接口返回 Response DTO 或 VO，禁止直接把数据库 Entity 暴露给前端；入参/出参类放 `entity/request`、`entity/response` 或 `entity/vo` 包下，不进 `entity/po`。
- 接口参数尽量简洁，仅保留前端必须传递的必填项，非必要参数由服务端自动处理。
- 接口路径（`@RequestMapping`、`@GetMapping`、`@PostMapping` 等）：模块级前缀沿用项目现有规范（如 `xym-message/v1/admin/message`），方法级路径禁止使用连字符 `-`，统一驼峰式命名（如 `/getPage`、`/delete`）；存量 REST 风格路径（如 `/page`）不强制改造，新接口方法级统一驼峰。
- 分页参数 `pageNum`/`pageSize` 由前端必传，服务端不设默认值。
- C 端接口 `userId` 只从 `UserContextHolder` 获取，禁止接受前端传参；客户端类型从请求头 `X-Client-Type` 读取并由 `UserContextHolder` 统一提供，禁止各接口单独声明 `@RequestHeader`。
- 管理端接口需标注权限点 `@SaCheckPermission`，写操作标注 `@OperLog`，接口文档使用 `@Tag` / `@Operation`。

## 10. 依赖注入统一使用 @Resource
- 统一在字段上使用 `@Resource` 注解注入依赖，不使用字段 `@Autowired`，不强制改为 Lombok 构造器注入。
- 本项目为 Spring Boot 3，统一导入 `jakarta.annotation.Resource`，不要混用 `javax.annotation.Resource`。
- 同类型存在多个实现时使用 `@Resource(name = "beanName")` 明确指定注入目标。
- 存量 `@Autowired` 不强制批量改造，新增代码按本规范执行。

## 11. 模块与架构约束
- 模块依赖以各模块 `pom.xml` 实际声明为准，当前关系：`framework → common`；`message → common`；`system → common, message`；`extension → common, message`；`proxy → common, message`；`sheduler → common, message`；`mqtt → common`；`starter → 全部模块`。禁止跨模块反向依赖，新增依赖前先核对方向。
- 所有模块必须显式声明自身直接使用的依赖，禁止依赖传递性隐式获取依赖；`starter` 模块必须显式声明所有业务模块依赖。
- `framework` 需要调用 `system` 层能力时，通过 `common` 定义接口/事件契约、`system` 提供实现的依赖倒置方式实现，禁止直接依赖 `system`。
- 异步事件处理统一复用项目已有 `xianYumTaskExecutor` 线程池。
- Maven 依赖声明禁止重复声明同一依赖。
- 新增 Redisson 相关能力（限流、延时队列等）统一在 `xianyum-common/utils` 下新增工具类实现，不新增多层接口抽象。
- 偏好简洁的工具类实现，避免过度多层接口抽象，复用现有项目的工具类风格与 `RedisKeyEnum` 命名空间规范；项目已有的端口/策略模式（如 `MessageFacade`、`ChannelSender`）保持现状。

## 12. 并发与分布式锁
- 分布式锁统一收口在 `RedissonDistributedLockUtils`（注解 `@BusinessLock`），禁止业务代码直接获取裸 `RedissonClient`；业务锁失败返回 429，故障场景 fail-closed 返回 503。
- 分布式锁采用 `tryLock` 实现执行期互斥语义（上一个请求未完成时下一个请求无法进入，请求结束后立即释放锁），拒绝使用锁重入导致拦截失效的实现方式。

## 13. 异常、事务与校验
- 业务失败统一抛出 `SoException`，由全局异常处理器 `SystemExceptionHandler` 统一转换为响应；禁止空 catch 吞异常。
- 事务统一在 Service 实现层使用 `@Transactional` 控制；幂等唯一键冲突后的兜底查询必须使用 `REQUIRES_NEW` 独立事务，避免快照读不到并发已提交记录。
- 请求参数校验使用 `jakarta.validation` 注解配合 `ValidatorUtils` 或 `@Valid`/`@Validated`，禁止在 Controller 手写大段参数校验逻辑。

## 14. 设计与交付流程
- 复杂设计先输出架构文档、DDL、可交互原型、关键决策清单，待用户确认后再编写代码。

## 15. 新增文件自动 git add（协作流程，限代码工程文件，不自动 commit）
- 新建代码工程文件（`.java`、`.xml`、`.yml`/`.yaml`、`.properties`、`.sql` 等源码、配置、Mapper、SQL 文件）写完后，必须紧接着执行 `git add <具体文件路径>` 加入暂存区（可合并一次批量 add），不让用户手动 add。
- **文档/报表/网页类文件不要 git add**：`.md`、`.doc`/`.docx`、`.pdf`、`.html`（及 `.xlsx`、`.pptx` 等办公文档和导出报表）一律不自动 add。
- 只按具体文件路径 add，禁止 `git add .` 或 `git add -A`；移动代码文件优先用 `git mv`。
- 禁止自动执行 `git commit` / `git push`，除非用户明确要求提交或推送。

## 16. 规范加载方式
- 每个会话首次涉及 Java 编码任务时先加载一次该文件即可；若本会话已读取过且文件未改动，直接遵循已加载内容，不要重复读取。该文件是编码规范的唯一权威标准。

## 17. 本地编译验证与多线程编译规范
- 编译验证统一使用指定环境：
  ```powershell
  $env:JAVA_HOME = 'C:\xianyum\software\jdk-21.0.2'
  $env:Path = "$env:JAVA_HOME\bin;C:\xianyum\software\apache-maven-3.9.11\bin;$env:Path"
  & 'C:\xianyum\software\apache-maven-3.9.11\bin\mvn.cmd' -o -pl <改动模块> compile -DskipTests -T 1C
  ```
- 只编译本次改动涉及的模块：改哪个模块就 `-pl 哪个模块`，不加 `-am`，避免拉入所有上游模块全量重编；`clean` 仅在 target 残缺或依赖变更时使用，不要每次 `clean compile`。
- 多线程编译原理与用法：
  - `-T 1C` 表示每 CPU 核心 1 个线程（也可用 `-T 4` 固定线程数），仅对多模块 Maven Reactor 生效；Maven 按模块依赖 DAG 并行编译无依赖关系的模块，有依赖的模块等待上游完成（如 `common` 完成后 `system/extension/proxy/sheduler` 可并行，`starter` 最后），串行链路仍按顺序执行。
  - 单个模块内部仍由 javac 单线程编译（Lombok 注解处理也是模块内顺序），因此单模块改动加 `-T` 无收益，直接 `-o -pl xianyum-common compile -DskipTests`。
  - 跨多模块改动统一加 `-T 1C`，不要加 `-q`（否则看不到进度，看似卡死）；注意并行时日志交错、内存占用略增，个别非线程安全插件可能自动串行执行。
  - 验证通过后核对产物时间戳（class 晚于源码）确认最新修改已编译，避免 incremental check 误判 `Nothing to compile`。
- 示例：单模块 `-o -pl xianyum-common compile -DskipTests`；多模块 `-o -pl xianyum-common,xianyum-system,xianyum-proxy,xianyum-extension,xianyum-message compile -DskipTests -T 1C`。
