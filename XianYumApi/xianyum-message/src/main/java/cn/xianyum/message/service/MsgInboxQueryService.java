package cn.xianyum.message.service;

import cn.xianyum.message.entity.po.MsgInboxEntity;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.vo.MsgCursorPage;

/**
 * 站内信游标查询服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgInboxQueryService {

    /**
     * 定向消息游标分页：(create_time desc, id desc)
     *
     * @param userId   用户ID
     * @param cursorId 上一页最后一条 inbox id
     * @param size     每页条数
     * @param readFlag 已读标记，null 表示不过滤
     * @return 游标分页结果
     */
    MsgCursorPage<MsgInboxEntity> pageDirect(String userId, String cursorId, int size, Integer readFlag);

    /**
     * 广播消息游标分页：seq_no desc
     *
     * @param cursorSeq 上一页最后一条广播序号
     * @param size      每页条数
     * @return 游标分页结果
     */
    MsgCursorPage<MsgMessageEntity> pageBroadcast(Long cursorSeq, int size);
}
