package cn.xianyum.message.entity.vo;

import lombok.Data;

/**
 * 企业微信应用消息发送接口响应
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class WxMessageSendResponse {

    /** 错误码，0 表示成功 */
    private Integer errcode;

    /** 错误信息，成功时为 ok */
    private String errmsg;

    /** 消息ID，成功时返回 */
    private String msgid;
}
