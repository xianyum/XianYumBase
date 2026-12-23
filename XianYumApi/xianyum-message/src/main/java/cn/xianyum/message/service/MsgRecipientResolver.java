package cn.xianyum.message.service;

import cn.xianyum.message.entity.vo.MsgRecipientResult;

import java.util.List;

/**
 * 收件人解析服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgRecipientResolver {

    /**
     * 解析站内信收件人
     *
     * @param eventCode       事件编码
     * @param explicitUserIds 显式收件人用户ID
     * @return 解析结果
     */
    MsgRecipientResult resolve(String eventCode, List<String> explicitUserIds);
}
