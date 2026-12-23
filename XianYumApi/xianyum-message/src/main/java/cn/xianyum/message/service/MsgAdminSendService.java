package cn.xianyum.message.service;

import cn.xianyum.message.entity.request.MsgManualSendRequest;

/**
 * 管理端人工发送消息服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgAdminSendService {

    /**
     * 人工发送消息，支持定向与广播
     *
     * @param request 人工发送请求
     * @return 消息ID
     */
    String send(MsgManualSendRequest request);
}
