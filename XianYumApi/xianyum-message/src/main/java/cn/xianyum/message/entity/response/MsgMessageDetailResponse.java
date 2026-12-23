package cn.xianyum.message.entity.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 管理端消息详情
 *
 * <p>在列表项基础上补充正文、变量原文与跳转字段。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@JsonIgnoreProperties({"createBy", "createByName", "updateBy", "updateByName", "updateTime", "signature"})
public class MsgMessageDetailResponse extends MsgMessageSummaryResponse {

    /** 渲染后的正文 */
    private String content;

    /** 渲染正文格式快照：TEXT/HTML/MARKDOWN/JSON，管理端据此决定预览方式 */
    private String contentFormat;

    /** 渲染入参原文，JSON 字符串 */
    private String variables;

    /** 通用跳转地址 */
    private String jumpPath;

    /** uniapp 端跳转地址 */
    private String jumpPathApp;

    /** PC 端跳转地址 */
    private String jumpPathPc;

    /** 幂等键 */
    private String idemKey;

    /** 是否可撤回：定向消息无站内信收件人时为 false（外发渠道不支持撤回） */
    private Boolean recallable;
}
