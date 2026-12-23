package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgEventGroupRequest;
import cn.xianyum.message.entity.request.MsgGroupChannelRequest;
import cn.xianyum.message.entity.request.MsgGroupMemberRequest;
import cn.xianyum.message.entity.request.MsgNotifyGroupRequest;
import cn.xianyum.message.entity.response.MsgEventGroupResponse;
import cn.xianyum.message.entity.response.MsgGroupChannelResponse;
import cn.xianyum.message.entity.response.MsgGroupMemberResponse;
import cn.xianyum.message.entity.response.MsgNotifyGroupResponse;
import cn.xianyum.message.service.MsgNotifyGroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 通知组接口（含成员、组渠道、事件绑定）
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "通知组接口")
@RestController
@RequestMapping(value = "xym-message/v1/notifyGroup")
@OperLog(module = "通知组")
public class MsgNotifyGroupController {

    @Resource
    private MsgNotifyGroupService msgNotifyGroupService;

    /**
     * 分页查询通知组
     *
     * @param request 分页查询请求
     * @return 通知组分页数据
     */
    @Operation(summary = "通知组分页查询")
    @GetMapping(value = "/getPage")
    @SaCheckPermission("message:notify-group:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询通知组")
    public Results<MsgNotifyGroupResponse> getPage(MsgNotifyGroupRequest request) {
        PageResponse<MsgNotifyGroupResponse> response = msgNotifyGroupService.getPage(request);
        return Results.page(response);
    }

    /**
     * 根据ID查询通知组
     *
     * @param id 通知组ID
     * @return 通知组详情
     */
    @Operation(summary = "通知组根据ID查询")
    @GetMapping(value = "/getById/{id}")
    @SaCheckPermission("message:notify-group:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据ID查询通知组")
    public Results<MsgNotifyGroupResponse> getById(@PathVariable String id) {
        MsgNotifyGroupResponse response = msgNotifyGroupService.getById(id);
        return Results.success(response);
    }

    /**
     * 保存通知组
     *
     * @param request 通知组请求
     * @return 操作结果
     */
    @Operation(summary = "通知组保存")
    @PostMapping(value = "/save")
    @SaCheckPermission("message:notify-group:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增通知组")
    public Results<?> save(@RequestBody MsgNotifyGroupRequest request) {
        msgNotifyGroupService.save(request);
        return Results.success();
    }

    /**
     * 修改通知组
     *
     * @param request 通知组请求
     * @return 操作结果
     */
    @Operation(summary = "通知组修改")
    @PutMapping(value = "/update")
    @SaCheckPermission("message:notify-group:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改通知组")
    public Results<?> update(@RequestBody MsgNotifyGroupRequest request) {
        msgNotifyGroupService.update(request);
        return Results.success();
    }

    /**
     * 删除通知组
     *
     * @param ids 通知组ID数组
     * @return 操作结果
     */
    @Operation(summary = "通知组删除")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:notify-group:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除通知组")
    public Results<?> delete(@RequestBody String[] ids) {
        msgNotifyGroupService.deleteById(ids);
        return Results.success();
    }

    /**
     * 查询通知组成员列表
     *
     * @param groupId 通知组ID
     * @return 通知组成员列表
     */
    @Operation(summary = "通知组成员列表")
    @GetMapping(value = "/member/list")
    @SaCheckPermission("message:notify-group:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询通知组成员")
    public Results<List<MsgGroupMemberResponse>> memberList(@RequestParam String groupId) {
        return Results.success(msgNotifyGroupService.getMemberList(groupId));
    }

    /**
     * 保存通知组成员
     *
     * @param request 通知组成员请求
     * @return 操作结果
     */
    @Operation(summary = "通知组成员保存")
    @PostMapping(value = "/member/save")
    @SaCheckPermission("message:notify-group:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增通知组成员")
    public Results<?> memberSave(@RequestBody MsgGroupMemberRequest request) {
        msgNotifyGroupService.saveMember(request);
        return Results.success();
    }

    /**
     * 修改通知组成员
     *
     * @param request 通知组成员请求
     * @return 操作结果
     */
    @Operation(summary = "通知组成员修改")
    @PutMapping(value = "/member/update")
    @SaCheckPermission("message:notify-group:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改通知组成员")
    public Results<?> memberUpdate(@RequestBody MsgGroupMemberRequest request) {
        msgNotifyGroupService.updateMember(request);
        return Results.success();
    }

    /**
     * 删除通知组成员
     *
     * @param ids 通知组成员ID数组
     * @return 操作结果
     */
    @Operation(summary = "通知组成员删除")
    @DeleteMapping(value = "/member/delete")
    @SaCheckPermission("message:notify-group:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除通知组成员")
    public Results<?> memberDelete(@RequestBody String[] ids) {
        msgNotifyGroupService.deleteMember(ids);
        return Results.success();
    }

    /**
     * 查询通知组渠道列表
     *
     * @param groupId 通知组ID
     * @return 通知组渠道列表
     */
    @Operation(summary = "通知组渠道列表")
    @GetMapping(value = "/channel/list")
    @SaCheckPermission("message:notify-group:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询通知组渠道")
    public Results<List<MsgGroupChannelResponse>> channelList(@RequestParam String groupId) {
        return Results.success(msgNotifyGroupService.getChannelList(groupId));
    }

    /**
     * 保存通知组渠道
     *
     * @param request 通知组渠道请求
     * @return 操作结果
     */
    @Operation(summary = "通知组渠道保存")
    @PostMapping(value = "/channel/save")
    @SaCheckPermission("message:notify-group:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增通知组渠道")
    public Results<?> channelSave(@RequestBody MsgGroupChannelRequest request) {
        msgNotifyGroupService.saveChannel(request);
        return Results.success();
    }

    /**
     * 修改通知组渠道
     *
     * @param request 通知组渠道请求
     * @return 操作结果
     */
    @Operation(summary = "通知组渠道修改")
    @PutMapping(value = "/channel/update")
    @SaCheckPermission("message:notify-group:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改通知组渠道")
    public Results<?> channelUpdate(@RequestBody MsgGroupChannelRequest request) {
        msgNotifyGroupService.updateChannel(request);
        return Results.success();
    }

    /**
     * 删除通知组渠道
     *
     * @param ids 通知组渠道ID数组
     * @return 操作结果
     */
    @Operation(summary = "通知组渠道删除")
    @DeleteMapping(value = "/channel/delete")
    @SaCheckPermission("message:notify-group:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除通知组渠道")
    public Results<?> channelDelete(@RequestBody String[] ids) {
        msgNotifyGroupService.deleteChannel(ids);
        return Results.success();
    }

    /**
     * 查询通知组事件绑定列表
     *
     * @param groupId 通知组ID
     * @return 事件绑定列表
     */
    @Operation(summary = "通知组事件绑定列表")
    @GetMapping(value = "/event/list")
    @SaCheckPermission("message:notify-group:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询通知组事件绑定")
    public Results<List<MsgEventGroupResponse>> eventList(@RequestParam String groupId) {
        return Results.success(msgNotifyGroupService.getEventList(groupId));
    }

    /**
     * 保存通知组事件绑定
     *
     * @param request 事件绑定请求
     * @return 操作结果
     */
    @Operation(summary = "通知组事件绑定保存")
    @PostMapping(value = "/event/save")
    @SaCheckPermission("message:notify-group:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增通知组事件绑定")
    public Results<?> eventSave(@RequestBody MsgEventGroupRequest request) {
        msgNotifyGroupService.saveEvent(request);
        return Results.success();
    }

    /**
     * 删除通知组事件绑定
     *
     * @param ids 事件绑定ID数组
     * @return 操作结果
     */
    @Operation(summary = "通知组事件绑定删除")
    @DeleteMapping(value = "/event/delete")
    @SaCheckPermission("message:notify-group:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除通知组事件绑定")
    public Results<?> eventDelete(@RequestBody String[] ids) {
        msgNotifyGroupService.deleteEvent(ids);
        return Results.success();
    }
}
