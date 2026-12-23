package cn.xianyum.message.entity.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息详情
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgDetailResponse {

    /** 消息ID */
    private String id;

    /** 消息类型：DIRECT-定向 / BROADCAST-广播 */
    private String msgType;

    /** 标题 */
    private String title;

    /** 摘要 */
    private String summary;

    /** 正文 */
    private String content;

    /** 跳转地址（按端解析） */
    private String jumpPath;

    /** 业务类型 */
    private String bizType;

    /** 业务主键 */
    private String bizId;

    /** 是否已读：0-未读 1-已读 */
    private Integer readFlag;

    /** 是否已撤回 */
    private Boolean recalled;

    /** 撤回时间 */
    private LocalDateTime recallTime;

    /** 消息创建时间 */
    private LocalDateTime createTime;
}
