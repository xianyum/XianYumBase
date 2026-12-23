package cn.xianyum.message.facade;

import cn.xianyum.message.entity.command.BroadcastCommand;
import cn.xianyum.message.entity.command.NotifyCommand;
import cn.xianyum.message.entity.command.NotifyUsersCommand;

import java.util.List;

/**
 * 消息中心门面
 *
 * <p>业务方只依赖本接口，不感知渠道与扩散细节。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MessageFacade {

    /**
     * 定向单发：显式收件人优先，未指定时落到事件关联的通知组
     *
     * @param command 通知命令
     * @return 消息ID
     */
    String notify(NotifyCommand command);

    /**
     * 定向群发：写扩散，收件人上限 1000
     *
     * @param command 通知命令
     * @return 消息ID列表
     */
    List<String> notifyUsers(NotifyUsersCommand command);

    /**
     * 广播：读扩散，只存一份，要求事件允许广播
     *
     * @param command 广播命令
     * @return 消息ID
     */
    String publishBroadcast(BroadcastCommand command);

    /**
     * 撤回：软撤回，定向回退未读计数，广播使未读缓存失效
     *
     * @param messageId 消息ID
     * @return 是否成功
     */
    boolean recall(String messageId);
}
