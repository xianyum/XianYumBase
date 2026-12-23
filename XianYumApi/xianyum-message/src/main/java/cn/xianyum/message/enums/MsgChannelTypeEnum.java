package cn.xianyum.message.enums;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;

/**
 * 消息渠道类型
 *
 * <p>站内信不作为渠道配置：它跟「人」绑定，落 msg_inbox。
 * NONE 仅用于 msg_delivery 表示渠道未确定（如无组、无收件人）。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgChannelTypeEnum {

    EMAIL("email", "邮件"),
    SMS("sms", "短信"),
    PUSH("push", "App推送"),
    WECHAT("wechat", "企业微信"),
    WECHAT_MP("wechat-mp", "微信公众号"),
    DD_WEBHOOK("dd-webhook", "钉钉群机器人"),
    FS_WEBHOOK("fs-webhook", "飞书群机器人"),
    WECHAT_WEBHOOK("wechat-webhook", "微信群机器人"),
    CUSTOM_WEBHOOK("custom-webhook", "自定义Webhook"),
    NONE("NONE", "渠道未确定");

    private final String code;
    private final String description;

    MsgChannelTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 是否为 Webhook 类渠道
     *
     * <p>Webhook 渠道直接使用渠道目标地址发送，不要求配置发送账号。</p>
     *
     * @return true 表示 Webhook 渠道
     */
    public boolean isWebhook() {
        return this == DD_WEBHOOK
                || this == FS_WEBHOOK
                || this == WECHAT_WEBHOOK
                || this == CUSTOM_WEBHOOK;
    }

    /**
     * 按 code 查找渠道类型
     *
     * @param code 渠道类型编码
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MsgChannelTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MsgChannelTypeEnum channelType : values()) {
            if (channelType.code.equals(code)) {
                return channelType;
            }
        }
        return null;
    }

    /**
     * 校验并获取可配置的渠道类型（必填、必须合法、不接受 NONE）
     *
     * @param code 渠道类型编码
     * @return 渠道类型
     */
    public static MsgChannelTypeEnum require(String code) {
        if (StrUtil.isBlank(code)) {
            throw new SoException("渠道类型不能为空");
        }
        MsgChannelTypeEnum channelType = getByCode(code);
        if (channelType == null || channelType == NONE) {
            throw new SoException("渠道类型不合法");
        }
        return channelType;
    }
}
