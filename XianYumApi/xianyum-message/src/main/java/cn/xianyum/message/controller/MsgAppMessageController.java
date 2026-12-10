package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.LoginUser;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.Results;
import cn.xianyum.common.utils.UserContextHolder;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.request.MsgReadRequest;
import cn.xianyum.message.entity.response.MsgBroadcastItemResponse;
import cn.xianyum.message.entity.response.MsgDetailResponse;
import cn.xianyum.message.entity.response.MsgInboxItemResponse;
import cn.xianyum.message.entity.vo.MsgCursorPage;
import cn.xianyum.message.entity.vo.MsgUnreadSummary;
import cn.xianyum.message.service.MsgAppMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心 C 端接口
 */
@Tag(name = "消息中心-C端")
@RestController
@RequestMapping(value = "xym-message/v1/app/message")
@SaCheckLogin
public class MsgAppMessageController {

    @Autowired
    private MsgAppMessageService msgAppMessageService;

    @Operation(summary = "未读汇总")
    @GetMapping(value = "/summary")
    public Results<MsgUnreadSummary> summary() {
        return Results.success(msgAppMessageService.getSummary(getUserId()));
    }

    @Operation(summary = "定向消息列表")
    @GetMapping(value = "/inbox")
    public Results<MsgCursorPage<MsgInboxItemResponse>> inbox(
            @RequestParam(required = false) String cursor,
            @RequestParam int size,
            @RequestParam(required = false) Integer readFlag,
            @RequestHeader(value = MsgConstants.HEADER_CLIENT_TYPE, required = false,
                    defaultValue = MsgConstants.CLIENT_APP) String clientType) {
        return Results.success(msgAppMessageService.pageInbox(
                getUserId(), cursor, size, readFlag, isPcClient(clientType)));
    }

    @Operation(summary = "广播消息列表")
    @GetMapping(value = "/broadcast")
    public Results<MsgCursorPage<MsgBroadcastItemResponse>> broadcast(
            @RequestParam(required = false) Long cursor,
            @RequestParam int size,
            @RequestHeader(value = MsgConstants.HEADER_CLIENT_TYPE, required = false,
                    defaultValue = MsgConstants.CLIENT_APP) String clientType) {
        return Results.success(msgAppMessageService.pageBroadcast(
                getUserId(), cursor, size, isPcClient(clientType)));
    }

    @Operation(summary = "消息详情")
    @GetMapping(value = "/detail/{messageId}")
    public Results<MsgDetailResponse> detail(
            @PathVariable String messageId,
            @RequestHeader(value = MsgConstants.HEADER_CLIENT_TYPE, required = false,
                    defaultValue = MsgConstants.CLIENT_APP) String clientType) {
        return Results.success(msgAppMessageService.getDetail(
                getUserId(), messageId, isPcClient(clientType)));
    }

    @Operation(summary = "标记消息已读")
    @PostMapping(value = "/read")
    public Results<?> read(@RequestBody MsgReadRequest request) {
        msgAppMessageService.markRead(getUserId(), request);
        return Results.success();
    }

    private String getUserId() {
        LoginUser loginUser = UserContextHolder.getLoginUser();
        if (loginUser == null || StrUtil.isBlank(loginUser.getId())) {
            throw new SoException("未登录");
        }
        return loginUser.getId();
    }

    private boolean isPcClient(String clientType) {
        return MsgConstants.CLIENT_PC.equalsIgnoreCase(clientType);
    }
}
