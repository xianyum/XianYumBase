package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import lombok.Data;

/**
 * 事件与通知组关联(msg_event_group)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgEventGroupResponse extends BaseResponse {

    /** 主键 */
    private String id;

    /** 事件编码 */
    private String eventCode;

    /** 通知组ID */
    private String groupId;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
