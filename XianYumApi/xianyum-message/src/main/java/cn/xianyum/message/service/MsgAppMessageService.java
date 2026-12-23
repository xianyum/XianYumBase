package cn.xianyum.message.service;

import cn.xianyum.message.entity.request.MsgReadRequest;
import cn.xianyum.message.entity.response.MsgBroadcastItemResponse;
import cn.xianyum.message.entity.response.MsgDetailResponse;
import cn.xianyum.message.entity.response.MsgInboxItemResponse;
import cn.xianyum.message.entity.vo.MsgCursorPage;
import cn.xianyum.message.entity.vo.MsgUnreadSummary;

/**
 * 消息中心 C 端站内信服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgAppMessageService {

    /**
     * 查询未读汇总
     *
     * @param userId 用户ID
     * @return 未读汇总
     */
    MsgUnreadSummary getSummary(String userId);

    /**
     * 定向消息游标分页
     *
     * @param userId   用户ID
     * @param cursor   上一页最后一条收件记录ID
     * @param size     每页条数
     * @param readFlag 已读标记，null 表示不过滤
     * @param pcClient 是否 PC 端
     * @return 游标分页结果
     */
    MsgCursorPage<MsgInboxItemResponse> pageInbox(String userId, String cursor, int size, Integer readFlag, boolean pcClient);

    /**
     * 广播消息游标分页
     *
     * @param userId   用户ID
     * @param cursor   上一页最后一条广播序号
     * @param size     每页条数
     * @param pcClient 是否 PC 端
     * @return 游标分页结果
     */
    MsgCursorPage<MsgBroadcastItemResponse> pageBroadcast(String userId, Long cursor, int size, boolean pcClient);

    /**
     * 查询消息详情
     *
     * @param userId    用户ID
     * @param messageId 消息ID
     * @param pcClient  是否 PC 端
     * @return 消息详情
     */
    MsgDetailResponse getDetail(String userId, String messageId, boolean pcClient);

    /**
     * 标记消息已读
     *
     * @param userId  用户ID
     * @param request 已读请求
     */
    void markRead(String userId, MsgReadRequest request);
}
