package cn.xianyum.message.infra.delivery;

import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.enums.MsgChannelTypeEnum;

/**
 * 渠道发送器策略接口
 *
 * <p>一个实现对应一种渠道类型，由 {@link ChannelSenderFactory} 按渠道类型路由；
 * 发送器内部必须吞掉异常并返回 {@link ChannelSendResult}，不得向调用方抛出。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface ChannelSender {

    /**
     * 获取该发送器负责的渠道类型
     *
     * @return 渠道类型
     */
    MsgChannelTypeEnum getChannelType();

    /**
     * 是否必须提供渠道目标地址
     *
     * <p>默认必须；Webhook 等地址直接来自账号配置的渠道可覆盖为 false。</p>
     *
     * @return true 表示目标地址为空时直接判定失败
     */
    default boolean isTargetRequired() {
        return true;
    }

    /**
     * 执行渠道发送
     *
     * @param context 发送上下文
     * @return 发送结果，失败时携带错误码与摘要
     */
    ChannelSendResult send(ChannelSendContext context);
}
