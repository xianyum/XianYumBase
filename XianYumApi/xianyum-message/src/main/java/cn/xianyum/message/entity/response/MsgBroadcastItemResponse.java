package cn.xianyum.message.entity.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 广播消息列表项
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgBroadcastItemResponse {

    /** 消息ID */
    private String id;

    /** 标题 */
    private String title;

    /** 摘要 */
    private String summary;

    /** 是否已读：0-未读 1-已读 */
    private Integer readFlag;

    /** 跳转地址（按端解析） */
    private String jumpPath;

    /** 是否已撤回 */
    private Boolean recalled;

    /** 消息创建时间 */
    private LocalDateTime createTime;
}
