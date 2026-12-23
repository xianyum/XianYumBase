package cn.xianyum.message.entity.vo;

import lombok.Data;

/**
 * 企业微信渠道账号配置
 *
 * <p>对应 msg_channel_account 解密后的 JSON 配置。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class WxAccountConfig {

    /** 企业ID */
    private String corpId;

    /** 应用 Secret */
    private String corpSecret;

    /** 应用 AgentId */
    private Integer agentId;
}
