package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

import java.time.LocalTime;

/**
 * 通知组(msg_notify_group)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgNotifyGroupRequest extends BaseRequest {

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
}
