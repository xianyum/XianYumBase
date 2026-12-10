package cn.xianyum.message.entity.response;

import lombok.Data;

/**
 * 人工发送结果
 */
@Data
public class MsgSendResponse {

    /** 消息ID（msg_message.id） */
    private String messageId;
}
