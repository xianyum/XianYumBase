package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.entity.LoginUser;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.common.utils.Results;
import cn.xianyum.common.utils.UserContextHolder;
import cn.xianyum.message.entity.request.MsgReadRequest;
import cn.xianyum.message.entity.response.MsgBroadcastItemResponse;
import cn.xianyum.message.entity.response.MsgDetailResponse;
import cn.xianyum.message.entity.response.MsgInboxItemResponse;
import cn.xianyum.message.entity.vo.MsgCursorPage;
import cn.xianyum.message.entity.vo.MsgUnreadSummary;
import cn.xianyum.message.service.MsgAppMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心 C 端接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息中心-C端")
@RestController
@RequestMapping(value = "xym-message/v1/app/message")
@SaCheckLogin
public class MsgAppMessageController {

    @Resource
    private MsgAppMessageService msgAppMessageService;

    /**
     * 查询未读汇总
     *
     * @return 未读汇总数据
     */
    @Operation(summary = "未读汇总")
    @GetMapping(value = "/summary")
    public Results<MsgUnreadSummary> summary() {
        return Results.success(msgAppMessageService.getSummary(getUserId()));
    }

    /**
     * 分页查询定向消息列表
     *
     * @param cursor 游标
     * @param size 每页条数
     * @param readFlag 已读标识
     * @return 定向消息游标分页数据
     */
    @Operation(summary = "定向消息列表")
    @GetMapping(value = "/inbox")
    public Results<MsgCursorPage<MsgInboxItemResponse>> inbox(@RequestParam(required = false) String cursor, @RequestParam int size, @RequestParam(required = false) Integer readFlag) {
        return Results.success(msgAppMessageService.pageInbox(getUserId(), cursor, size, readFlag, UserContextHolder.isPcClient()));
    }

    /**
     * 分页查询广播消息列表
     *
     * @param cursor 游标
     * @param size 每页条数
     * @return 广播消息游标分页数据
     */
    @Operation(summary = "广播消息列表")
    @GetMapping(value = "/broadcast")
    public Results<MsgCursorPage<MsgBroadcastItemResponse>> broadcast(@RequestParam(required = false) Long cursor, @RequestParam int size) {
        return Results.success(msgAppMessageService.pageBroadcast(getUserId(), cursor, size, UserContextHolder.isPcClient()));
    }

    /**
     * 查询消息详情
     *
     * @param messageId 消息ID
     * @return 消息详情
     */
    @Operation(summary = "消息详情")
    @GetMapping(value = "/detail/{messageId}")
    public Results<MsgDetailResponse> detail(@PathVariable String messageId) {
        return Results.success(msgAppMessageService.getDetail(getUserId(), messageId, UserContextHolder.isPcClient()));
    }

    /**
     * 标记消息已读
     *
     * @param request 已读请求
     * @return 操作结果
     */
    @Operation(summary = "标记消息已读")
    @PostMapping(value = "/read")
    public Results<?> read(@RequestBody MsgReadRequest request) {
        msgAppMessageService.markRead(getUserId(), request);
        return Results.success();
    }

    /**
     * 从登录上下文获取当前用户ID，未登录时抛出异常
     *
     * @return 当前用户ID
     */
    private String getUserId() {
        LoginUser loginUser = UserContextHolder.getLoginUser();
        if (loginUser == null || StrUtil.isBlank(loginUser.getId())) {
            throw new SoException("未登录");
        }
        return loginUser.getId();
    }
}
