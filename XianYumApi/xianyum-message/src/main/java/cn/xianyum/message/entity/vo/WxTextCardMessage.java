package cn.xianyum.message.entity.vo;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.message.constant.MsgConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

/**
 * 企业微信应用文本卡片消息报文
 *
 * <p>封装报文组装逻辑：收件人、标题兜底，正文按行包装 div，跳转按钮文字固定为「详情」。</p>
 *
 * @author xianyum
 * @date: 2021-11-21
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WxTextCardMessage {

    /** 成员ID列表 */
    private String touser;

    /** 部门ID列表 */
    private String toparty;

    /** 标签ID列表 */
    private String totag;

    /** 消息类型 */
    private String msgtype;

    /** 企业应用的id */
    private String agentid;

    /** 是否开启id转译：0-否 1-是，默认0 */
    private Integer enable_id_trans;

    /** 是否开启重复消息检查：0-否 1-是，默认0 */
    private Integer enable_duplicate_check;

    /** 重复消息检查的时间间隔（秒），默认1800s，最大不超过4小时 */
    private Integer duplicate_check_interval;

    /** 文本卡片类信息 */
    private TextCard textcard;

    /**
     * 构造只带消息类型与应用ID的文本卡片消息
     *
     * @param agentId 企业应用 AgentId
     */
    public WxTextCardMessage(String agentId) {
        this.setMsgtype("textcard");
        this.setAgentid(agentId);
    }

    /**
     * 组装完整的企业微信应用文本卡片消息
     *
     * <p>收件人为空时兜底 @all，标题为空时兜底默认标题，正文按行包装成 div 保证文本卡片内分行，
     * 跳转按钮文字固定为「详情」，组装方式与旧 WechatSupporter#generateMessage 保持一致。</p>
     *
     * @param agentId  企业应用 AgentId
     * @param touser   收件人（userid/部门/标签/@all），为空时兜底 @all
     * @param title    消息标题，为空时使用默认标题
     * @param content  已归一化换行的正文，可为空
     * @param jumpUrl  消息跳转地址，可为空
     */
    public WxTextCardMessage(Integer agentId, String touser, String title, String content, String jumpUrl) {
        this(String.valueOf(agentId));
        this.setTouser(StrUtil.blankToDefault(touser, MsgConstants.WECHAT_DEFAULT_TO_USER));
        TextCard card = new TextCard();
        card.setTitle(StrUtil.blankToDefault(title, MsgConstants.WECHAT_DEFAULT_TITLE));
        card.setDescription(toDivHtml(content));
        card.setUrl(jumpUrl);
        card.setBtntxt(MsgConstants.WECHAT_TEXT_CARD_BUTTON);
        this.setTextcard(card);
    }

    /**
     * 把纯文本正文按行包装成 div 块，文本卡片描述靠 div 分行，避免 br 标签被原样展示
     *
     * @param content 已归一化换行的正文
     * @return div 包装后的描述，正文为空时返回占行空 div
     */
    private static String toDivHtml(String content) {
        if (StrUtil.isBlank(content)) {
            return MsgConstants.WECHAT_DIV_OPEN + MsgConstants.WECHAT_NBSP + MsgConstants.WECHAT_DIV_CLOSE;
        }
        StringBuilder description = new StringBuilder();
        for (String line : content.split(MsgConstants.LINE_BREAK, -1)) {
            description.append(MsgConstants.WECHAT_DIV_OPEN)
                    .append(StrUtil.isEmpty(line) ? MsgConstants.WECHAT_NBSP : line)
                    .append(MsgConstants.WECHAT_DIV_CLOSE);
        }
        return description.toString();
    }

    /**
     * 企业微信文本卡片内容
     */
    @Getter
    @Setter
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TextCard {

        /** 标题，不超过128个字节，超过会自动截断（支持id转译） */
        private String title;

        /** 描述，不超过512个字节，超过会自动截断（支持id转译） */
        private String description;

        /** 点击后跳转的链接，最长2048字节，需包含协议头(http/https) */
        private String url;

        /** 按钮文字，默认为「详情」，不超过4个文字，超过自动截断 */
        private String btntxt;
    }
}
