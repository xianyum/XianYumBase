package cn.xianyum.message.entity.response;

import cn.xianyum.common.entity.base.BaseResponse;
import lombok.Data;

/**
 * 通知组渠道配置(msg_group_channel)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgGroupChannelResponse extends BaseResponse {

    /** 主键 */
    private String id;

    /** 通知组ID */
    private String groupId;

    /** 渠道类型 */
    private String channelType;

    /** 渠道账号ID */
    private String accountId;

    /** 同渠道多账号优先级 */
    private Integer priority;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
