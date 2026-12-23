package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgDeliveryPageRequest;
import cn.xianyum.message.entity.request.MsgDeliveryRetryRequest;
import cn.xianyum.message.entity.response.MsgDeliveryResponse;
import cn.xianyum.message.entity.response.MsgDeliveryRetryResponse;
import cn.xianyum.message.service.MsgDeliveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心管理端投递记录接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息中心-投递记录")
@RestController
@RequestMapping(value = "xym-message/v1/admin/delivery")
@OperLog(module = "消息中心-投递记录")
public class MsgDeliveryController {

    @Resource
    private MsgDeliveryService msgDeliveryService;

    /**
     * 分页查询投递记录，只返回脱敏目标
     *
     * @param request 分页查询请求
     * @return 投递记录分页数据
     */
    @Operation(summary = "分页查询投递记录")
    @GetMapping(value = "/page")
    @SaCheckPermission("message:delivery:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询投递记录")
    public Results<MsgDeliveryResponse> getPage(MsgDeliveryPageRequest request) {
        return Results.page(msgDeliveryService.getPage(request));
    }

    /**
     * 人工重试投递，新增一行 attempt_no+1 的记录并异步投递
     *
     * @param request 重试请求
     * @return 新增的投递记录ID
     */
    @Operation(summary = "人工重试投递")
    @PostMapping(value = "/retry")
    @SaCheckPermission("message:delivery:retry")
    @OperLog(operType = OperTypeEnum.OTHER, desc = "人工重试投递")
    public Results<MsgDeliveryRetryResponse> retry(@RequestBody MsgDeliveryRetryRequest request) {
        MsgDeliveryRetryResponse response = new MsgDeliveryRetryResponse();
        response.setId(msgDeliveryService.retry(request.getId()));
        return Results.success(response);
    }
}
