package cn.xianyum.message.entity.command;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 定向群发命令
 *
 * <p>只使用显式 userIds，不解析通知组，收件人上限 1000。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class NotifyUsersCommand {

    /** 事件编码 */
    private String eventCode;

    /** 渲染变量 */
    private Map<String, Object> variables;

    /** 显式收件人用户ID（必填） */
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
