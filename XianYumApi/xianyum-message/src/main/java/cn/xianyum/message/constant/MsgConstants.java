package cn.xianyum.message.constant;

import cn.xianyum.message.enums.MsgChannelTypeEnum;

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

    /** 管理端人工自由编辑消息的事件编码 */
    public static final String ADMIN_MANUAL_NOTIFY_EVENT = "ADMIN_MANUAL_NOTIFY";

    /** 消息标题最大长度（字符） */
    public static final int MAX_TITLE_LENGTH = 255;

    /** 消息正文最大长度（字符） */
    public static final int MAX_CONTENT_LENGTH = 5000;

    /** 广播收件概况说明：读扩散不记录逐人已读 */
    public static final String BROADCAST_READ_NOTE = "广播采用读扩散，不记录逐人已读";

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

    /** 系统常量 message_account_required_channels 未配置时的默认值：需绑定渠道账号的渠道类型 */
    public static final String DEFAULT_ACCOUNT_REQUIRED_CHANNELS = String.join(CONSTANT_VALUE_SEPARATOR,
            MsgChannelTypeEnum.WECHAT.getCode(),
            MsgChannelTypeEnum.WECHAT_MP.getCode(),
            MsgChannelTypeEnum.DD_WEBHOOK.getCode(),
            MsgChannelTypeEnum.FS_WEBHOOK.getCode(),
            MsgChannelTypeEnum.WECHAT_WEBHOOK.getCode(),
            MsgChannelTypeEnum.CUSTOM_WEBHOOK.getCode());

    private MsgConstants() {
    }
}
