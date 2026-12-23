package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.apikey.annotation.SaCheckApiKey;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.FnOsPushMessageRequest;
import cn.xianyum.message.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 消息发送与外部推送接收接口
 *
 * @author xianyum
 * @date: 2022-01-03
 */
@Tag(name = "消息接口")
@RestController
@RequestMapping(value = "xym-message/v1/message")
@OperLog(module = "消息发送")
public class MessageController {

    @Resource
    private MessageService messageService;

    /**
     * POST 方式发送简单消息
     *
     * @param messageCode 消息编码
     * @param title 标题
     * @param content 内容
     * @return 操作结果
     */
    @PostMapping("/sendSimpleMessage")
    @Operation(summary = "发送简单消息")
    @SaIgnore
    @OperLog(operType = OperTypeEnum.OTHER, desc = "发送简单消息")
    public Results<?> sendSimpleMessageByPost(@RequestParam() String messageCode, @RequestParam() String title, @RequestParam() String content) {
        messageService.sendSimpleMessage(messageCode, title, content);
        return Results.success();
    }

    /**
     * GET 方式发送简单消息
     *
     * @param messageCode 消息编码
     * @param title 标题
     * @param content 内容
     * @return 操作结果
     */
    @GetMapping("/sendSimpleMessage")
    @Operation(summary = "发送简单消息")
    @SaIgnore
    @OperLog(operType = OperTypeEnum.OTHER, desc = "发送简单消息")
    public Results<?> sendSimpleMessageByGet(@RequestParam() String messageCode, @RequestParam() String title, @RequestParam() String content) {
        messageService.sendSimpleMessage(messageCode, title, content);
        return Results.success();
    }

    /**
     * 接收飞牛OS消息推送
     *
     * @param request 飞牛OS推送请求
     * @return 操作结果
     */
    @Operation(summary = "接收飞牛os消息推送")
    @PostMapping("/receiveFnOsPushMessage")
    @SaCheckApiKey(scope = {"message:receive:fn-os"})
    @OperLog(operType = OperTypeEnum.OTHER, desc = "接收飞牛OS消息推送")
    public Results<?> receiveFnOsPushMessage(@RequestBody FnOsPushMessageRequest request) {
        messageService.receiveFnOsPushMessage(request);
        return Results.success();
    }

    /**
     * 接收 Grafana 告警推送
     *
     * @param json Grafana 告警报文 JSON
     * @return 操作结果
     */
    @PostMapping("/grafana/alert")
    @Operation(summary = "接收Grafana告警推送")
    @SaCheckApiKey(scope = {"message:grafana:alert"})
    @OperLog(operType = OperTypeEnum.OTHER, desc = "接收Grafana告警推送")
    public Results<?> receiveGrafanaAlert(@RequestBody String json) {
        messageService.receiveGrafanaAlert(json);
        return Results.success();
    }
}
