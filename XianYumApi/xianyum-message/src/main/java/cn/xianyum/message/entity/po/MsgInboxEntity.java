package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定向消息收件记录(msg_inbox)
 *
 * <p>写扩散，每个收件人一行；只存关系与已读状态，不冗余内容。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_inbox")
public class MsgInboxEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 消息ID（msg_message.id） */
    private String messageId;

    /** 收件人用户ID */
    private String userId;

    /** 是否已读：0-未读 1-已读 */
    private Integer readFlag;

    /** 已读时间 */
    private LocalDateTime readTime;
}
