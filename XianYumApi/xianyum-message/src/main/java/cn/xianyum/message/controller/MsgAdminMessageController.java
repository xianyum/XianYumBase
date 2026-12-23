package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgMessagePageRequest;
import cn.xianyum.message.entity.response.MsgMessageDetailResponse;
import cn.xianyum.message.entity.response.MsgMessageSummaryResponse;
import cn.xianyum.message.entity.response.MsgReceiverSummaryResponse;
import cn.xianyum.message.service.MsgAdminMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心管理端消息管理接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息中心-消息管理")
@RestController
@RequestMapping(value = "xym-message/v1/admin/message")
@OperLog(module = "消息中心-消息管理")
public class MsgAdminMessageController {

    @Resource
    private MsgAdminMessageService msgAdminMessageService;

    /**
     * 分页查询消息
     *
     * @param request 分页查询请求
     * @return 消息分页数据
     */
    @Operation(summary = "分页查询消息")
    @GetMapping(value = "/page")
    @SaCheckPermission("message:message:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询消息")
    public Results<MsgMessageSummaryResponse> getPage(MsgMessagePageRequest request) {
        return Results.page(msgAdminMessageService.getPage(request));
    }

    /**
     * 查询消息详情
     *
     * @param id 消息ID
     * @return 消息详情
     */
    @Operation(summary = "查询消息详情")
    @GetMapping(value = "/{id}")
    @SaCheckPermission("message:message:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询消息详情")
    public Results<MsgMessageDetailResponse> getById(@PathVariable String id) {
        return Results.success(msgAdminMessageService.getById(id));
    }

    /**
     * 查询消息收件概况
     *
     * @param id 消息ID
     * @return 收件概况
     */
    @Operation(summary = "查询消息收件概况")
    @GetMapping(value = "/{id}/receivers")
    @SaCheckPermission("message:message:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询消息收件概况")
    public Results<MsgReceiverSummaryResponse> getReceiverSummary(@PathVariable String id) {
        return Results.success(msgAdminMessageService.getReceiverSummary(id));
    }

    /**
     * 撤回消息
     *
     * @param id 消息ID
     * @return 操作结果
     */
    @Operation(summary = "撤回消息")
    @PostMapping(value = "/{id}/recall")
    @SaCheckPermission("message:message:recall")
    @OperLog(operType = OperTypeEnum.OTHER, desc = "撤回消息")
    public Results<?> recall(@PathVariable String id) {
        msgAdminMessageService.recall(id);
        return Results.success();
    }

    /**
     * 删除消息（物理删除，同时删除投递记录）
     *
     * @param ids 消息ID数组
     * @return 操作结果
     */
    @Operation(summary = "删除消息")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:message:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除消息")
    public Results<?> delete(@RequestBody String[] ids) {
        msgAdminMessageService.deleteByIds(ids);
        return Results.success();
    }
}
