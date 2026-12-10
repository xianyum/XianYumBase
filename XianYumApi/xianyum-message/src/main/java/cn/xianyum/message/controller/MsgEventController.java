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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 消息事件定义接口
 */
@Tag(name = "消息事件定义接口")
@RestController
@RequestMapping(value = "xym-message/v1/event")
@Slf4j
@OperLog(module = "消息事件定义")
public class MsgEventController {

    @Autowired
    private MsgEventService msgEventService;

    @Operation(summary = "消息事件分页查询")
    @GetMapping(value = "/getPage")
    @SaCheckPermission("message:event:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询消息事件")
    public Results<MsgEventResponse> getPage(MsgEventRequest request) {
        PageResponse<MsgEventResponse> response = msgEventService.getPage(request);
        return Results.page(response);
    }

    @Operation(summary = "消息事件根据ID查询")
    @GetMapping(value = "/getById/{id}")
    @SaCheckPermission("message:event:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据ID查询消息事件")
    public Results<MsgEventResponse> getById(@PathVariable String id) {
        MsgEventResponse response = msgEventService.getById(id);
        return Results.success(response);
    }

    @Operation(summary = "消息事件保存")
    @PostMapping(value = "/save")
    @SaCheckPermission("message:event:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增消息事件")
    public Results<?> save(@RequestBody MsgEventRequest request) {
        Integer count = msgEventService.save(request);
        if (count > 0) {
            return Results.success();
        }
        return Results.error("保存失败");
    }

    @Operation(summary = "消息事件修改")
    @PutMapping(value = "/update")
    @SaCheckPermission("message:event:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改消息事件")
    public Results<?> update(@RequestBody MsgEventRequest request) {
        Integer count = msgEventService.update(request);
        if (count > 0) {
            return Results.success();
        }
        return Results.error("修改失败");
    }

    @Operation(summary = "消息事件删除")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:event:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除消息事件")
    public Results<?> delete(@RequestBody String[] ids) {
        msgEventService.deleteById(ids);
        return Results.success();
    }
}
