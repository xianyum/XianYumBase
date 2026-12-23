package cn.xianyum.message.service.impl;

import cn.xianyum.common.enums.SystemConstantKeyEnum;
import cn.hutool.core.bean.BeanUtil;
import cn.xianyum.common.utils.DateUtils;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.utils.SystemConstantUtils;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.entity.request.FnOsPushMessageRequest;
import cn.xianyum.message.entity.request.GrafanaAlertWebhookRequest;
import cn.xianyum.message.constant.MsgConstants;
import com.alibaba.fastjson2.JSONObject;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import cn.hutool.core.collection.CollUtil;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author wei.zhang@onecontract-cloud.com
 * @description
 * @date 2022/1/3 18:58
 */
@Service
@Slf4j
public class MessageServiceImpl implements MessageService {

    @Resource
    private MessageFacade messageFacade;

    /**
     * 发送简单消息
     *
     * <p>渲染变量固定只包含 title 与 content，事件模板直接引用 {title}/{content} 即可。</p>
     *
     * @param messageCode 事件编码
     * @param title       消息标题
     * @param content     消息正文
     */
    @Override
    public void sendSimpleMessage(String messageCode, String title, String content) {
        Map<String,Object> variables = new LinkedHashMap<>();
        variables.put(MsgConstants.VARIABLE_TITLE_KEY,title);
        variables.put(MsgConstants.VARIABLE_CONTENT_KEY,content);
        NotifyCommand command = new NotifyCommand();
        command.setEventCode(messageCode);
        command.setVariables(variables);
        command.setSource(MsgSourceEnum.SYSTEM.getCode());
        messageFacade.notify(command);
    }


    /**
     * 接收飞牛推送的消息
     *
     * @param request
     */
    @Override
    public void receiveFnOsPushMessage(FnOsPushMessageRequest request) {
        if(StrUtil.isBlank(request.getContent())){
            return;
        }
        String eventCode = SystemConstantUtils.getValueByKey(SystemConstantKeyEnum.FN_OS_MESSAGE_CODE);
        if(StrUtil.isBlank(eventCode)){
            log.warn("飞牛消息推送编码未配置, 忽略本次推送");
            return;
        }
        try {
            Map<String,Object> variables = new LinkedHashMap<>();
            variables.put(MsgConstants.VARIABLE_TITLE_KEY,
                    StrUtil.blankToDefault(request.getTitle(), MsgConstants.FN_OS_DEFAULT_TITLE));
            variables.put(MsgConstants.VARIABLE_CONTENT_KEY,request.getContent());
            NotifyCommand command = new NotifyCommand();
            command.setEventCode(eventCode);
            command.setVariables(variables);
            command.setSource(MsgSourceEnum.SYSTEM.getCode());
            messageFacade.notify(command);
        } catch (Exception e) {
            log.warn("发送飞牛NAS消息通知失败", e);
        }
    }

    /**
     * 接受GrafanaAlert发送消息
     *
     * @param json Grafana 告警原始请求报文
     */
    @Override
    public void receiveGrafanaAlert(String json) {
        GrafanaAlertWebhookRequest request = JSONObject.parseObject(json, GrafanaAlertWebhookRequest.class);
        if (request == null || request.getCommonAnnotations() == null) {
            log.warn("grafana告警内容为空，忽略本次推送");
            return;
        }
        String status = request.getStatus();
        String statusEmoji;
        String statusText;
        if (MsgConstants.GRAFANA_STATUS_FIRING.equals(status)) {
            statusEmoji = MsgConstants.GRAFANA_EMOJI_FIRING;
            statusText = MsgConstants.GRAFANA_TEXT_FIRING;
        } else {
            statusEmoji = MsgConstants.GRAFANA_EMOJI_RESOLVED;
            statusText = MsgConstants.GRAFANA_TEXT_RESOLVED;
        }
        String summary = request.getCommonAnnotations().getSummary();
        String title = String.format("%s%s-%s", statusEmoji, summary, statusText);
        String content = StrUtil.blankToDefault(request.getCommonAnnotations().getDescription(),
                MsgConstants.GRAFANA_DEFAULT_CONTENT);

        // 判断恢复时间
        List<GrafanaAlertWebhookRequest.GrafanaAlerts> alerts = request.getAlerts();
        if (!CollUtil.isEmpty(alerts) && Objects.nonNull(alerts.get(0).getEndsAt())
                && Objects.nonNull(alerts.get(0).getStartsAt())) {
            long diffSecond = Duration.between(alerts.get(0).getStartsAt(), alerts.get(0).getEndsAt()).getSeconds();
            if (MsgConstants.GRAFANA_STATUS_RESOLVED.equals(status)) {
                content = content + MsgConstants.GRAFANA_DURATION_SUFFIX + DateUtils.getDatePoor(diffSecond);
            }
        }

        String eventCode = SystemConstantUtils.getValueByKey(SystemConstantKeyEnum.GRAFANA_MESSAGE_CODE);
        if (StrUtil.isBlank(eventCode)) {
            log.warn("grafana消息推送编码未配置, 忽略本次推送");
            return;
        }
        try {
            Map<String,Object> variables = new LinkedHashMap<>();
            variables.put(MsgConstants.VARIABLE_TITLE_KEY,title);
            variables.put(MsgConstants.VARIABLE_CONTENT_KEY,content);
            NotifyCommand command = new NotifyCommand();
            command.setEventCode(eventCode);
            command.setVariables(variables);
            command.setSource(MsgSourceEnum.SYSTEM.getCode());
            messageFacade.notify(command);
        } catch (Exception e) {
            log.warn("发送Grafana告警通知失败", e);
        }
    }

}
