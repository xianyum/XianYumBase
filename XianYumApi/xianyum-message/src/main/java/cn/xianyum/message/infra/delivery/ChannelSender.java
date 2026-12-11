package cn.xianyum.message.infra.delivery;

import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.enums.MsgChannelTypeEnum;

/**
 * 渠道发送器策略接口
 *
 * <p>一个实现对应一种渠道类型，由 {@link ChannelSenderFactory} 按渠道类型路由；
 * 发送器内部必须吞掉异常并返回 {@link ChannelSendResult}，不得向调用方抛出。</p>
 */
public interface ChannelSender {

    /**
     * 获取该发送器负责的渠道类型
     *
     * @return 渠道类型
     */
    MsgChannelTypeEnum getChannelType();

    /**
     * 执行渠道发送
     *
     * @param context 发送上下文
     * @return 发送结果，失败时携带错误码与摘要
     */
    ChannelSendResult send(ChannelSendContext context);
}
