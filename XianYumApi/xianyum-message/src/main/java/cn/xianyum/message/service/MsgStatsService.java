package cn.xianyum.message.service;

import cn.xianyum.message.entity.response.MsgStatsOverviewResponse;

/**
 * 消息中心首页统计服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgStatsService {

    /**
     * 查询首页消息统计总览：累计消息发送量与事件分布
     *
     * @return 统计总览
     */
    MsgStatsOverviewResponse getOverview();
}
