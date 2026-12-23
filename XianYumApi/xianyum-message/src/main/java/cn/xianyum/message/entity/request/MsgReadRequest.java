package cn.xianyum.message.entity.request;

import lombok.Data;

import java.util.List;

/**
 * 消息已读请求
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgReadRequest {

    /** 已读类型：DIRECT-定向 / BROADCAST-广播 / ALL-全部 */
    private String type;

    /** 消息ID集合（msg_message.id），为空表示全部 */
    private List<String> messageIds;
}
