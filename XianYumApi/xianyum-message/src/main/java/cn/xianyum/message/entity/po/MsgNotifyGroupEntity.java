package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

/**
 * 通知组(msg_notify_group)
 *
 * <p>收件人兜底 + 渠道集合 + 静默时段 + 限流的唯一配置载体。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_notify_group")
public class MsgNotifyGroupEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 通知组编码，全局唯一 */
    private String groupCode;

    /** 通知组名称 */
    private String groupName;

    /** 用途说明 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String description;

    /** 每日静默开始时间，为空表示不静默 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalTime silentStartTime;

    /** 每日静默结束时间，start > end 表示跨天 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalTime silentEndTime;

    /** 限流窗口内最大投递条数，为空表示不限流 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer rateLimitCount;

    /** 限流窗口秒数 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer rateLimitWindow;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
