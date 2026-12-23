package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import lombok.Data;

import java.time.LocalTime;
import java.util.List;

/**
 * 通知组(msg_notify_group)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgNotifyGroupResponse extends BaseResponse {

    /** 主键 */
    private String id;

    /** 通知组编码，全局唯一 */
    private String groupCode;

    /** 通知组名称 */
    private String groupName;

    /** 用途说明 */
    private String description;

    /** 每日静默开始时间 */
    private LocalTime silentStartTime;

    /** 每日静默结束时间 */
    private LocalTime silentEndTime;

    /** 限流窗口内最大投递条数 */
    private Integer rateLimitCount;

    /** 限流窗口秒数 */
    private Integer rateLimitWindow;

    /** 状态：0-启用 1-禁用 */
    private Integer status;

    /** 成员数量（分页列表批量填充，避免前端逐组查询） */
    private Integer memberCount;

    /** 渠道配置列表（分页列表批量填充，仅用于列表展示） */
    private List<MsgGroupChannelResponse> channels;

    /** 被事件引用数量（分页列表批量填充） */
    private Integer eventCount;
}
