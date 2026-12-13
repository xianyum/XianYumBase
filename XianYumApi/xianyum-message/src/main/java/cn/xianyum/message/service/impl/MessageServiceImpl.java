package cn.xianyum.message.service.impl;

import cn.xianyum.common.enums.SystemConstantKeyEnum;
import cn.hutool.core.bean.BeanUtil;
import cn.xianyum.common.utils.DateUtils;
import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.utils.SystemConstantUtils;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.entity.request.FnOsPushMessageRequest;
import cn.xianyum.message.entity.request.GrafanaAlertWebhookRequest;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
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
        variables.put("title",title);
        variables.put("content",content);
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
            variables.put("title",StrUtil.blankToDefault(request.getTitle(), "飞牛NAS消息通知"));
            variables.put("content",request.getContent());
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
     * @param request
     */
    @Override
    public void receiveGrafanaAlert(GrafanaAlertWebhookRequest request) {
        String status = request.getStatus();
        String statusEmoji;
        String statusText;
        if ("firing".equals(status)) {
            statusEmoji = "\uD83D\uDD25";
            statusText = "告警";
        } else{
            statusEmoji = "✅";
            statusText = "已恢复";
        }
        String summary = request.getCommonAnnotations().getSummary();
        String title = String.format("%s%s-%s", statusEmoji,summary,statusText);
        String content = StrUtil.blankToDefault(request.getCommonAnnotations().getDescription(), "无告警详情");

        // 判断恢复时间
        List<GrafanaAlertWebhookRequest.GrafanaAlerts> alerts = request.getAlerts();
        if(!CollUtil.isEmpty(alerts) && Objects.nonNull(alerts.get(0).getEndsAt()) && Objects.nonNull(alerts.get(0).getStartsAt())){
            long diffSecond = Duration.between(alerts.get(0).getStartsAt(), alerts.get(0).getEndsAt()).getSeconds();
            if("resolved".equals(status)){
                content = content + "\n持续时间：" + DateUtils.getDatePoor(diffSecond);
            }
        }

        String eventCode = SystemConstantUtils.getValueByKey(SystemConstantKeyEnum.GRAFANA_MESSAGE_CODE);
        if(StrUtil.isBlank(eventCode)){
            log.warn("grafana消息推送编码未配置, 忽略本次推送");
            return;
        }
        try {
            Map<String,Object> variables = new LinkedHashMap<>();
            variables.put("title",title);
            variables.put("content",content);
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
