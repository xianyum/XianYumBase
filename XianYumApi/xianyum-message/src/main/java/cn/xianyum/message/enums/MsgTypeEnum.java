package cn.xianyum.message.enums;

/**
 * 消息类型（扩散方式）
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgTypeEnum {

    /** 定向：写扩散，每个收件人一行 msg_inbox */
    DIRECT("DIRECT", "定向"),

    /** 广播：读扩散，只存一行，已读走游标 */
    BROADCAST("BROADCAST", "广播");

    private final String code;
    private final String description;

    MsgTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
