package cn.xianyum.message.entity.response;

import lombok.Data;

/**
 * 管理端消息收件概况
 *
 * <p>定向消息统计逐人已读，广播消息采用读扩散不记录逐人已读。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgReceiverSummaryResponse {

    /** 消息类型：DIRECT-定向 / BROADCAST-广播 */
    private String msgType;

    /** 收件人数 */
    private Long receiverCount;

    /** 已读人数 */
    private Long readCount;

    /** 未读人数 */
    private Long unreadCount;

    /** 统计说明，广播消息用于说明不记录逐人已读 */
    private String note;
}
