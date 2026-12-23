package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgEventRequest;
import cn.xianyum.message.entity.response.MsgEventResponse;
import cn.xianyum.message.service.MsgEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 消息事件定义接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息事件定义接口")
@RestController
@RequestMapping(value = "xym-message/v1/event")
@OperLog(module = "消息事件定义")
public class MsgEventController {

    @Resource
    private MsgEventService msgEventService;

    /**
     * 分页查询消息事件
     *
     * @param request 分页查询请求
     * @return 消息事件分页数据
     */
    @Operation(summary = "消息事件分页查询")
    @GetMapping(value = "/getPage")
    @SaCheckPermission("message:event:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询消息事件")
    public Results<MsgEventResponse> getPage(MsgEventRequest request) {
        PageResponse<MsgEventResponse> response = msgEventService.getPage(request);
        return Results.page(response);
    }

    /**
     * 根据ID查询消息事件
     *
     * @param id 消息事件ID
     * @return 消息事件详情
     */
    @Operation(summary = "消息事件根据ID查询")
    @GetMapping(value = "/getById/{id}")
    @SaCheckPermission("message:event:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据ID查询消息事件")
    public Results<MsgEventResponse> getById(@PathVariable String id) {
        MsgEventResponse response = msgEventService.getById(id);
        return Results.success(response);
    }

    /**
     * 保存消息事件
     *
     * @param request 消息事件请求
     * @return 操作结果
     */
    @Operation(summary = "消息事件保存")
    @PostMapping(value = "/save")
    @SaCheckPermission("message:event:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增消息事件")
    public Results<?> save(@RequestBody MsgEventRequest request) {
        msgEventService.save(request);
        return Results.success();
    }

    /**
     * 修改消息事件
     *
     * @param request 消息事件请求
     * @return 操作结果
     */
    @Operation(summary = "消息事件修改")
    @PutMapping(value = "/update")
    @SaCheckPermission("message:event:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改消息事件")
    public Results<?> update(@RequestBody MsgEventRequest request) {
        msgEventService.update(request);
        return Results.success();
    }

    /**
     * 删除消息事件
     *
     * @param ids 消息事件ID数组
     * @return 操作结果
     */
    @Operation(summary = "消息事件删除")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:event:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除消息事件")
    public Results<?> delete(@RequestBody String[] ids) {
        msgEventService.deleteById(ids);
        return Results.success();
    }
}
