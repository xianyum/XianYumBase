package cn.xianyum.message.entity.po;

import cn.xianyum.common.entity.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 通知组成员(msg_group_member)
 *
 * <p>人员成员（USER/ROLE/ALL）产站内信；渠道目标（TARGET）自带渠道+账号+地址，仅外发。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
@TableName(value = "msg_group_member")
public class MsgGroupMemberEntity extends BaseEntity {

    /** 主键（雪花字符串） */
    @TableId(type = IdType.INPUT)
    private String id;

    /** 通知组ID */
    private String groupId;

    /** 成员类型：USER/ROLE/ALL/TARGET（预留 DEPT） */
    private String memberType;

    /** 成员值：user_id / role_id / ALL / 渠道地址值 */
    private String memberValue;

    /** 仅 TARGET：目标渠道 email/sms/wechat/wechat-mp/webhook */
    private String channelType;

    /** 仅 TARGET：该渠道使用的账号ID */
    private String accountId;

    /** 状态：0-启用 1-禁用 */
    private Integer status;
}
