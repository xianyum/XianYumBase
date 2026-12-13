package cn.xianyum.message.enums;

/**
 * @author wei.zhang
 * @description
 * @date 2021/11/26 15:16
 */
public enum MessageCodeEnums {

    SYSTEM_TEST_NOTIFY("SYSTEM_TEST_NOTIFY","系统测试消息通知"),
    SYSTEM_MAINTENANCE_NOTIFY("SYSTEM_MAINTENANCE_NOTIFY","系统维护公告"),
    GRAFANA_MESSAGE_CODE("GRAFANA_MESSAGE_CODE","Grafana消息推送通知"),
    XIANYU_CONFIG_DETAIL_NOTIFY("XIANYU_CONFIG_DETAIL_NOTIFY","xianyu客户端代理配置详情"),
    XIANYU_ONLINE_OFFLINE_NOTIFY("XIANYU_ONLINE_OFFLINE_NOTIFY","xianyu客户端上下线通知"),
    FN_OS_PUSH_NOTIFY("FN_OS_PUSH_NOTIFY","飞牛NAS消息通知"),
    NEW_ACTIVITY_NOTIFY("NEW_ACTIVITY_NOTIFY","最新活动通知"),
    SYSTEM_VISITS_NOTIFY("SYSTEM_VISITS_NOTIFY","Base-Api接口统计报表推送"),
    ROUTER_MONITOR_NOTIFY("ROUTER_MONITOR_NOTIFY","路由器监控消息配置"),
    SERVER_EXCEPTION_NOTIFY("SERVER_EXCEPTION_NOTIFY","XianYum服务异常通知"),
    ALI_YUN_XIAO_NOTIFY("ALI_YUN_XIAO_NOTIFY","云效流水线执行结果通知"),
    JOB_EXCEPTION_NOTIFY("JOB_EXCEPTION_NOTIFY","任务调度异常通知"),
    MYSQL_BACKUP_TASK_NOTIFY("MYSQL_BACKUP_TASK_NOTIFY","MySQL备份上传通知"),
    HAO_KA_LOT_ARTICLE_NOTIFY("HAO_KA_ARTICLE_NOTIFY","172系统通知"),
    SYSTEM_EXCEPTION_NOTIFY("SYSTEM_EXCEPTION_NOTIFY","xianyum服务异常告警"),
    COMMON_HTML_EMAIL_NOTIFY("COMMON_HTML_EMAIL_NOTIFY","通用HTML邮件通知"),;

    private String messageCode;
    private String description;

    MessageCodeEnums(String messageCode, String description) {
        this.messageCode = messageCode;
        this.description = description;
    }

    public String getMessageCode() {
        return messageCode;
    }
}
