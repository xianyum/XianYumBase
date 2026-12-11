package cn.xianyum.message.infra.delivery;

import cn.xianyum.message.enums.MsgChannelTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 渠道发送器工厂
 *
 * <p>收集所有 {@link ChannelSender} 实现，按渠道类型建索引，供投递时按 delivery.channel_type 取用。
 * 未注册的渠道（如短信、推送、企业微信）返回 null，由调用方记为 CHANNEL_ERROR。</p>
 */
@Component
public class ChannelSenderFactory {

    private final Map<String, ChannelSender> senderMap = new HashMap<>();

    /**
     * 构造工厂并按渠道类型建立索引
     *
     * @param senderList Spring 注入的全部发送器实现
     */
    @Autowired
    public ChannelSenderFactory(List<ChannelSender> senderList) {
        for (ChannelSender sender : senderList) {
            senderMap.put(sender.getChannelType().getCode(), sender);
        }
    }

    /**
     * 按渠道类型获取发送器
     *
     * @param channelType 渠道类型
     * @return 对应发送器，未接入时返回 null
     */
    public ChannelSender get(MsgChannelTypeEnum channelType) {
        return channelType == null ? null : senderMap.get(channelType.getCode());
    }
}
