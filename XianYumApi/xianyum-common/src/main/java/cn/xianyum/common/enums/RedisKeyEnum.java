package cn.xianyum.common.enums;

import cn.xianyum.common.constant.Constants;

/**
 * @author xianyum
 * @date 2026/4/14 21:00
 */
public enum RedisKeyEnum {

    // ======================== 通用能力 ========================
    DISTRIBUTED_LOCK("lock:"),
    BUSINESS_LOCK("business-lock:"),

    // ======================== xianyum-system模块 ========================
    USER_DATA("xianyum-system:user"),
    ANALYSIS_HAO_KAO_LOT_TOKEN("xianyum-analysis:hao_kao_lot:access_token:"),
    ANALYSIS_HAO_KAO_LOT_ARTICLE_INDEX("xianyum-analysis:hao_kao_lot:article_index"),
    BAIDU_AI_ACCESS_TOKEN("xianyum-system:baidu-ai:"),
    TOKEN_QR_TICKET("xianyum-system:login:qr-ticket:%s"),
    TOKEN_PREFIX("xianyum-system:token:"),
    TOKEN_CREDENTIALS_PREFIX("xianyum-system:credentials:%s"),
    SYSTEM_CONSTANT_PREFIX("xianyum-system:constant:"),
    DICT_TYPE_PREFIX("xianyum-system:dict_type:"),
    LOG_COUNT("xianyum-system:log_count:"),
    FILE_PRESIGNED_URL("xianyum-system:file_url:%s"),
    MENU_CLICK_KEY("xianyum-system:menu:click:%s:%s"),
    MENU_CLICK_RANK("xianyum-system:menu:rank:%s"),
    ROLE_INFO_BY_USER_KEY("xianyum-system:role:info"),
    MENU_PERMISSION_BY_ROLE_KEY("xianyum-system:menu:perm"),
    API_KEY_DAY_STAT("xianyum-system:api_key:stat:%s"),
    API_KEY_STAT_FLUSH_DONE("xianyum-system:api_key:stat:flush-done:%s"),


    // ======================== xianyum-message模块 ========================
    MESSAGE_WECHAT_TOKEN("xianyum-message:wechat:"),
    /** 新版投递：企业微信应用消息 access_token 缓存，参数为渠道账号ID */
    MESSAGE_WECHAT_APP_TOKEN("xianyum-message:wechat:app:%s"),
    /** 旧版渠道配置缓存前缀（MessageConfig*ServiceImpl 使用） */
    MESSAGE_CONFIG_PREFIX("xianyum-message:config:"),
    /** 新版配置缓存：类型（event/group/account）+ 业务主键 */
    MESSAGE_CONFIG("xianyum-message:config:%s:%s"),
    /** 未读汇总缓存：hash {direct,broadcast}，TTL 300s，参数为用户ID + 版本号 */
    MESSAGE_UNREAD("xianyum-message:unread:%s:%s"),
    /** 广播序号分配：string INCR，永不过期（丢失时按 max(seq_no) 恢复） */
    MESSAGE_BROADCAST_SEQ("xianyum-message:broadcast:seq"),
    /** 未读汇总缓存版本：广播未读变化时 INCR，旧版本 hash 自然过期 */
    MESSAGE_UNREAD_VERSION("xianyum-message:unread:version"),
    /** 组限流计数：groupId × eventCode × 窗口起点，TTL = 限流窗口 */
    MESSAGE_RATE_LIMIT("xianyum-message:rate:%s:%s:%s"),

    // ======================== xianyum-proxy模块 ========================
    PROXY_PROXY_LOG_IGNORE_SAVE("xianyum-proxy:proxy_log:ignore_save:flag"),
    PROXY_PROXY_LOG_LOG_DATA("xianyum-proxy:proxy_log:log_data:"),
    PROXY_PROXY_DETAILS_LAN_INFO("xianyum-proxy:proxy_details:lan_info:"),

    // ======================== xianyum-mqtt模块 ========================
    MQTT_FISH_LATEST_DATA("xianyum-mqtt:fish:latest"),
    MQTT_FISH_PREVIOUS_DATA("xianyum-mqtt:fish:previous"),
    MQTT_FISH_AI_ANALYSIS("xianyum-mqtt:fish-ai:analysis"),
    MQTT_FISH_AI_PROCESSING("xianyum-mqtt:fish-ai:processing"),
    MQTT_FISH_WATER_CHANGE_TIME("xianyum-mqtt:fish:water_change_time"),

    // ======================== xianyum-extension模块 ========================
    EV_DRIVE_AI_ANALYSIS("xianyum-extension:ev-drive:ai-analysis"),
    EV_DRIVE_AI_PROCESSING("xianyum-extension:ev-drive:processing"),
    EV_TRIP_LAST_PROCESSED_UTC("xianyum-extension:ev-trip:last-processed-utc"),
    EV_TRIP_LATEST_REPORT("xianyum-extension:ev-trip:latest-report"),
    AMAP_REGEO("xianyum-extension:amap:regeo:%s");


    private final String key;

    RedisKeyEnum(String key) {
        this.key = key;
    }

    /**
     * 拼接完整 Redis Key（带应用名前缀）
     */
    public String getKey() {
        return Constants.DEFAULT_REDIS_KEY_PREFIX + this.key;
    }

    /**
     * 带参数格式化 Key（自动拼接应用名）
     */
    public String formatKey(Object... args) {
        return String.format(Constants.DEFAULT_REDIS_KEY_PREFIX + this.key, args);
    }
}
