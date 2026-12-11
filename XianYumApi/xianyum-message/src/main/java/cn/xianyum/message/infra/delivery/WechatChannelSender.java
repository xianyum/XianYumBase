package cn.xianyum.message.infra.delivery;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.enums.RedisKeyEnum;
import cn.xianyum.common.utils.HttpUtils;
import cn.xianyum.common.utils.RedisUtils;
import cn.xianyum.message.constant.MsgConstants;
import cn.xianyum.message.entity.po.MsgMessageEntity;
import cn.xianyum.message.entity.po.WxTextCardMessage;
import cn.xianyum.message.entity.vo.ChannelSendContext;
import cn.xianyum.message.entity.vo.ChannelSendResult;
import cn.xianyum.message.entity.vo.WxAccessTokenResponse;
import cn.xianyum.message.entity.vo.WxAccountConfig;
import cn.xianyum.message.entity.vo.WxMessageSendResponse;
import cn.xianyum.message.enums.MsgChannelTypeEnum;
import cn.xianyum.message.enums.MsgErrorCodeEnum;
import cn.xianyum.message.infra.utils.MessageUtils;
import com.alibaba.fastjson2.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 企业微信应用消息发送器
 *
 * <p>按渠道账号配置的 corpId / corpSecret / agentId 获取 access_token（Redis 缓存，按账号隔离），
 * 再调用 message/send 发送文本卡片消息：标题、div 分行的描述、详情跳转按钮，
 * 发送方式与旧 {@code WechatSupporter} 保持一致；目标值支持 userid、部门ID、标签ID 与 @all。
 * access_token 失效（错误码 40014/41001/42001）时清缓存并重试一次。</p>
 */
public class WechatChannelSender extends AbstractChannelSender {

    private final RedisUtils redisUtils;

    /**
     * 构造企业微信应用消息发送器
     *
     * @param redisUtils Redis 工具，用于缓存 access_token
     */
    public WechatChannelSender(RedisUtils redisUtils) {
        this.redisUtils = redisUtils;
    }

    @Override
    public MsgChannelTypeEnum getChannelType() {
        return MsgChannelTypeEnum.WECHAT;
    }

    /**
     * 获取 access_token 并发送企业微信应用文本卡片消息
     *
     * @param context       发送上下文
     * @param accountConfig 解密后的企业微信账号配置
     * @param target        企微收件人（userid/部门/标签/@all）
     * @return 发送结果
     * @throws Exception 网络异常，由模板统一兜底
     */
    @Override
    protected ChannelSendResult doSend(ChannelSendContext context, JSONObject accountConfig, String target)
            throws Exception {
        WxAccountConfig account = accountConfig.to(WxAccountConfig.class);
        if (account == null || StrUtil.isBlank(account.getCorpId())
                || StrUtil.isBlank(account.getCorpSecret()) || account.getAgentId() == null) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.ACCOUNT_NOT_FOUND,
                    "企业微信账号缺少 corpId/corpSecret/agentId 配置");
        }
        String cacheKey = buildTokenCacheKey(context, account.getCorpId());
        String accessToken = getAccessToken(cacheKey, account, false);
        if (accessToken == null) {
            return ChannelSendResult.fail(MsgErrorCodeEnum.CHANNEL_ERROR, "获取企业微信access_token失败");
        }
        WxMessageSendResponse response = sendMessage(accessToken, account.getAgentId(), target, context);
        Integer errCode = response == null ? null : response.getErrcode();
        if (!isSuccess(errCode) && isInvalidToken(errCode)) {
            accessToken = getAccessToken(cacheKey, account, true);
            if (accessToken == null) {
                return ChannelSendResult.fail(MsgErrorCodeEnum.CHANNEL_ERROR, "企业微信access_token失效且重新获取失败");
            }
            response = sendMessage(accessToken, account.getAgentId(), target, context);
            errCode = response == null ? null : response.getErrcode();
        }
        return buildSendResult(response, errCode);
    }

    /**
     * 获取 access_token：优先读缓存，refresh=true 时先清缓存强制重新获取
     *
     * @param cacheKey 缓存键
     * @param account  企业微信账号配置
     * @param refresh  是否强制刷新
     * @return access_token，获取失败返回 null
     * @throws Exception 网络异常
     */
    private String getAccessToken(String cacheKey, WxAccountConfig account, boolean refresh) throws Exception {
        if (refresh) {
            redisUtils.del(cacheKey);
        } else {
            String cached = (String) redisUtils.get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                return cached;
            }
        }
        return fetchAccessToken(cacheKey, account);
    }

    /**
     * 构建 access_token 缓存键，优先按渠道账号隔离，账号为空时退化为企业ID
     *
     * @param context 发送上下文
     * @param corpId  企业ID
     * @return 缓存键
     */
    private String buildTokenCacheKey(ChannelSendContext context, String corpId) {
        String accountId = context.getDelivery() == null ? null : context.getDelivery().getAccountId();
        return String.format(RedisKeyEnum.MESSAGE_WECHAT_APP_TOKEN.getKey(),
                StrUtil.blankToDefault(accountId, corpId));
    }

    /**
     * 调用 gettoken 接口获取并缓存 access_token
     *
     * @param cacheKey 缓存键
     * @param account  企业微信账号配置
     * @return access_token，获取失败返回 null
     * @throws Exception 网络异常
     */
    private String fetchAccessToken(String cacheKey, WxAccountConfig account) throws Exception {
        String url = MsgConstants.WECHAT_TOKEN_URL
                + "?corpid=" + URLEncoder.encode(account.getCorpId(), StandardCharsets.UTF_8)
                + "&corpsecret=" + URLEncoder.encode(account.getCorpSecret(), StandardCharsets.UTF_8);
        WxAccessTokenResponse response = HttpUtils.get(url, WxAccessTokenResponse.class);
        if (response == null || StrUtil.isBlank(response.getAccessToken())) {
            return null;
        }
        long expiresIn = response.getExpiresIn() == null ? 0L : response.getExpiresIn();
        long cacheSeconds = Math.max(expiresIn - MsgConstants.WECHAT_TOKEN_CACHE_SAFE_SECONDS,
                MsgConstants.WECHAT_TOKEN_MIN_CACHE_SECONDS);
        redisUtils.set(cacheKey, response.getAccessToken(), cacheSeconds);
        return response.getAccessToken();
    }

    /**
     * 调用 message/send 发送应用文本卡片消息，复用 {@link WxTextCardMessage} 组装报文，
     * 描述按行包装成 div（与旧 WechatSupporter 的发送方式一致）
     *
     * @param accessToken access_token
     * @param agentId     应用 AgentId
     * @param target      收件人
     * @param context     发送上下文
     * @return 企微接口响应
     * @throws Exception 网络异常
     */
    private WxMessageSendResponse sendMessage(String accessToken, Integer agentId, String target,
                                              ChannelSendContext context) throws Exception {
        MsgMessageEntity message = context.getMessage();
        WxTextCardMessage.TextCard card = new WxTextCardMessage.TextCard();
        card.setTitle(StrUtil.blankToDefault(message.getTitle(), "通知"));
        card.setDescription(toDivHtml(normalizeLineBreaks(message.getContent())));
        card.setUrl(resolveUrl(message));
        card.setBtntxt(MsgConstants.WECHAT_TEXT_CARD_BUTTON);
        WxTextCardMessage textCardMessage = new WxTextCardMessage(String.valueOf(agentId));
        textCardMessage.setTouser(StrUtil.blankToDefault(target, MsgConstants.WECHAT_DEFAULT_TO_USER));
        textCardMessage.setTextcard(card);
        String url = MsgConstants.WECHAT_MESSAGE_SEND_URL + "?access_token="
                + URLEncoder.encode(accessToken, StandardCharsets.UTF_8);
        return HttpUtils.postJson(url, textCardMessage, WxMessageSendResponse.class);
    }

    /**
     * 归一化换行：把各类换行标签与特殊换行符统一成真实换行，并折叠连续空行
     *
     * @param raw 原始消息正文，可为空
     * @return 归一化后的正文
     */
    private String normalizeLineBreaks(String raw) {
        String value = StrUtil.blankToDefault(raw, StrUtil.EMPTY)
                .replace("\r\n", MsgConstants.LINE_BREAK)
                .replace('\r', '\n')
                .replace('\u2028', '\n')
                .replace('\u2029', '\n')
                .replace('\u0085', '\n');
        value = MsgConstants.BR_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        value = MsgConstants.HR_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        value = MsgConstants.BLOCK_END_TAG_PATTERN.matcher(value).replaceAll(MsgConstants.LINE_BREAK);
        return MsgConstants.MULTI_LINE_BREAK_PATTERN.matcher(value)
                .replaceAll(MsgConstants.LINE_BREAK + MsgConstants.LINE_BREAK);
    }

    /**
     * 把纯文本正文按行包装成 div 块，文本卡片描述靠 div 分行，避免 br 标签被原样展示
     *
     * @param content 已归一化换行的正文
     * @return div 包装后的描述
     */
    private String toDivHtml(String content) {
        if (StrUtil.isBlank(content)) {
            return "<div>&nbsp;</div>";
        }
        StringBuilder description = new StringBuilder();
        for (String line : content.split(MsgConstants.LINE_BREAK, -1)) {
            description.append("<div>")
                    .append(StrUtil.isEmpty(line) ? "&nbsp;" : line)
                    .append("</div>");
        }
        return description.toString();
    }

    /**
     * 解析卡片点击跳转地址：优先用绝对路径的 PC/通用跳转地址，否则回退到站内详情页
     *
     * @param message 消息实体
     * @return 跳转地址
     */
    private String resolveUrl(MsgMessageEntity message) {
        if (isAbsoluteUrl(message.getJumpPathPc())) {
            return message.getJumpPathPc();
        }
        if (isAbsoluteUrl(message.getJumpPath())) {
            return message.getJumpPath();
        }
        return MessageUtils.getFormUrl(message.getId());
    }

    /**
     * 判断是否为 http/https 绝对地址
     *
     * @param value 待判断地址
     * @return 是否绝对地址
     */
    private boolean isAbsoluteUrl(String value) {
        return StrUtil.startWithAnyIgnoreCase(value, "http://", "https://");
    }

    /**
     * 判断企微错误码是否表示成功
     *
     * @param errCode 错误码，可为空
     * @return 是否成功
     */
    private boolean isSuccess(Integer errCode) {
        return errCode != null && errCode == MsgConstants.WECHAT_SUCCESS_ERR_CODE;
    }

    /**
     * 判断企微错误码是否为 access_token 失效
     *
     * @param errCode 错误码，可为空
     * @return 是否 token 失效
     */
    private boolean isInvalidToken(Integer errCode) {
        return errCode != null && MsgConstants.WECHAT_INVALID_TOKEN_ERROR_CODES.contains(String.valueOf(errCode));
    }

    /**
     * 把企微响应转换为发送结果
     *
     * @param response 企微接口响应，可为空
     * @param errCode  响应错误码，可为空
     * @return 发送结果
     */
    private ChannelSendResult buildSendResult(WxMessageSendResponse response, Integer errCode) {
        if (isSuccess(errCode)) {
            return ChannelSendResult.success(response.getMsgid());
        }
        String errorMsg = response == null ? "企业微信无响应"
                : "errcode=" + errCode + ", errmsg=" + StrUtil.blankToDefault(response.getErrmsg(), "");
        return ChannelSendResult.fail(MsgErrorCodeEnum.CHANNEL_ERROR,
                StrUtil.maxLength(errorMsg, MsgConstants.MAX_ERROR_MSG_LENGTH));
    }
}
