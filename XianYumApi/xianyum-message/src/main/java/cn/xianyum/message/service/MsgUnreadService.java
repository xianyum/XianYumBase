package cn.xianyum.message.service;

import cn.xianyum.message.entity.vo.MsgUnreadSummary;

import java.util.List;

/**
 * 未读服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgUnreadService {

    /**
     * 定向未读批量增加
     *
     * @param userIds 收件人用户ID
     * @param delta   增量
     */
    void increaseDirect(List<String> userIds, int delta);

    /**
     * 定向未读减少（不小于 0）
     *
     * @param userId 用户ID
     * @param delta  减少量
     */
    void decreaseDirect(String userId, int delta);

    /**
     * 查询未读汇总
     *
     * @param userId 用户ID
     * @return 未读汇总
     */
    MsgUnreadSummary getSummary(String userId);

    /**
     * 使全部广播未读缓存失效
     */
    void invalidateBroadcastUnread();

    /**
     * 清除指定用户的未读汇总缓存
     *
     * @param userId 用户ID
     */
    void evictSummary(String userId);
}
