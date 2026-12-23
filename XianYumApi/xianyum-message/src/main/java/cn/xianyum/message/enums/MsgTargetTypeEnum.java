package cn.xianyum.message.enums;

/**
 * 投递目标类型
 *
 * <p>区分投递目标的来源：系统用户、联系方式、渠道地址（webhook）、无目标。
 * 对应 msg_delivery.target_type。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgTargetTypeEnum {

    /** 系统用户 */
    USER("USER", "系统用户"),

    /** 联系方式（邮箱、手机号、openId 等） */
    CONTACT("CONTACT", "联系方式"),

    /** 渠道 Webhook 地址（群机器人、企业微信等） */
    WEBHOOK("WEBHOOK", "渠道地址"),

    /** 无目标（如未绑定通知组、未解析到收件人） */
    NONE("NONE", "无目标");

    private final String code;
    private final String description;

    MsgTargetTypeEnum(String code, String description) {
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
