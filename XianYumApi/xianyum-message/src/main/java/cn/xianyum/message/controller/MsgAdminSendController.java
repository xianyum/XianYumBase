package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgManualSendRequest;
import cn.xianyum.message.entity.response.MsgSendResponse;
import cn.xianyum.message.service.MsgAdminSendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心管理端人工发送接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息中心-人工发送")
@RestController
@RequestMapping(value = "xym-message/v1/admin/send")
@OperLog(module = "消息中心-人工发送")
public class MsgAdminSendController {

    @Resource
    private MsgAdminSendService msgAdminSendService;

    /**
     * 人工发送消息，按事件模板渲染变量
     *
     * @param request 人工发送请求
     * @return 消息ID
     */
    @Operation(summary = "人工发送消息")
    @PostMapping(value = "")
    @SaCheckPermission("message:send:manual")
    @OperLog(operType = OperTypeEnum.OTHER, desc = "人工发送消息")
    public Results<MsgSendResponse> send(@RequestBody MsgManualSendRequest request) {
        MsgSendResponse response = new MsgSendResponse();
        response.setMessageId(msgAdminSendService.send(request));
        return Results.success(response);
    }
}
