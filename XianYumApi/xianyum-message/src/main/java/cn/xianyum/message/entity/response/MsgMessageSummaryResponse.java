package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端消息列表项
 *
 * <p>不对外返回审计字段，仅返回消息管理所需的业务字段。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@JsonIgnoreProperties({"createBy", "createByName", "updateBy", "updateByName", "updateTime", "signature"})
public class MsgMessageSummaryResponse extends BaseResponse {

    /** 消息ID */
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 消息类型：DIRECT-定向 / BROADCAST-广播 */
    private String msgType;

    /** 广播序号，仅广播消息使用 */
    private Long seqNo;

    /** 业务类型 */
    private String bizType;

    /** 业务主键 */
    private String bizId;

    /** 消息标题 */
    private String title;

    /** 消息摘要 */
    private String summary;

    /** 消息来源：BIZ / ADMIN / SYSTEM */
    private String source;

    /** 人工发送时的发送人用户ID */
    private String senderId;

    /** 定向收件人数，广播固定为0 */
    private Integer receiverCount;

    /** 是否已撤回：0-否 1-是 */
    private Integer recallFlag;

    /** 撤回时间 */
    private LocalDateTime recallTime;

    /** 创建时间 */
    private LocalDateTime createTime;
}
