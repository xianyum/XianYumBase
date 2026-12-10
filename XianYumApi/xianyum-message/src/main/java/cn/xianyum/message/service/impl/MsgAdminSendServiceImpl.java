package cn.xianyum.message.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.exception.SoException;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.command.BroadcastCommand;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.entity.request.MsgManualSendRequest;
import cn.xianyum.message.enums.MsgSourceEnum;
import cn.xianyum.message.facade.MessageFacade;
import cn.xianyum.message.service.MsgAdminSendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理端人工发送消息服务实现
 */
@Service
public class MsgAdminSendServiceImpl implements MsgAdminSendService {

    @Autowired
    private MessageFacade messageFacade;

    /**
     * 人工发送消息，自由编辑走人工事件，按事件模板发送直接透传变量
     *
     * @param request 人工发送请求
     * @return 消息ID
     */
    @Override
    public String send(MsgManualSendRequest request) {
        if (request == null) {
            throw new SoException("请求不能为空");
        }
        String eventCode = StrUtil.blankToDefault(request.getEventCode(), MsgConstants.ADMIN_MANUAL_NOTIFY_EVENT);
        Map<String, Object> variables = request.getVariables() == null
                ? new HashMap<>() : new HashMap<>(request.getVariables());
        if (MsgConstants.ADMIN_MANUAL_NOTIFY_EVENT.equals(eventCode)) {
            fillManualVariables(request, variables);
        }
        if (Boolean.TRUE.equals(request.getBroadcast())) {
            return messageFacade.publishBroadcast(buildBroadcastCommand(request, eventCode, variables));
        }
        return messageFacade.notify(buildNotifyCommand(request, eventCode, variables));
    }

    /**
     * 自由编辑模式下填充并校验标题、正文变量
     *
     * @param request   人工发送请求
     * @param variables 渲染变量
     */
    private void fillManualVariables(MsgManualSendRequest request, Map<String, Object> variables) {
        if (StrUtil.isNotBlank(request.getTitle())) {
            variables.put("title", request.getTitle());
        }
        if (StrUtil.isNotBlank(request.getContent())) {
            variables.put("content", request.getContent());
        }
        if (StrUtil.isBlank(request.getTitle())) {
            throw new SoException("标题不能为空");
        }
        if (StrUtil.isBlank(request.getContent())) {
            throw new SoException("正文不能为空");
        }
        if (request.getTitle().length() > MsgConstants.MAX_TITLE_LENGTH) {
            throw new SoException("标题长度不能超过" + MsgConstants.MAX_TITLE_LENGTH);
        }
        if (request.getContent().length() > MsgConstants.MAX_CONTENT_LENGTH) {
            throw new SoException("正文长度不能超过" + MsgConstants.MAX_CONTENT_LENGTH);
        }
    }

    /**
     * 构造广播命令，来源固定为管理端
     *
     * @param request   人工发送请求
     * @param eventCode 事件编码
     * @param variables 渲染变量
     * @return 广播命令
     */
    private BroadcastCommand buildBroadcastCommand(MsgManualSendRequest request, String eventCode,
                                                   Map<String, Object> variables) {
        BroadcastCommand command = new BroadcastCommand();
        command.setEventCode(eventCode);
        command.setVariables(variables);
        command.setBizType(request.getBizType());
        command.setBizId(request.getBizId());
        command.setIdemKey(request.getIdemKey());
        command.setSource(MsgSourceEnum.ADMIN.getCode());
        return command;
    }

    /**
     * 构造定向通知命令，来源固定为管理端
     *
     * @param request   人工发送请求
     * @param eventCode 事件编码
     * @param variables 渲染变量
     * @return 定向通知命令
     */
    private NotifyCommand buildNotifyCommand(MsgManualSendRequest request, String eventCode,
                                             Map<String, Object> variables) {
        NotifyCommand command = new NotifyCommand();
        command.setEventCode(eventCode);
        command.setVariables(variables);
        command.setUserIds(request.getUserIds());
        command.setBizType(request.getBizType());
        command.setBizId(request.getBizId());
        command.setIdemKey(request.getIdemKey());
        command.setSource(MsgSourceEnum.ADMIN.getCode());
        return command;
    }
}
