package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端投递记录列表项
 *
 * <p>只返回脱敏目标，绝不返回目标密文。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@JsonIgnoreProperties({"createBy", "createByName", "updateBy", "updateByName", "updateTime", "signature"})
public class MsgDeliveryResponse extends BaseResponse {

    /** 投递记录ID */
    private String id;

    /** 消息ID */
    private String messageId;

    /** 事件编码 */
    private String eventCode;

    /** 事件名称，未配置时回退为事件编码 */
    private String eventName;

    /** 命中的通知组ID */
    private String groupId;

    /** 渠道类型 */
    private String channelType;

    /** 渠道账号ID */
    private String accountId;

    /** 目标类型：USER/CONTACT/WEBHOOK/NONE */
    private String targetType;

    /** 目标脱敏值 */
    private String targetMask;

    /** 目标为系统用户时的用户ID */
    private String userId;

    /** 第几次投递 */
    private Integer attemptNo;

    /** 投递状态：SUCCESS/FAILED */
    private String status;

    /** 失败原因码 */
    private String errorCode;

    /** 渠道返回的消息ID */
    private String providerMsgId;

    /** 实际投递时间 */
    private LocalDateTime sendTime;
}
