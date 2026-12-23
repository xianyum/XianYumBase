package cn.xianyum.message.infra.delivery;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.utils.DateUtils;
import cn.xianyum.common.utils.HttpUtils;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.entity.vo.CustomWebhookMessage;
import cn.xianyum.message.entity.vo.DingTalkMarkdownMessage;
import cn.xianyum.message.entity.vo.FeishuPostMessage;
import cn.xianyum.message.entity.vo.WeComMarkdownV2Message;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import cn.xianyum.message.infra.utils.MessageUtils;
import com.alibaba.fastjson2.JSONObject;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Webhook 渠道发送器
 *
 * <p>同一实现服务钉钉 / 飞书 / 微信群机器人 / 自定义 Webhook，报文格式沿用旧 WebhookSupporter：
 * 钉钉发 markdown、企微群机器人发 markdown_v2、飞书发 post、自定义 Webhook 发结构化 JSON，四类都附带消息跳转地址。
 * 地址优先取账号配置的 webhookUrl（兼容旧的 url 键名），未配置账号时直接使用渠道目标地址，
 * 因此 Webhook 渠道无需单独配置发送账号；账号配置可选 secret，配置后按各渠道规则加签。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public class WebhookChannelSender extends AbstractChannelSender {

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
     * Webhook 渠道直接用目标地址发送，不要求配置发送账号
     *
     * @return false
     */
    @Override
    protected boolean isAccountRequired() {
        return false;
    }

    /**
     * Webhook 地址也可由账号配置提供，目标地址允许为空
     *
     * @return false
     */
    @Override
    public boolean isTargetRequired() {
        return false;
    }

    /**
     * 按渠道类型组装报文并 POST 到 Webhook 地址
     *
     * @param context       发送上下文
     * @param accountConfig 解密后的 Webhook 账号配置，未配置账号时为空
     * @param target        渠道目标地址，未配置账号时作为 Webhook 地址
     * @return 发送结果
     * @throws Exception 网络异常或加签异常，由模板统一兜底
     */
    @Override
    protected ChannelSendResult doSend(ChannelSendContext context, JSONObject accountConfig, String target)
            throws Exception {
        String url = resolveWebhookUrl(accountConfig, target);
        if (StrUtil.isBlank(url)) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.ACCOUNT_NOT_FOUND, "Webhook地址缺失，请填写目标地址或账号配置");
        }
        MsgMessageEntity message = context.getMessage();
        String title = StrUtil.blankToDefault(message.getTitle(), StrUtil.EMPTY);
        String content = MessageUtils.normalizeLineBreaks(message.getContent());
        String jumpUrl = MessageUtils.getJumpUrl(message);
        String secret = accountConfig == null ? null
                : accountConfig.getString(MsgConstants.WEBHOOK_ACCOUNT_SECRET_KEY);
        if (MsgChannelTypeEnum.DD_WEBHOOK == channelType) {
            return sendDingTalk(url, secret, title, content, jumpUrl);
        }
        if (MsgChannelTypeEnum.FS_WEBHOOK == channelType) {
            return sendFeishu(url, secret, title, content, jumpUrl);
        }
        if (MsgChannelTypeEnum.WECHAT_WEBHOOK == channelType) {
            return sendWeCom(url, title, content, jumpUrl);
        }
        return sendCustom(url, secret, message, title, content, jumpUrl);
    }

    /**
     * 发送钉钉群机器人 markdown 消息，命中账号密钥时追加 timestamp 与 sign
     *
     * @param url     Webhook 地址
     * @param secret  加签密钥，可为空
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 发送结果
     * @throws Exception 网络异常或加签异常
     */
    private ChannelSendResult sendDingTalk(String url, String secret, String title, String content, String jumpUrl)
            throws Exception {
        DingTalkMarkdownMessage.Markdown markdown = new DingTalkMarkdownMessage.Markdown();
        markdown.setTitle(title);
        markdown.setText(buildMarkdownText(title, content, jumpUrl));
        DingTalkMarkdownMessage payload = new DingTalkMarkdownMessage();
        payload.setMarkdown(markdown);
        HttpUtils.postJson(appendDingTalkSign(url, secret), payload);
        return ChannelSendResult.success(null);
    }

    /**
     * 发送企业微信群机器人 markdown_v2 消息（企微官方推荐的 markdown 类型）
     *
     * @param url     Webhook 地址
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 发送结果
     * @throws Exception 网络异常
     */
    private ChannelSendResult sendWeCom(String url, String title, String content, String jumpUrl) throws Exception {
        WeComMarkdownV2Message.Markdown markdown = new WeComMarkdownV2Message.Markdown();
        markdown.setContent(buildMarkdownText(title, buildWeComMarkdownContent(content), jumpUrl));
        WeComMarkdownV2Message payload = new WeComMarkdownV2Message();
        payload.setMarkdown(markdown);
        HttpUtils.postJson(url, payload);
        return ChannelSendResult.success(null);
    }

    /**
     * 发送飞书群机器人 post 消息，命中账号密钥时携带 timestamp 与 sign
     *
     * @param url     Webhook 地址
     * @param secret  签名密钥，可为空
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 发送结果
     * @throws Exception 网络异常或签名异常
     */
    private ChannelSendResult sendFeishu(String url, String secret, String title, String content, String jumpUrl)
            throws Exception {
        FeishuPostMessage payload = new FeishuPostMessage();
        if (StrUtil.isNotBlank(secret)) {
            long timestamp = DateUtils.currentEpochSecond();
            payload.setTimestamp(timestamp);
            payload.setSign(buildFeishuSign(secret, timestamp));
        }
        payload.setContent(buildFeishuContent(title, content, jumpUrl));
        HttpUtils.postJson(url, payload);
        return ChannelSendResult.success(null);
    }

    /**
     * 发送自定义 Webhook 结构化消息，命中账号密钥时对 data 加签
     *
     * @param url     Webhook 地址
     * @param secret  签名密钥，可为空
     * @param message 消息实体
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 发送结果
     * @throws Exception 网络异常
     */
    private ChannelSendResult sendCustom(String url, String secret, MsgMessageEntity message, String title,
                                         String content, String jumpUrl) throws Exception {
        CustomWebhookMessage payload = new CustomWebhookMessage(message, title, content, jumpUrl);
        payload.sign(secret);
        HttpUtils.postJson(url, payload);
        return ChannelSendResult.success(null);
    }

    /**
     * 组装 markdown 文本：标题、正文原样保留（支持列表、表格、代码块）、详情链接
     *
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return markdown 文本
     */
    private String buildMarkdownText(String title, String content, String jumpUrl) {
        StringBuilder text = new StringBuilder(MsgConstants.WEBHOOK_MD_TITLE_PREFIX).append(title);
        if (StrUtil.isNotBlank(content)) {
            text.append(MsgConstants.LINE_BREAK).append(content);
        }
        if (StrUtil.isNotBlank(jumpUrl)) {
            text.append(MsgConstants.LINE_BREAK).append(MsgConstants.WEBHOOK_DETAIL_LABEL)
                    .append('[').append(MsgConstants.WEBHOOK_DETAIL_LINK_TEXT).append(']')
                    .append('(').append(jumpUrl).append(')');
        }
        return text.toString();
    }

    /**
     * 组装微信 markdown 正文：普通行补行尾两个空格形成硬换行，代码块与表格行原样保留
     *
     * <p>企微 markdown 把单个换行当软换行，会与下一行合并，需要用行尾两个空格的硬换行；
     * 代码块与表格本身有换行语义，补空格会破坏结构，所以跳过。钉钉的 markdown 原生支持单换行，
     * 不需要这层处理。</p>
     *
     * @param content 已归一化换行的正文
     * @return 处理后的正文
     */
    private String buildWeComMarkdownContent(String content) {
        String[] lines = content.split(MsgConstants.LINE_BREAK, -1);
        StringBuilder body = new StringBuilder();
        boolean inCodeBlock = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith(MsgConstants.WEBHOOK_MD_CODE_FENCE)) {
                inCodeBlock = !inCodeBlock;
                body.append(line);
            } else if (inCodeBlock || StrUtil.isBlank(line)
                    || trimmed.startsWith(MsgConstants.WEBHOOK_MD_TABLE_PREFIX)
                    || line.endsWith(MsgConstants.WEBHOOK_MD_HARD_BREAK)) {
                body.append(line);
            } else {
                body.append(line).append(MsgConstants.WEBHOOK_MD_HARD_BREAK);
            }
            if (i < lines.length - 1) {
                body.append(MsgConstants.LINE_BREAK);
            }
        }
        return body.toString();
    }

    /**
     * 组装飞书 post 消息内容：标题、正文行、详情超链接行
     *
     * @param title   消息标题
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 飞书 post 消息内容
     */
    private FeishuPostMessage.Content buildFeishuContent(String title, String content, String jumpUrl) {
        FeishuPostMessage.ZhCn zhCn = new FeishuPostMessage.ZhCn();
        zhCn.setTitle(title);
        zhCn.setContent(buildFeishuRows(content, jumpUrl));
        FeishuPostMessage.Post post = new FeishuPostMessage.Post();
        post.setZhCn(zhCn);
        FeishuPostMessage.Content contentNode = new FeishuPostMessage.Content();
        contentNode.setPost(post);
        return contentNode;
    }

    /**
     * 组装飞书 post 的正文行：正文段落与详情链接段落
     *
     * @param content 已归一化换行的正文，可为空
     * @param jumpUrl 消息跳转地址，可为空
     * @return 正文行列表
     */
    private List<List<FeishuPostMessage.Node>> buildFeishuRows(String content, String jumpUrl) {
        List<List<FeishuPostMessage.Node>> rows = new ArrayList<>();
        if (StrUtil.isNotBlank(content)) {
            List<FeishuPostMessage.Node> contentRow = new ArrayList<>();
            contentRow.add(FeishuPostMessage.Node.text(content));
            rows.add(contentRow);
        }
        if (StrUtil.isNotBlank(jumpUrl)) {
            List<FeishuPostMessage.Node> linkRow = new ArrayList<>();
            linkRow.add(FeishuPostMessage.Node.text(MsgConstants.WEBHOOK_DETAIL_LABEL));
            linkRow.add(FeishuPostMessage.Node.link(MsgConstants.WEBHOOK_DETAIL_LINK_TEXT, jumpUrl));
            rows.add(linkRow);
        }
        return rows;
    }

    /**
     * 钉钉群机器人加签：在 Webhook 地址后追加 timestamp 与 sign
     *
     * @param url    Webhook 地址
     * @param secret 加签密钥，为空时原样返回
     * @return 追加签名后的地址
     * @throws Exception 加签异常
     */
    private String appendDingTalkSign(String url, String secret) throws Exception {
        if (StrUtil.isBlank(secret)) {
            return url;
        }
        long timestamp = DateUtils.currentTimeMillis();
        String stringToSign = timestamp + MsgConstants.LINE_BREAK + secret;
        Mac mac = Mac.getInstance(MsgConstants.WEBHOOK_HMAC_SHA256);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), MsgConstants.WEBHOOK_HMAC_SHA256));
        String sign = URLEncoder.encode(Base64.getEncoder()
                .encodeToString(mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8))), StandardCharsets.UTF_8);
        return url + MsgConstants.WEBHOOK_TIMESTAMP_PARAM + timestamp + MsgConstants.WEBHOOK_SIGN_PARAM + sign;
    }

    /**
     * 飞书群机器人签名：以 timestamp + 换行 + secret 为密钥，对空内容做 HmacSHA256 后 Base64
     *
     * @param secret    签名密钥
     * @param timestamp 秒级时间戳
     * @return 签名
     * @throws Exception 签名异常
     */
    private String buildFeishuSign(String secret, long timestamp) throws Exception {
        String stringToSign = timestamp + MsgConstants.LINE_BREAK + secret;
        Mac mac = Mac.getInstance(MsgConstants.WEBHOOK_HMAC_SHA256);
        mac.init(new SecretKeySpec(stringToSign.getBytes(StandardCharsets.UTF_8), MsgConstants.WEBHOOK_HMAC_SHA256));
        return Base64.getEncoder().encodeToString(mac.doFinal(new byte[0]));
    }

    /**
     * 解析 Webhook 地址：账号配置的 webhookUrl → 兼容的 url 键名 → 渠道目标地址
     *
     * @param accountConfig 解密后的账号配置，可为空
     * @param target        渠道目标地址
     * @return Webhook 地址
     */
    private String resolveWebhookUrl(JSONObject accountConfig, String target) {
        if (accountConfig != null) {
            String accountUrl = StrUtil.blankToDefault(
                    accountConfig.getString(MsgConstants.WEBHOOK_ACCOUNT_URL_KEY),
                    accountConfig.getString(MsgConstants.WEBHOOK_ACCOUNT_LEGACY_URL_KEY));
            if (StrUtil.isNotBlank(accountUrl)) {
                return accountUrl;
            }
        }
        return target;
    }
}
