package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgEventGroupRequest;
import cn.xianyum.message.entity.request.MsgGroupChannelRequest;
import cn.xianyum.message.entity.request.MsgGroupMemberRequest;
import cn.xianyum.message.entity.request.MsgNotifyGroupRequest;
import cn.xianyum.message.entity.response.MsgEventGroupResponse;
import cn.xianyum.message.entity.response.MsgGroupChannelResponse;
import cn.xianyum.message.entity.response.MsgGroupMemberResponse;
import cn.xianyum.message.entity.response.MsgNotifyGroupResponse;

import java.util.List;

/**
 * 通知组及其成员、组渠道、事件绑定
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgNotifyGroupService {

    PageResponse<MsgNotifyGroupResponse> getPage(MsgNotifyGroupRequest request);

    MsgNotifyGroupResponse getById(String id);

    Integer save(MsgNotifyGroupRequest request);

    Integer update(MsgNotifyGroupRequest request);

    void deleteById(String[] ids);

    List<MsgGroupMemberResponse> getMemberList(String groupId);

    Integer saveMember(MsgGroupMemberRequest request);

    Integer updateMember(MsgGroupMemberRequest request);

    void deleteMember(String[] ids);

    List<MsgGroupChannelResponse> getChannelList(String groupId);

    Integer saveChannel(MsgGroupChannelRequest request);

    Integer updateChannel(MsgGroupChannelRequest request);

    void deleteChannel(String[] ids);

    List<MsgEventGroupResponse> getEventList(String groupId);

    Integer saveEvent(MsgEventGroupRequest request);

    void deleteEvent(String[] ids);
}
