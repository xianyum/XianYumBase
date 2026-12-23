package cn.xianyum.message.entity.vo;

import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgTargetTypeEnum;
import lombok.Data;

/**
 * 投递目标（目标 × 渠道）
 *
 * <p>由收件人解析结果与通知组渠道配置展开得到，一个实例对应一条 msg_delivery 记录。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgDeliveryTarget {

    /** 渠道类型 */
    private MsgChannelTypeEnum channelType;

    /** 渠道账号ID，可为空（发送时再按渠道校验） */
    private String accountId;

    /** 目标类型 */
    private MsgTargetTypeEnum targetType;

    /** 目标明文地址，为空表示缺少该渠道联系方式 */
    private String targetValue;

    /** 目标为系统用户时的用户ID */
    private String userId;

    /** 提供渠道与静默/限流配置的通知组ID */
    private String groupId;
}
