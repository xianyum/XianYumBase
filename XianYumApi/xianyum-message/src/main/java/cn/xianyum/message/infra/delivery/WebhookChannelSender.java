package cn.xianyum.message.infra.delivery;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.utils.HttpUtils;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import com.alibaba.fastjson2.JSONObject;

/**
 * Webhook 渠道发送器
 *
 * <p>同一实现服务钉钉 / 飞书 / 微信群机器人 / 自定义 Webhook，按 URL 差异不做区分，
 * 统一发送文本消息：{"msgtype":"text","text":{"content":"标题\n正文"}}。
 * 账号配置取 webhookUrl，兼容旧的 url 键名。</p>
 */
public class WebhookChannelSender extends AbstractChannelSender {

    private static final String KEY_WEBHOOK_URL = "webhookUrl";

    private static final String KEY_URL = "url";

    private static final String KEY_MSG_TYPE = "msgtype";

    private static final String KEY_TEXT = "text";

    private static final String KEY_CONTENT = "content";

    private static final String MSG_TYPE_TEXT = "text";

    /** 该实例负责的渠道类型 */
    private final MsgChannelTypeEnum channelType;

    /**
     * 构造指定渠道类型的 Webhook 发送器
     *
     * @param channelType 渠道类型（dd-webhook / fs-webhook / wechat-webhook / custom-webhook）
     */
    public WebhookChannelSender(MsgChannelTypeEnum channelType) {
        this.channelType = channelType;
    }

    @Override
    public MsgChannelTypeEnum getChannelType() {
        return channelType;
    }

    /**
     * POST 文本消息到 Webhook 地址
     *
     * @param context       发送上下文
     * @param accountConfig 解密后的 Webhook 账号配置
     * @param target        渠道目标地址（Webhook 以账号配置中的地址为准，此处不参与发送）
     * @return 发送结果
     * @throws Exception 网络异常或非 2xx 响应，由模板统一兜底
     */
    @Override
    protected ChannelSendResult doSend(ChannelSendContext context, JSONObject accountConfig, String target)
            throws Exception {
        String url = StrUtil.blankToDefault(accountConfig.getString(KEY_WEBHOOK_URL),
                accountConfig.getString(KEY_URL));
        if (StrUtil.isBlank(url)) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.ACCOUNT_NOT_FOUND, "Webhook账号缺少地址配置");
        }
        String title = StrUtil.blankToDefault(context.getMessage().getTitle(), "");
        String content = StrUtil.blankToDefault(context.getMessage().getContent(), "");
        JSONObject text = new JSONObject();
        text.put(KEY_CONTENT, title + "\n" + content);
        JSONObject payload = new JSONObject();
        payload.put(KEY_MSG_TYPE, MSG_TYPE_TEXT);
        payload.put(KEY_TEXT, text);
        HttpUtils.postJson(url, payload);
        return ChannelSendResult.success(null);
    }
}
