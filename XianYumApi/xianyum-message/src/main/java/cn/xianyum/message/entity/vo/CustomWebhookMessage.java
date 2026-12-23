package cn.xianyum.message.entity.vo;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.utils.DateUtils;
import cn.xianyum.common.utils.MD5Utils;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import com.alibaba.fastjson2.JSON;
import lombok.Getter;
import lombok.Setter;

/**
 * 自定义 Webhook 消息体
 *
 * <p>发送到自定义 Webhook 地址的结构化报文：时间戳、签名与业务数据。
 * 配置了签名密钥时，签名覆盖 data 内容，算法为 MD5(timestamp + secret + JSON(data))。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Getter
@Setter
public class CustomWebhookMessage {

    /** 毫秒级时间戳 */
    private Long timestamp;

    /** 签名：MD5(timestamp + secret + JSON(data))，未配置密钥时为空 */
    private String sign;

    /** 业务数据 */
    private Data data;

    /**
     * 构建自定义 Webhook 消息：时间戳取当前时间，业务数据取消息快照
     *
     * @param message 消息实体
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     */
    public CustomWebhookMessage(MsgMessageEntity message, String title, String content, String jumpUrl) {
        this.timestamp = DateUtils.currentTimeMillis();
        this.data = new Data();
        this.data.setMessageId(message.getId());
        this.data.setEventCode(message.getEventCode());
        this.data.setTitle(title);
        this.data.setContent(content);
        this.data.setJumpUrl(jumpUrl);
    }

    /**
     * 计算并写入签名，密钥为空时不签名
     *
     * @param secret 签名密钥
     */
    public void sign(String secret) {
        if (StrUtil.isBlank(secret)) {
            return;
        }
        this.sign = MD5Utils.getMd5(timestamp + secret + JSON.toJSONString(data));
    }

    /**
     * 业务数据节点
     */
    @Getter
    @Setter
    public static class Data {

        /** 消息ID（msg_message.id） */
        private String messageId;

        /** 事件编码 */
        private String eventCode;

        /** 消息标题 */
        private String title;

        /** 消息正文（已归一化换行） */
        private String content;

        /** 消息跳转地址 */
        private String jumpUrl;
    }
}
