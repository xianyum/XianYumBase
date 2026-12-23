package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 通知组渠道配置(msg_group_channel)
 *
 * <p>组 → 渠道 → 账号。Webhook 机器人渠道配置后可直接外发，无需再添加渠道目标成员；
 * 其它渠道暂不参与投递。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_group_channel")
public class MsgGroupChannelEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 通知组ID */
    private String groupId;

    /** 渠道类型 */
    private String channelType;

    /** 渠道账号ID（msg_channel_account.id） */
    private String accountId;

    /** 同渠道多账号优先级，数值小者优先 */
    private Integer priority;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
