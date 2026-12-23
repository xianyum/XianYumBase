package cn.xianyum.message.enums;

/**
 * 收件记录已读标记
 *
 * <p>对应 msg_inbox.read_flag：0-未读，1-已读。</p>
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgReadFlagEnum {

    /** 未读 */
    UNREAD(0, "未读"),

    /** 已读 */
    READ(1, "已读");

    /** 标记编码 */
    private final Integer code;

    /** 标记描述 */
    private final String description;

    MsgReadFlagEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 判断已读标记是否为未读
     *
     * @param code 已读标记编码
     * @return true 表示未读
     */
    public static boolean isUnread(Integer code) {
        return UNREAD.code.equals(code);
    }

    /**
     * 判断已读标记是否为已读
     *
     * @param code 已读标记编码
     * @return true 表示已读
     */
    public static boolean isRead(Integer code) {
        return READ.code.equals(code);
    }
}
