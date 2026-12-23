package cn.xianyum.message.service;

import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.message.entity.po.MsgEventEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.request.MsgDeliveryPageRequest;
import cn.xianyum.message.entity.response.MsgDeliveryResponse;
import cn.xianyum.message.entity.vo.MsgDeliveryTarget;

import java.util.List;

/**
 * 投递记录服务
 *
 * <p>负责投递记录落库（与站内信同事务）、事务提交后异步外发、人工重试与分页查询。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgDeliveryService {

    /**
     * 落库投递记录，事务提交后异步外发
     *
     * @param message 消息实体
     * @param event   事件定义
     * @param targets 投递目标列表；为空时不产生投递记录
     */
    void createDeliveries(MsgMessageEntity message, MsgEventEntity event, List<MsgDeliveryTarget> targets);

    /**
     * 事务提交后异步投递单条记录；无事务时立即异步投递
     *
     * @param deliveryId 投递记录ID
     */
    void dispatchAsync(String deliveryId);

    /**
     * 分页查询投递记录
     *
     * @param request 分页查询请求
     * @return 投递记录分页数据
     */
    PageResponse<MsgDeliveryResponse> getPage(MsgDeliveryPageRequest request);

    /**
     * 人工重试：新增一行 attempt_no+1 的投递记录并异步投递
     *
     * @param id 原投递记录ID
     * @return 新增的投递记录ID
     */
    String retry(String id);
}
