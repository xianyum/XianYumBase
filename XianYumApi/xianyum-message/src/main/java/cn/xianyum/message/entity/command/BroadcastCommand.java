package cn.xianyum.message.entity.command;

import lombok.Data;

import java.util.Map;

/**
 * 广播发布命令
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class BroadcastCommand {

    /** 事件编码 */
    private String eventCode;

    /** 渲染变量 */
    private Map<String, Object> variables;

    /** 业务类型，C 端跳转参数 */
    private String bizType;

    /** 业务主键，C 端跳转参数 */
    private String bizId;

    /** 幂等键 */
    private String idemKey;

    /** 消息来源：BIZ / ADMIN / SYSTEM，为空默认 BIZ */
    private String source;
}
