package cn.xianyum.message.entity.vo;

import cn.xianyum.message.entity.po.MsgGroupMemberEntity;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 收件人解析结果
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgRecipientResult {

    /** 站内信收件人用户ID */
    private List<String> userIds = new ArrayList<>();

    /** 渠道目标成员（本批仅解析不使用） */
    private List<MsgGroupMemberEntity> targetMembers = new ArrayList<>();

    /** 命中的通知组ID */
    private List<String> groupIds = new ArrayList<>();

    /** 事件是否关联了启用的通知组 */
    private boolean groupExists;
}
