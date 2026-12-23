package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgEventRequest;
import cn.xianyum.message.entity.response.MsgEventResponse;

/**
 * 消息事件定义
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgEventService {

    PageResponse<MsgEventResponse> getPage(MsgEventRequest request);

    MsgEventResponse getById(String id);

    Integer save(MsgEventRequest request);

    Integer update(MsgEventRequest request);

    void deleteById(String[] ids);
}
