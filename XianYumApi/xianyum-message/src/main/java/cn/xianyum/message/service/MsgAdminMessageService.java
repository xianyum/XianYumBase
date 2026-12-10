package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.request.MsgMessagePageRequest;
import cn.xianyum.message.entity.response.MsgMessageDetailResponse;
import cn.xianyum.message.entity.response.MsgMessageSummaryResponse;
import cn.xianyum.message.entity.response.MsgReceiverSummaryResponse;

/**
 * 管理端消息管理服务
 */
public interface MsgAdminMessageService {

    /**
     * 分页查询消息
     *
     * @param request 分页查询请求
     * @return 消息分页数据
     */
    PageResponse<MsgMessageSummaryResponse> getPage(MsgMessagePageRequest request);

    /**
     * 查询消息详情
     *
     * @param id 消息ID
     * @return 消息详情
     */
    MsgMessageDetailResponse getById(String id);

    /**
     * 查询消息收件概况
     *
     * @param id 消息ID
     * @return 收件概况
     */
    MsgReceiverSummaryResponse getReceiverSummary(String id);

    /**
     * 撤回消息
     *
     * @param id 消息ID
     */
    void recall(String id);
}
