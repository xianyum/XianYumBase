package cn.xianyum.message.enums;

/**
 * 投递失败原因码
 *
 * <p>投递 status 只有 SUCCESS/FAILED，所有中间语义用本枚举表达，
 * 禁止再扩展投递状态。</p>
 *
 * @author xianyum
 */
public enum MsgErrorCodeEnum {

    /** 已落库未投递：事务内写入，afterCommit 未执行或进程中断 */
    NOT_SENT("NOT_SENT", "已落库未投递"),
    /** 渠道调用异常 */
    CHANNEL_ERROR("CHANNEL_ERROR", "渠道调用异常"),
    /** 渠道或账号被禁用 */
    CHANNEL_DISABLED("CHANNEL_DISABLED", "渠道或账号被禁用"),
    /** 未找到可用账号 */
    ACCOUNT_NOT_FOUND("ACCOUNT_NOT_FOUND", "未找到可用渠道账号"),
    /** 收件人缺少该渠道所需联系方式 */
    CONTACT_MISSING("CONTACT_MISSING", "收件人缺少联系方式"),
    /** 联系方式格式非法 */
    TARGET_INVALID("TARGET_INVALID", "联系方式格式非法"),
    /** 命中静默时段 */
    SILENT_PERIOD("SILENT_PERIOD", "命中静默时段"),
    /** 命中限流 */
    RATE_LIMITED("RATE_LIMITED", "命中限流"),
    /** 事件未关联通知组 */
    GROUP_NOT_FOUND("GROUP_NOT_FOUND", "事件未关联通知组"),
    /** 未解析到任何收件人 */
    NO_RECIPIENT("NO_RECIPIENT", "未解析到收件人"),
    /** 事件被禁用 */
    EVENT_DISABLED("EVENT_DISABLED", "事件被禁用"),
    /** 模板缺失 */
    TEMPLATE_MISSING("TEMPLATE_MISSING", "模板缺失"),
    /** 消息已撤回 */
    RECALL_SKIPPED("RECALL_SKIPPED", "消息已撤回");

    private final String code;
    private final String description;

    MsgErrorCodeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
