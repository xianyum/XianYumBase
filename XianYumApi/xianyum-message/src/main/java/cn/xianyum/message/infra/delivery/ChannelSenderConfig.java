package cn.xianyum.message.infra.delivery;

import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 渠道发送器注册配置
 *
 * <p>Webhook 发送器同一实现服务四类群机器人渠道，按渠道类型注册为多个实例；
 * 企业微信应用消息由 {@link WechatChannelSender} 单独实现。短信 / 推送本批不注册，
 * 投递时按渠道暂未接入处理。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Configuration
public class ChannelSenderConfig {

    /**
     * 注册企业微信应用消息发送器
     *
     * @param redisUtils Redis 工具，用于缓存 access_token
     * @return 企业微信应用消息发送器
     */
    @Bean
    public ChannelSender wechatChannelSender(RedisUtils redisUtils) {
        return new WechatChannelSender(redisUtils);
    }

    /**
     * 注册钉钉群机器人发送器
     *
     * @return 钉钉 Webhook 发送器
     */
    @Bean
    public ChannelSender ddWebhookChannelSender() {
        return new WebhookChannelSender(MsgChannelTypeEnum.DD_WEBHOOK);
    }

    /**
     * 注册飞书群机器人发送器
     *
     * @return 飞书 Webhook 发送器
     */
    @Bean
    public ChannelSender fsWebhookChannelSender() {
        return new WebhookChannelSender(MsgChannelTypeEnum.FS_WEBHOOK);
    }

    /**
     * 注册微信群机器人发送器
     *
     * @return 微信群 Webhook 发送器
     */
    @Bean
    public ChannelSender wechatWebhookChannelSender() {
        return new WebhookChannelSender(MsgChannelTypeEnum.WECHAT_WEBHOOK);
    }

    /**
     * 注册自定义 Webhook 发送器
     *
     * @return 自定义 Webhook 发送器
     */
    @Bean
    public ChannelSender customWebhookChannelSender() {
        return new WebhookChannelSender(MsgChannelTypeEnum.CUSTOM_WEBHOOK);
    }
}
