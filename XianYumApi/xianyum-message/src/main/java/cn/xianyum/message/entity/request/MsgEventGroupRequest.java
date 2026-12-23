package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 事件与通知组关联(msg_event_group)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgEventGroupRequest extends BaseRequest {

    /** 主键 */
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 通知组ID */
    private String groupId;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
