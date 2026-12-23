package cn.xianyum.message.entity.command;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 定向通知命令
 *
 * <p>显式 userIds 优先；未指定时按事件关联的通知组解析收件人。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class NotifyCommand {

    /** 事件编码 */
    private String eventCode;

    /** 渲染变量 */
    private Map<String, Object> variables;

    /** 正文格式：TEXT/HTML/MARKDOWN/JSON，为空默认 TEXT；HTML 时邮件渠道按富文本原样发送 */
    private String contentFormat;

    /** 显式收件人用户ID */
    private List<String> userIds;

    /** 显式联系方式，B4 才启用 */
    private List<String> contacts;

    /** 业务类型，C 端跳转参数 */
    private String bizType;

    /** 业务主键，C 端跳转参数 */
    private String bizId;

    /** 幂等键 */
    private String idemKey;

    /** 消息来源：BIZ / ADMIN / SYSTEM，为空默认 BIZ */
    private String source;
}
