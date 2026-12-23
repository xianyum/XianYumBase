package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 广播读游标(msg_broadcast_cursor)
 *
 * <p>每用户一行；未读广播 = seq_no > last_read_seq 且未撤回。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_broadcast_cursor")
public class MsgBroadcastCursorEntity extends BaseEntity {

    /** 用户ID */
    @TableId(type = IdType.INPUT)
    private String userId;

    /** 已读到的广播序号 */
    private Long lastReadSeq;

    /** 最近推进游标时间 */
    private LocalDateTime lastReadTime;
}
