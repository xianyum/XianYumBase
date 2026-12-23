package cn.xianyum.message.enums;

/**
 * 消息已读类型
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public enum MsgReadTypeEnum {

    /** 定向消息已读 */
    DIRECT("DIRECT", "定向"),

    /** 广播消息已读 */
    BROADCAST("BROADCAST", "广播"),

    /** 全部消息已读 */
    ALL("ALL", "全部");

    private final String code;
    private final String description;

    MsgReadTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static MsgReadTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MsgReadTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
