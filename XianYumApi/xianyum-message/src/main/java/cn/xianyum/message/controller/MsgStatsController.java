package cn.xianyum.message.controller;

import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.response.MsgStatsOverviewResponse;
import cn.xianyum.message.service.MsgStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心首页统计接口
 *
 * <p>首页对所有登录用户可见，统计接口不额外校验消息中心权限。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "消息中心-统计")
@RestController
@RequestMapping(value = "xym-message/v1/stats")
@OperLog(module = "消息中心-统计")
public class MsgStatsController {

    @Resource
    private MsgStatsService msgStatsService;

    /**
     * 查询首页消息统计总览
     *
     * @return 累计消息发送量与事件分布
     */
    @Operation(summary = "查询首页消息统计总览")
    @GetMapping(value = "/overview")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "查询首页消息统计总览")
    public Results<MsgStatsOverviewResponse> getOverview() {
        return Results.success(msgStatsService.getOverview());
    }
}
