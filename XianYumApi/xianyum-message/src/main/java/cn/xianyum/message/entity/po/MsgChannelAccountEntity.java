package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 外部渠道账号(msg_channel_account)
 *
 * <p>config_cipher 为 AES-256-GCM 密文，config_mask 为脱敏摘要；对外只返回 mask。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_channel_account")
public class MsgChannelAccountEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 渠道类型 */
    private String channelType;

    /** 账号名称，同渠道下唯一 */
    private String accountName;

    /** 账号配置密文（AES-256-GCM 加密后的 JSON） */
    private String configCipher;

    /** 配置脱敏摘要（列表展示用） */
    private String configMask;

    /** 同渠道多账号默认优先级 */
    private Integer priority;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 备注 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
