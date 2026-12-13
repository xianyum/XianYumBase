package cn.xianyum.message.constant;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * 消息中心常量
 *
 * @author xianyum
 */
public final class MsgConstants {

    /** 编码格式：2-64 位大写字母、数字或下划线（事件编码、通知组编码共用） */
    public static final Pattern UPPER_CODE_PATTERN = Pattern.compile("^[A-Z0-9_]{2,64}$");

    /** HTTP 协议前缀 */
    public static final String HTTP_PREFIX = "http://";

    /** HTTPS 协议前缀 */
    public static final String HTTPS_PREFIX = "https://";

    /** 通用跳转模板的变量前缀模式（{var}），允许由变量提供完整 URL */
    public static final Pattern JUMP_VARIABLE_PREFIX_PATTERN = Pattern.compile("^\\{\\w+\\}");

    /** 默认优先级 */
    public static final int DEFAULT_PRIORITY = 0;

    /** 摘要最大长度（字符） */
    public static final int SUMMARY_MAX_LENGTH = 100;

    /** 单次收件人上限 */
    public static final int MAX_RECIPIENTS = 1000;

    /** 游标分页单页上限 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 系统操作人ID */
    public static final String SYSTEM_OPERATOR_ID = "-1";

    /** 系统操作人名称 */
    public static final String SYSTEM_OPERATOR_NAME = "system";

    /** 消息未撤回 */
    public static final int RECALL_FLAG_NO = 0;

    /** 消息已撤回 */
    public static final int RECALL_FLAG_YES = 1;

    /** 收件记录未读 */
    public static final int READ_FLAG_UNREAD = 0;

    /** 收件记录已读 */
    public static final int READ_FLAG_READ = 1;

    /** 广播收件概况说明：读扩散不记录逐人已读 */
    public static final String BROADCAST_READ_NOTE = "广播采用读扩散，不记录逐人已读";

    /** 定向收件概况说明：无站内信收件人，仅投递外部渠道 */
    public static final String DIRECT_EXTERNAL_ONLY_NOTE = "该消息仅投递外部渠道，未生成站内信，C 端不可见";

    /** 配置缓存有效期（秒） */
    public static final long CONFIG_CACHE_TTL_SECONDS = 600L;

    /** 配置缓存类型：事件 */
    public static final String CACHE_TYPE_EVENT = "event";

    /** 配置缓存类型：通知组 */
    public static final String CACHE_TYPE_GROUP = "group";

    /** 配置缓存类型：渠道账号 */
    public static final String CACHE_TYPE_ACCOUNT = "account";

    /** 系统常量多值分隔符 */
    public static final String CONSTANT_VALUE_SEPARATOR = ",";

    /** 邮件渠道默认 SMTP 端口 */
    public static final int DEFAULT_SMTP_PORT = 465;

    /** 邮件渠道默认开启 SSL */
    public static final boolean DEFAULT_SMTP_SSL = true;

    /** 渠道返回错误摘要最大长度（字符），超出截断 */
    public static final int MAX_ERROR_MSG_LENGTH = 500;

    /** 投递目标哈希分隔符 */
    public static final String TARGET_HASH_SEPARATOR = "|";

    /** 目标地址缺失时的哈希前缀，拼接组ID保证稳定且非空 */
    public static final String MISSING_TARGET_HASH_PREFIX = "MISSING:";

    /** 企业微信获取 access_token 接口地址 */
    public static final String WECHAT_TOKEN_URL = "https://qyapi.weixin.qq.com/cgi-bin/gettoken";

    /** 企业微信应用消息发送接口地址 */
    public static final String WECHAT_MESSAGE_SEND_URL = "https://qyapi.weixin.qq.com/cgi-bin/message/send";

    /** 企业微信 access_token 缓存提前量（秒），避免临界过期 */
    public static final long WECHAT_TOKEN_CACHE_SAFE_SECONDS = 300L;

    /** 企业微信 access_token 最小缓存时长（秒） */
    public static final long WECHAT_TOKEN_MIN_CACHE_SECONDS = 60L;

    /** 企业微信默认收件人（部门/成员/标签，全部成员） */
    public static final String WECHAT_DEFAULT_TO_USER = "@all";

    /** 企业微信文本卡片跳转按钮文字 */
    public static final String WECHAT_TEXT_CARD_BUTTON = "详情";

    /** 企业微信接口成功错误码 */
    public static final int WECHAT_SUCCESS_ERR_CODE = 0;

    /** 企业微信失效错误码，命中后清缓存重试一次 */
    public static final Set<String> WECHAT_INVALID_TOKEN_ERROR_CODES = Set.of("40014", "41001", "42001");

    /** 企业微信文本卡片标题为空时的默认标题 */
    public static final String WECHAT_DEFAULT_TITLE = "通知";

    /**
     * 企业微信文本卡片描述的 div 开始标签，文本卡片靠 div 分行
     *
     * <p>企微官方仅内置三种文字颜色 class：gray 灰色、normal 默认黑、highlight 高亮橙，
     * 切换样式只需替换本常量中的 class 值。</p>
     */
    public static final String WECHAT_DIV_OPEN = "<div class=\"normal\">";

    /** 企业微信文本卡片描述的 div 结束标签 */
    public static final String WECHAT_DIV_CLOSE = "</div>";

    /** 企业微信文本卡片空行占位，避免空 div 不占行高 */
    public static final String WECHAT_NBSP = "&nbsp;";

    /** 换行标签（<br> / <br/> / <br style="...">），纯文本渠道发送前转为真实换行 */
    public static final Pattern BR_TAG_PATTERN = Pattern.compile("(?i)<br\\s*/?[^>]*>");

    /** 块级结束标签（</p>、</div>、</li> 等），纯文本渠道发送前转为真实换行 */
    public static final Pattern BLOCK_END_TAG_PATTERN = Pattern.compile(
            "(?i)</(p|div|li|tr|h[1-6]|blockquote|pre|section|article|table|ul|ol|dd|dt)>");

    /** 水平线标签（<hr> / <hr/>），纯文本渠道发送前转为真实换行 */
    public static final Pattern HR_TAG_PATTERN = Pattern.compile("(?i)<hr\\s*/?[^>]*>");

    /** 连续空行折叠：两个及以上换行（可带空白）压缩为两个换行 */
    public static final Pattern MULTI_LINE_BREAK_PATTERN = Pattern.compile("(?:\\n[\\t ]*){2,}");

    /** 纯文本渠道的换行符 */
    public static final String LINE_BREAK = "\n";

    /** 字面量转义换行（反斜杠 + n），部分业务方会把换行以转义字符串传入正文 */
    public static final String ESCAPED_LINE_BREAK = "\\n";

    /** 字面量转义换行（反斜杠 + r + 反斜杠 + n） */
    public static final String ESCAPED_CARRIAGE_RETURN_LINE_BREAK = "\\r\\n";

    /** 字面量转义回车（反斜杠 + r） */
    public static final String ESCAPED_CARRIAGE_RETURN = "\\r";

    /** Webhook markdown 消息的标题前缀 */
    public static final String WEBHOOK_MD_TITLE_PREFIX = "### ";

    /** Webhook markdown 消息的硬换行标记（行尾两个空格），企微把单个换行当软换行处理，需靠它分行 */
    public static final String WEBHOOK_MD_HARD_BREAK = "  ";

    /** Webhook markdown 代码块围栏标记 */
    public static final String WEBHOOK_MD_CODE_FENCE = "```";

    /** Webhook markdown 表格行前缀 */
    public static final String WEBHOOK_MD_TABLE_PREFIX = "|";

    /** Webhook 消息中的详情链接说明文字 */
    public static final String WEBHOOK_DETAIL_LABEL = "查看详情：";

    /** Webhook 消息中的详情链接可点击文字 */
    public static final String WEBHOOK_DETAIL_LINK_TEXT = "点击查看消息详情";

    /** 钉钉群机器人加签 URL 的时间戳参数 */
    public static final String WEBHOOK_TIMESTAMP_PARAM = "&timestamp=";

    /** 钉钉群机器人加签 URL 的签名参数 */
    public static final String WEBHOOK_SIGN_PARAM = "&sign=";

    /** Webhook 账号配置键：Webhook 地址 */
    public static final String WEBHOOK_ACCOUNT_URL_KEY = "webhookUrl";

    /** Webhook 账号配置键：Webhook 地址（兼容旧键名） */
    public static final String WEBHOOK_ACCOUNT_LEGACY_URL_KEY = "url";

    /** Webhook 账号配置键：加签密钥 */
    public static final String WEBHOOK_ACCOUNT_SECRET_KEY = "secret";

    /** Webhook 加签使用的摘要算法 */
    public static final String WEBHOOK_HMAC_SHA256 = "HmacSHA256";

    private MsgConstants() {
    }
}
