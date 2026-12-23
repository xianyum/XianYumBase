package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 未读计数器(msg_unread_counter)
 *
 * <p>定向未读权威维护；广播未读为惰性计算快照，仅作 Redis miss 回源。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_unread_counter")
public class MsgUnreadCounterEntity extends BaseEntity {

    /** 用户ID */
    @TableId(type = IdType.INPUT)
    private String userId;

    /** 定向未读数 */
    private Integer directUnread;

    /** 广播未读数快照 */
    private Integer broadcastUnread;

    /** 广播未读数上次计算时间 */
    private LocalDateTime lastCalcTime;
}
