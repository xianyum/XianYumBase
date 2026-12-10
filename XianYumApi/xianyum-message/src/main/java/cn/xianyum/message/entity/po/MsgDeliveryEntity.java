package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外部渠道投递记录(msg_delivery)
 *
 * <p>一次投递 = 一行；status 只有 SUCCESS/FAILED，中间语义用 error_code 表达；
 * 人工重试新增一行，attempt_no 递增。</p>
 */
@Data
@TableName(value = "msg_delivery")
public class MsgDeliveryEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 消息ID（msg_message.id） */
    private String messageId;

    /** 事件编码（冗余，便于筛选） */
    private String eventCode;

    /** 命中的通知组ID；无组时为空 */
    private String groupId;

    /** 渠道类型；NONE 表示渠道未确定 */
    private String channelType;

    /** 实际使用的渠道账号ID */
    private String accountId;

    /** 目标类型：USER/CONTACT/WEBHOOK/NONE */
    private String targetType;

    /** 目标原文的 sha256，用于唯一索引去重 */
    private String targetHash;

    /** 目标原文密文（AES） */
    private String targetCipher;

    /** 目标脱敏值，接口展示与日志只使用该字段 */
    private String targetMask;

    /** 目标为系统用户时的用户ID */
    private String userId;

    /** 第几次投递，人工重试递增 */
    private Integer attemptNo;

    /** 投递状态：SUCCESS/FAILED */
    private String status;

    /** 失败原因码，SUCCESS 时为空 */
    private String errorCode;

    /** 渠道返回摘要（截断） */
    private String errorMsg;

    /** 渠道返回的消息ID，用于对账 */
    private String providerMsgId;

    /** 实际投递时间 */
    private LocalDateTime sendTime;
}
