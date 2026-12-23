package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 事件与通知组关联(msg_event_group)
 *
 * <p>事件 → 组 多对多，禁止「事件 × 渠道」逐条路由。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_event_group")
public class MsgEventGroupEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 通知组ID */
    private String groupId;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
