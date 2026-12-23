package cn.xianyum.message.entity.vo;

import lombok.Data;

/**
 * 消息事件发送量统计行
 *
 * <p>承载 msg_message 按事件编码分组的聚合结果，仅用于首页统计。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgEventMessageCountVo {

    /** 事件编码 */
    private String eventCode;

    /** 消息数量 */
    private Long messageCount;
}
