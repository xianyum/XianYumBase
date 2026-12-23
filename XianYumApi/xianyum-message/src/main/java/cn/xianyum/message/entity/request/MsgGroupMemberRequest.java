package cn.xianyum.message.entity.request;

import cn.xianyum.common.entity.base.BaseRequest;
import lombok.Data;

/**
 * 通知组成员(msg_group_member)
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgGroupMemberRequest extends BaseRequest {

    /** 主键 */
    private String id;

    /** 通知组ID */
    private String groupId;

    /** 成员类型：USER/ROLE/ALL/TARGET */
    private String memberType;

    /** 成员值 */
    private String memberValue;

    /** 仅 TARGET：目标渠道 */
    private String channelType;

    /** 仅 TARGET：该渠道使用的账号ID */
    private String accountId;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
